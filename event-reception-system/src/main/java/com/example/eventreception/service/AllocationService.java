package com.example.eventreception.service;

import com.example.eventreception.domain.entity.Bed;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.entity.StayAssignment;
import com.example.eventreception.domain.enums.OccupancyStatus;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
import com.example.eventreception.repository.BedRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.repository.StayAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@Transactional
public class AllocationService {
    private final ParticipantRepository participantRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final StayAssignmentRepository stayAssignmentRepository;

    public AllocationService(ParticipantRepository participantRepository, RoomRepository roomRepository,
                             BedRepository bedRepository, StayAssignmentRepository stayAssignmentRepository) {
        this.participantRepository = participantRepository;
        this.roomRepository = roomRepository;
        this.bedRepository = bedRepository;
        this.stayAssignmentRepository = stayAssignmentRepository;
    }

    @Transactional(readOnly = true)
    public AllocationPageView loadPage() {
        List<StayAssignment> assignments = stayAssignmentRepository.findAllByOrderByEventIdAscRoomIdAscBedIdAscCheckInDateAsc();
        Set<Long> assignedParticipantIds = assignments.stream()
                .filter(this::isActive)
                .map(a -> a.getParticipant().getId())
                .collect(Collectors.toSet());

        List<Participant> unassignedParticipants = participantRepository.findAllByOrderByEventIdAscNameAsc().stream()
                .filter(participant -> !assignedParticipantIds.contains(participant.getId()))
                .toList();

        Map<Long, StayAssignment> activeBedAssignments = new LinkedHashMap<>();
        for (StayAssignment assignment : assignments) {
            if (isActive(assignment)) {
                activeBedAssignments.put(assignment.getBed().getId(), assignment);
            }
        }

        List<RoomBlock> roomBlocks = roomRepository.findAllByOrderByEventIdAscRoomNoAsc().stream()
                .map(room -> toRoomBlock(room, activeBedAssignments))
                .toList();

        List<AutoAssignCandidate> autoAssignCandidates = buildAutoAssignCandidates(unassignedParticipants, assignments);
        AllocationSummary summary = buildSummary(unassignedParticipants, roomBlocks, assignments, autoAssignCandidates);

        return new AllocationPageView(summary, unassignedParticipants, roomBlocks, assignments, autoAssignCandidates);
    }

    public void assign(Long participantId, Long bedId) {
        Participant participant = participantRepository.findById(participantId)
                .orElseThrow(() -> new IllegalArgumentException("人员不存在: " + participantId));
        Bed bed = bedRepository.findById(bedId)
                .orElseThrow(() -> new IllegalArgumentException("床位不存在: " + bedId));
        assign(participant, bed);
    }

    public AutoAssignResult autoAssign() {
        List<Participant> participants = loadUnassignedParticipants();
        int successCount = 0;
        Map<Long, List<Bed>> bedsByRoomId = loadBedsByRoomId();
        List<StayAssignment> assignments = stayAssignmentRepository.findAllByOrderByEventIdAscRoomIdAscBedIdAscCheckInDateAsc();
        List<AutoAssignFailure> failures = new java.util.ArrayList<>();

        for (Participant participant : participants) {
            AutoAssignDecision decision = findBestBed(participant, bedsByRoomId, assignments);
            if (decision.bed() == null) {
                failures.add(new AutoAssignFailure(participant.getId(), participant.getName(), decision.reason()));
                continue;
            }

            StayAssignment saved = assign(participant, decision.bed());
            assignments.add(saved);
            successCount++;
        }

        return new AutoAssignResult(participants.size(), successCount, failures);
    }

