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

        return new AllocationPageView(unassignedParticipants, roomBlocks, assignments);
    }

    public void assign(Long participantId, Long bedId) {
        Participant participant = participantRepository.findById(participantId)
                .orElseThrow(() -> new IllegalArgumentException("人员不存在: " + participantId));
        Bed bed = bedRepository.findById(bedId)
                .orElseThrow(() -> new IllegalArgumentException("床位不存在: " + bedId));
        Room room = bed.getRoom();

        if (stayAssignmentRepository.existsByParticipantIdAndStatusIn(participantId, activeStatuses())) {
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

        LocalDate checkInDate = participant.getAttendStartDate();
        LocalDate checkOutDate = participant.getAttendEndDate();

        List<StayAssignment> bedAssignments = stayAssignmentRepository.findByBedIdOrderByCheckInDateAsc(bedId);
        boolean conflict = bedAssignments.stream()
                .filter(this::isActive)
                .anyMatch(existing -> overlaps(checkInDate, checkOutDate, existing.getCheckInDate(), existing.getCheckOutDate()));
        if (conflict) {
            throw new IllegalArgumentException("该床位在所选入住时间内已被占用");
        }

        StayAssignment assignment = new StayAssignment();
        assignment.setEvent(participant.getEvent());
        assignment.setParticipant(participant);
        assignment.setRoom(room);
        assignment.setBed(bed);
        assignment.setCheckInDate(checkInDate);
        assignment.setCheckOutDate(checkOutDate);
        assignment.setStatus(OccupancyStatus.RESERVED);
        stayAssignmentRepository.save(assignment);
    }

    public void cancel(Long assignmentId) {
        StayAssignment assignment = stayAssignmentRepository.findById(assignmentId)
                .orElseThrow(() -> new IllegalArgumentException("分配记录不存在: " + assignmentId));
        assignment.setStatus(OccupancyStatus.CANCELLED);
        stayAssignmentRepository.save(assignment);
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
                            assignment == null ? null : assignment.getParticipant().getGender().name(),
                            assignment == null ? null : assignment.getParticipant().getCategory().name(),
                            assignment == null ? null : assignment.getCheckInDate(),
                            assignment == null ? null : assignment.getCheckOutDate()
                    );
                })
                .toList();
        long availableBeds = beds.stream().filter(BedSlot::available).count();
        return new RoomBlock(room.getId(), room.getEvent().getName(), room.getRoomNo(), room.getRoomName(),
                room.getCategory().name(), room.getGenderPolicy().name(), room.getCapacity(), availableBeds, beds);
    }

    private boolean overlaps(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        return !(end1.isBefore(start2) || end2.isBefore(start1));
    }

    private boolean matchesGenderPolicy(RoomGenderPolicy policy, Participant participant) {
        return switch (policy) {
            case MALE_ONLY -> participant.getGender().name().equals("MALE");
            case FEMALE_ONLY -> participant.getGender().name().equals("FEMALE");
        };
    }

    private boolean isActive(StayAssignment assignment) {
        return activeStatuses().contains(assignment.getStatus());
    }

    private List<OccupancyStatus> activeStatuses() {
        return List.of(OccupancyStatus.RESERVED, OccupancyStatus.CHECKED_IN);
    }

    public record AllocationPageView(List<Participant> unassignedParticipants,
                                     List<RoomBlock> roomBlocks,
                                     List<StayAssignment> assignments) {
    }

    public record RoomBlock(Long roomId, String eventName, String roomNo, String roomName, String category,
                            String genderPolicy, Integer capacity, Long availableBeds, List<BedSlot> beds) {
    }

    public record BedSlot(Long bedId, String bedNo, boolean available, String occupantName, String occupantGender,
                          String occupantCategory, LocalDate checkInDate, LocalDate checkOutDate) {
    }
}
