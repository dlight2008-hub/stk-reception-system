package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.repository.BedRepository;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.MaterialDefinitionRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.repository.StayAssignmentRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {
    private final EventActivityRepository eventActivityRepository;
    private final ParticipantRepository participantRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final StayAssignmentRepository stayAssignmentRepository;
    private final MaterialDefinitionRepository materialDefinitionRepository;

    public DashboardService(EventActivityRepository eventActivityRepository,
                            ParticipantRepository participantRepository,
                            RoomRepository roomRepository,
                            BedRepository bedRepository,
                            StayAssignmentRepository stayAssignmentRepository,
                            MaterialDefinitionRepository materialDefinitionRepository) {
        this.eventActivityRepository = eventActivityRepository;
        this.participantRepository = participantRepository;
        this.roomRepository = roomRepository;
        this.bedRepository = bedRepository;
        this.stayAssignmentRepository = stayAssignmentRepository;
        this.materialDefinitionRepository = materialDefinitionRepository;
    }

    public DashboardView loadDashboard() {
        LocalDate today = LocalDate.now();
        List<EventActivity> ongoing = eventActivityRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(today, today);
        List<EventActivity> active = eventActivityRepository.findByStatusInOrderByStartDateAsc(List.of(EventStatus.PUBLISHED, EventStatus.IN_PROGRESS));
        return new DashboardView(
                today,
                ongoing,
                active,
                eventActivityRepository.count(),
                participantRepository.count(),
                roomRepository.count(),
                bedRepository.count(),
                stayAssignmentRepository.count(),
                materialDefinitionRepository.count()
        );
    }

    public record DashboardView(LocalDate today,
                                List<EventActivity> ongoingEvents,
                                List<EventActivity> activeEvents,
                                long eventCount,
                                long participantCount,
                                long roomCount,
                                long bedCount,
                                long assignedBedCount,
                                long materialDefinitionCount) {
    }
}