    public void cancel(Long assignmentId) {
        StayAssignment assignment = stayAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("分配记录不存在: " + assignmentId));
        assignment.setStatus(OccupancyStatus.CANCELLED);
        stayAssignmentRepository.save(assignment);
    }

    private StayAssignment assign(Participant participant, Bed bed) {
        Room room = bed.getRoom();
        validateAssignment(participant, room, bed);

        StayAssignment assignment = new StayAssignment();
        assignment.setEvent(participant.getEvent());
        assignment.setParticipant(participant);
        assignment.setRoom(room);
        assignment.setBed(bed);
        assignment.setCheckInDate(participant.getAttendStartDate());
        assignment.setCheckOutDate(participant.getAttendEndDate());
        assignment.setStatus(OccupancyStatus.RESERVED);
        return stayAssignmentRepository.save(assignment);
    }

    private void validateAssignment(Participant participant, Room room, Bed bed) {
        if (stayAssignmentRepository.existsByParticipantIdAndStatusIn(participant.getId(), activeStatuses())) {
            throw new IllegalArgumentException("该人员已有有效住宿分配，请先取消后再重新分配");
        }
        if (!participant.getEvent().getId().equals(room.getEvent().getId())) {
            throw new IllegalArgumentException("人员与房间不属于同一活动，不能分配");
        }
        if (participant.getAttendStartDate().isBefore(participant.getEvent().getStartDate())
                || participant.getAttendEndDate().isAfter(participant.getEvent().getEndDate())) {
            throw new IllegalArgumentException("人员入住时间超出活动时间范围");
        }
        if (participant.getAttendStartDate().isAfter(participant.getAttendEndDate())) {
            throw new IllegalArgumentException("人员入住时间区间无效");
        }
        if (room.getCategory() != participant.getCategory()) {
            throw new IllegalArgumentException("房间类别与人员类别不一致，不能混住");
        }
        if (!matchesGenderPolicy(room.getGenderPolicy(), participant)) {
            throw new IllegalArgumentException("房间性别限制与人员性别不一致，不能混住");
        }

        List<StayAssignment> bedAssignments = stayAssignmentRepository.findByBedIdOrderByCheckInDateAsc(bed.getId());
        boolean conflict = bedAssignments.stream()
                .filter(this::isActive)
                .anyMatch(existing -> overlaps(participant.getAttendStartDate(), participant.getAttendEndDate(),
                        existing.getCheckInDate(), existing.getCheckOutDate()));
        if (conflict) {
            throw new IllegalArgumentException("该床位在所选入住时间内已被占用");
        }
    }

    private List<Participant> loadUnassignedParticipants() {
        Set<Long> assignedParticipantIds = stayAssignmentRepository.findAllByOrderByEventIdAscRoomIdAscBedIdAscCheckInDateAsc().stream()
                .filter(this::isActive)
                .map(assignment -> assignment.getParticipant().getId())
                .collect(Collectors.toSet());

        return participantRepository.findAllByOrderByEventIdAscNameAsc().stream()
                .filter(participant -> !assignedParticipantIds.contains(participant.getId()))
                .sorted(Comparator
                        .comparing((Participant p) -> p.getEvent().getId())
                        .thenComparing(Participant::getCategory)
                        .thenComparing(Participant::getGender)
                        .thenComparing(Participant::getAttendStartDate)
                        .thenComparing(Participant::getAttendEndDate)
                        .thenComparing(Participant::getName))
                .toList();
    }

    private Map<Long, List<Bed>> loadBedsByRoomId() {
        return roomRepository.findAllByOrderByEventIdAscRoomNoAsc().stream()
                .collect(Collectors.toMap(Room::getId,
                        room -> bedRepository.findByRoomIdOrderBySortOrderAsc(room.getId()),
                        (left, right) -> left,
                        LinkedHashMap::new));
    }

    private List<AutoAssignCandidate> buildAutoAssignCandidates(List<Participant> unassignedParticipants,
                                                                List<StayAssignment> assignments) {
        Map<Long, List<Bed>> bedsByRoomId = loadBedsByRoomId();
        return unassignedParticipants.stream()
                .map(participant -> buildCandidate(participant, bedsByRoomId, assignments))
                .toList();
    }

    private AutoAssignCandidate buildCandidate(Participant participant, Map<Long, List<Bed>> bedsByRoomId,
                                               List<StayAssignment> assignments) {
        AutoAssignDecision decision = findBestBed(participant, bedsByRoomId, assignments);
        if (decision.bed() == null) {
            return new AutoAssignCandidate(participant.getId(), participant.getName(), participant.getEvent().getName(),
                    participant.getCategory().getLabel(), participant.getGender().getLabel(), participant.getAttendStartDate(),
                    participant.getAttendEndDate(), false, null, null, null, decision.reason(), "需人工处理");
        }

        Room room = decision.bed().getRoom();
        String note = "建议补入 " + room.getRoomNo() + " / " + decision.bed().getBedNo() + "，优先填满已部分入住房间";
        return new AutoAssignCandidate(participant.getId(), participant.getName(), participant.getEvent().getName(),
                participant.getCategory().getLabel(), participant.getGender().getLabel(), participant.getAttendStartDate(),
                participant.getAttendEndDate(), true, room.getRoomNo(), decision.bed().getBedNo(),
                genderPolicyLabel(room.getGenderPolicy()), note, "可自动分配");
    }

    private AllocationSummary buildSummary(List<Participant> unassignedParticipants,
                                           List<RoomBlock> roomBlocks,
                                           List<StayAssignment> assignments,
                                           List<AutoAssignCandidate> autoAssignCandidates) {
        long totalBeds = roomBlocks.stream().mapToLong(RoomBlock::capacity).sum();
        long availableBeds = roomBlocks.stream().mapToLong(RoomBlock::availableBeds).sum();
        long activeAssignments = assignments.stream().filter(this::isActive).count();
        long cancelledAssignments = assignments.stream().filter(assignment -> assignment.getStatus() == OccupancyStatus.CANCELLED).count();
        long autoAssignableCount = autoAssignCandidates.stream().filter(AutoAssignCandidate::canAssign).count();
        long manualReviewCount = autoAssignCandidates.size() - autoAssignableCount;
        String occupancyHint = unassignedParticipants.isEmpty()
                ? "当前没有待分配人员，可重点关注已分配记录和空床余量。"
                : "待分配 " + unassignedParticipants.size() + " 人，其中 " + autoAssignableCount + " 人可自动分配，" + manualReviewCount + " 人需人工处理。";
        String manualHint = unassignedParticipants.isEmpty()
                ? "当前没有待分配人员，手动分配入口会在出现新待办后恢复可用。"
                : availableBeds == 0
                ? "当前没有空床位，需先释放床位或补充房间，再进行手动分配。"
                : "手动分配适合处理指定房间、特殊时间或自动建议未覆盖的情况。";
        String autoHint = unassignedParticipants.isEmpty()
                ? "当前没有待分配人员，无需执行自动分配。"
                : autoAssignableCount == 0
                ? "当前没有可直接自动分配的人，建议先查看“需人工处理”的原因。"
                : "自动分配会优先补齐已部分入住房间，减少碎片空床。";
        return new AllocationSummary(totalBeds, availableBeds, activeAssignments, cancelledAssignments,
                unassignedParticipants.size(), autoAssignableCount, manualReviewCount,
                occupancyHint, manualHint, autoHint);
    }

    private AutoAssignDecision findBestBed(Participant participant, Map<Long, List<Bed>> bedsByRoomId,
                                           List<StayAssignment> assignments) {
        if (participant.getAttendStartDate().isBefore(participant.getEvent().getStartDate())
                || participant.getAttendEndDate().isAfter(participant.getEvent().getEndDate())) {
            return new AutoAssignDecision(null, "入住时间超出活动时间范围");
        }
        if (participant.getAttendStartDate().isAfter(participant.getAttendEndDate())) {
            return new AutoAssignDecision(null, "入住时间区间无效");
        }

        List<BedChoice> candidates = roomRepository.findAllByOrderByEventIdAscRoomNoAsc().stream()
                .filter(room -> room.getEvent().getId().equals(participant.getEvent().getId()))
                .filter(room -> room.getCategory() == participant.getCategory())
                .filter(room -> matchesGenderPolicy(room.getGenderPolicy(), participant))
                .flatMap(room -> bedsByRoomId.getOrDefault(room.getId(), List.of()).stream()
                        .filter(bed -> isBedAvailableForParticipant(bed, participant, assignments))
                        .map(bed -> new BedChoice(bed,
                                occupancyCount(room.getId(), assignments),
                                bed.getSortOrder(),
                                room.getRoomNo(),
                                room.getCapacity())))
                .sorted(Comparator
                        .comparingInt(BedChoice::occupancyCount).reversed()
                        .thenComparing(BedChoice::roomNo)
                        .thenComparingInt(BedChoice::bedSortOrder))
                .toList();

        if (candidates.isEmpty()) {
            return new AutoAssignDecision(null, "没有符合活动 / 类别 / 性别 / 时间规则的可用床位");
        }
        return new AutoAssignDecision(candidates.get(0).bed(), null);
    }

    private boolean isBedAvailableForParticipant(Bed bed, Participant participant, List<StayAssignment> assignments) {
        return assignments.stream()
                .filter(this::isActive)
                .filter(assignment -> assignment.getBed().getId().equals(bed.getId()))
                .noneMatch(existing -> overlaps(participant.getAttendStartDate(), participant.getAttendEndDate(),
                        existing.getCheckInDate(), existing.getCheckOutDate()));
    }

    private int occupancyCount(Long roomId, List<StayAssignment> assignments) {
        return (int) assignments.stream()
                .filter(this::isActive)
                .filter(assignment -> assignment.getRoom().getId().equals(roomId))
                .count();
    }

    private RoomBlock toRoomBlock(Room room, Map<Long, StayAssignment> activeBedAssignments) {
        List<BedSlot> beds = bedRepository.findByRoomIdOrderBySortOrderAsc(room.getId()).stream()
                .sorted(Comparator.comparing(Bed::getSortOrder))
                .map(bed -> {
                    StayAssignment assignment = activeBedAssignments.get(bed.getId());
                    return new BedSlot(
                            bed.getId(),
                            bed.getBedNo(),
                            assignment == null,
                            assignment == null ? null : assignment.getParticipant().getName(),
                            assignment == null ? null : assignment.getParticipant().getGender().getLabel(),
                            assignment == null ? null : assignment.getParticipant().getCategory().getLabel(),
                            assignment == null ? null : assignment.getCheckInDate(),
                            assignment == null ? null : assignment.getCheckOutDate()
                    );
                })
                .toList();
        long availableBeds = beds.stream().filter(BedSlot::available).count();
        long occupiedBeds = room.getCapacity() - availableBeds;
        String occupancyLabel = occupiedBeds == 0
                ? "空房"
                : availableBeds == 0 ? "已满" : "部分入住";
        String occupancyTone = occupiedBeds == 0
                ? "idle"
                : availableBeds == 0 ? "full" : "partial";
        String occupancyDetail = occupiedBeds == 0
                ? "当前无人入住，可整间安排。"
                : availableBeds == 0
                ? "已无空床位。"
                : "已入住 " + occupiedBeds + " 床，仍有 " + availableBeds + " 个床位可补位。";
        return new RoomBlock(room.getId(), room.getEvent().getName(), room.getRoomNo(), room.getRoomName(),
                room.getCategory().getLabel(), genderPolicyLabel(room.getGenderPolicy()), room.getCapacity(), availableBeds,
                occupiedBeds, occupancyLabel, occupancyTone, occupancyDetail, beds);
    }

    private String genderPolicyLabel(RoomGenderPolicy policy) {
        return switch (policy) {
            case MALE_ONLY -> "男房";
            case FEMALE_ONLY -> "女房";
        };
    }

    private boolean overlaps(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        return !(end1.isBefore(start2) || end2.isBefore(start1));
    }

    private boolean matchesGenderPolicy(RoomGenderPolicy policy, Participant participant) {
        return switch (policy) {
            case MALE_ONLY -> participant.getGender() == com.example.eventreception.domain.enums.Gender.MALE;
            case FEMALE_ONLY -> participant.getGender() == com.example.eventreception.domain.enums.Gender.FEMALE;
        };
    }

    private boolean isActive(StayAssignment assignment) {
        return activeStatuses().contains(assignment.getStatus());
    }

    private List<OccupancyStatus> activeStatuses() {
        return List.of(OccupancyStatus.RESERVED, OccupancyStatus.CHECKED_IN);
    }

    public record AllocationPageView(AllocationSummary summary,
                                     List<Participant> unassignedParticipants,
                                     List<RoomBlock> roomBlocks,
                                     List<StayAssignment> assignments,
                                     List<AutoAssignCandidate> autoAssignCandidates) {
    }

    public record AllocationSummary(long totalBeds,
                                    long availableBeds,
                                    long activeAssignments,
                                    long cancelledAssignments,
                                    long pendingParticipants,
                                    long autoAssignableParticipants,
                                    long manualReviewParticipants,
                                    String occupancyHint,
                                    String manualHint,
                                    String autoHint) {
    }

    public record RoomBlock(Long roomId, String eventName, String roomNo, String roomName, String category,
                            String genderPolicy, Integer capacity, Long availableBeds, Long occupiedBeds,
                            String occupancyLabel, String occupancyTone, String occupancyDetail, List<BedSlot> beds) {
    }

    public record BedSlot(Long bedId, String bedNo, boolean available, String occupantName, String occupantGender,
                          String occupantCategory, LocalDate checkInDate, LocalDate checkOutDate) {
    }

    public record AutoAssignCandidate(Long participantId, String participantName, String eventName, String category,
                                      String gender, LocalDate checkInDate, LocalDate checkOutDate,
                                      boolean canAssign, String suggestedRoomNo, String suggestedBedNo,
                                      String suggestedGenderPolicy, String note, String statusLabel) {
    }

    public record AutoAssignResult(int totalCount, int successCount, List<AutoAssignFailure> failures) {
    }

    public record AutoAssignFailure(Long participantId, String participantName, String reason) {
    }

    private record AutoAssignDecision(Bed bed, String reason) {
    }

    private record BedChoice(Bed bed, int occupancyCount, int bedSortOrder, String roomNo, int capacity) {
    }
}
