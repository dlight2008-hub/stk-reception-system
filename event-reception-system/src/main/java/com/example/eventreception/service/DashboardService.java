package com.example.eventreception.service;

import com.example.eventreception.domain.entity.Bed;
import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.entity.StayAssignment;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.domain.enums.OccupancyStatus;
import com.example.eventreception.repository.BedRepository;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.MaterialDefinitionRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.repository.StayAssignmentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class DashboardService {
    private static final Logger log = LoggerFactory.getLogger(DashboardService.class);

    private final EventActivityRepository eventActivityRepository;
    private final ParticipantRepository participantRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final StayAssignmentRepository stayAssignmentRepository;
    private final MaterialDefinitionRepository materialDefinitionRepository;
    private final MaterialService materialService;

    public DashboardService(EventActivityRepository eventActivityRepository,
                            ParticipantRepository participantRepository,
                            RoomRepository roomRepository,
                            BedRepository bedRepository,
                            StayAssignmentRepository stayAssignmentRepository,
                            MaterialDefinitionRepository materialDefinitionRepository,
                            MaterialService materialService) {
        this.eventActivityRepository = eventActivityRepository;
        this.participantRepository = participantRepository;
        this.roomRepository = roomRepository;
        this.bedRepository = bedRepository;
        this.stayAssignmentRepository = stayAssignmentRepository;
        this.materialDefinitionRepository = materialDefinitionRepository;
        this.materialService = materialService;
    }

    public DashboardView loadDashboard() {
        long totalStart = System.currentTimeMillis();
        LocalDate today = LocalDate.now();

        long t = System.currentTimeMillis();
        List<EventActivity> ongoing = eventActivityRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(today, today).stream()
                .filter(this::isDashboardOngoingStatus)
                .sorted(Comparator.comparing(EventActivity::getStartDate).thenComparing(EventActivity::getId))
                .toList();
        log.info("dashboard timing ongoing={}ms size={}", System.currentTimeMillis() - t, ongoing.size());

        t = System.currentTimeMillis();
        List<EventActivity> active = eventActivityRepository.findByStatusInOrderByStartDateAsc(List.of(EventStatus.PUBLISHED, EventStatus.IN_PROGRESS));
        log.info("dashboard timing active={}ms size={}", System.currentTimeMillis() - t, active.size());

        t = System.currentTimeMillis();
        List<Participant> participants = participantRepository.findAllByOrderByEventIdAscNameAsc();
        log.info("dashboard timing participants={}ms size={}", System.currentTimeMillis() - t, participants.size());

        t = System.currentTimeMillis();
        List<Room> rooms = roomRepository.findAllByOrderByEventIdAscRoomNoAsc();
        log.info("dashboard timing rooms={}ms size={}", System.currentTimeMillis() - t, rooms.size());

        t = System.currentTimeMillis();
        List<Bed> beds = bedRepository.findAll();
        log.info("dashboard timing beds={}ms size={}", System.currentTimeMillis() - t, beds.size());

        t = System.currentTimeMillis();
        List<StayAssignment> assignments = stayAssignmentRepository.findAllByOrderByEventIdAscRoomIdAscBedIdAscCheckInDateAsc();
        // 首页占用统计只认有效入住记录，取消记录不能再算进占用率和待分配人数。
        List<StayAssignment> activeAssignments = assignments.stream()
                .filter(this::isActiveAssignment)
                .toList();
        log.info("dashboard timing assignments={}ms size={} active={}", System.currentTimeMillis() - t, assignments.size(), activeAssignments.size());

        t = System.currentTimeMillis();
        Map<Long, Long> participantCountByEvent = participants.stream()
                .collect(Collectors.groupingBy(participant -> participant.getEvent().getId(), Collectors.counting()));
        Map<Long, Long> roomCountByEvent = rooms.stream()
                .collect(Collectors.groupingBy(room -> room.getEvent().getId(), Collectors.counting()));
        Map<Long, Long> bedCountByEvent = beds.stream()
                .collect(Collectors.groupingBy(bed -> bed.getRoom().getEvent().getId(), Collectors.counting()));
        Map<Long, Long> assignedBedCountByEvent = activeAssignments.stream()
                .collect(Collectors.groupingBy(assignment -> assignment.getEvent().getId(), Collectors.counting()));
        Map<Long, EventActivitySummary> ongoingSummaries = ongoing.stream()
                .map(event -> buildSummary(event, participantCountByEvent, roomCountByEvent, bedCountByEvent, assignedBedCountByEvent))
                .collect(Collectors.toMap(EventActivitySummary::eventId, Function.identity()));
        log.info("dashboard timing aggregate={}ms ongoingSummaries={}", System.currentTimeMillis() - t, ongoingSummaries.size());

        long totalBeds = beds.size();
        long assignedBeds = activeAssignments.size();
        long pendingAssignments = Math.max(participants.size() - assignedBeds, 0);
        long availableBeds = Math.max(totalBeds - assignedBeds, 0);
        long occupancyRate = totalBeds == 0 ? 0 : Math.round((assignedBeds * 100.0) / totalBeds);

        EventActivitySummary focusEvent = ongoing.stream()
                .map(event -> ongoingSummaries.get(event.getId()))
                .filter(summary -> summary != null)
                // 焦点活动优先级：先看待分配压力，再看占用率，最后再按开始日期排序。
                .sorted(Comparator.comparingLong(EventActivitySummary::pendingAssignments).reversed()
                        .thenComparing(Comparator.comparingLong(EventActivitySummary::occupancyRate).reversed())
                        .thenComparing(EventActivitySummary::startDate))
                .findFirst()
                .orElse(null);

        t = System.currentTimeMillis();
        Map<Long, MaterialService.EventMaterialSummary> materialSummaryMap = materialService.loadSummariesForDashboard().stream()
                .collect(Collectors.toMap(summary -> summary.event().getId(), Function.identity(), (left, right) -> left));
        log.info("dashboard timing materialSummary={}ms size={}", System.currentTimeMillis() - t, materialSummaryMap.size());

        t = System.currentTimeMillis();
        DashboardView view = new DashboardView(
                today,
                ongoing,
                active,
                ongoing.stream().map(event -> ongoingSummaries.get(event.getId())).filter(summary -> summary != null).toList(),
                focusEvent,
                eventActivityRepository.count(),
                participantRepository.count(),
                roomRepository.count(),
                bedRepository.count(),
                assignedBeds,
                materialDefinitionRepository.count(),
                pendingAssignments,
                availableBeds,
                occupancyRate,
                materialSummaryMap
        );
        log.info("dashboard timing finalCounts={}ms total={}ms", System.currentTimeMillis() - t, System.currentTimeMillis() - totalStart);
        return view;
    }

    private boolean isDashboardOngoingStatus(EventActivity event) {
        return event.getStatus() == EventStatus.PUBLISHED || event.getStatus() == EventStatus.IN_PROGRESS;
    }

    private boolean isActiveAssignment(StayAssignment assignment) {
        return assignment.getStatus() != OccupancyStatus.CANCELLED;
    }

    private EventActivitySummary buildSummary(EventActivity event,
                                              Map<Long, Long> participantCountByEvent,
                                              Map<Long, Long> roomCountByEvent,
                                              Map<Long, Long> bedCountByEvent,
                                              Map<Long, Long> assignedBedCountByEvent) {
        long participantCount = participantCountByEvent.getOrDefault(event.getId(), 0L);
        long roomCount = roomCountByEvent.getOrDefault(event.getId(), 0L);
        long bedCount = bedCountByEvent.getOrDefault(event.getId(), 0L);
        long assignedBedCount = assignedBedCountByEvent.getOrDefault(event.getId(), 0L);
        long pendingAssignments = Math.max(participantCount - assignedBedCount, 0);
        long availableBeds = Math.max(bedCount - assignedBedCount, 0);
        long occupancyRate = bedCount == 0 ? 0 : Math.round((assignedBedCount * 100.0) / bedCount);
        return new EventActivitySummary(
                event.getId(),
                event.getCode(),
                event.getName(),
                event.getStatus(),
                event.getStartDate(),
                event.getEndDate(),
                participantCount,
                roomCount,
                bedCount,
                assignedBedCount,
                pendingAssignments,
                availableBeds,
                occupancyRate
        );
    }

    public record DashboardView(LocalDate today,
                                List<EventActivity> ongoingEvents,
                                List<EventActivity> activeEvents,
                                List<EventActivitySummary> ongoingEventSummaries,
                                EventActivitySummary focusEvent,
                                long eventCount,
                                long participantCount,
                                long roomCount,
                                long bedCount,
                                long assignedBedCount,
                                long materialDefinitionCount,
                                long pendingAssignments,
                                long availableBeds,
                                long occupancyRate,
                                Map<Long, MaterialService.EventMaterialSummary> materialSummaryMap) {
    }

    public record EventActivitySummary(Long eventId,
                                       String eventCode,
                                       String eventName,
                                       EventStatus status,
                                       LocalDate startDate,
                                       LocalDate endDate,
                                       long participantCount,
                                       long roomCount,
                                       long bedCount,
                                       long assignedBedCount,
                                       long pendingAssignments,
                                       long availableBeds,
                                       long occupancyRate) {
    }
}
