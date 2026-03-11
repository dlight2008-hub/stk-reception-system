package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.ParticipantRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {
    private final EventActivityRepository eventActivityRepository;
    private final ParticipantRepository participantRepository;

    public DashboardService(EventActivityRepository eventActivityRepository, ParticipantRepository participantRepository) {
        this.eventActivityRepository = eventActivityRepository;
        this.participantRepository = participantRepository;
    }

    public DashboardView loadDashboard() {
        LocalDate today = LocalDate.now();
        List<EventActivity> ongoing = eventActivityRepository.findByStartDateLessThanEqualAndEndDateGreaterThanEqual(today, today);
        List<EventActivity> active = eventActivityRepository.findByStatusInOrderByStartDateAsc(List.of(EventStatus.PUBLISHED, EventStatus.IN_PROGRESS));
        long currentParticipantCount = ongoing.stream().mapToLong(event -> participantRepository.countByEventId(event.getId())).sum();
        return new DashboardView(today, ongoing, active, currentParticipantCount);
    }

    public record DashboardView(LocalDate today,
                                List<EventActivity> ongoingEvents,
                                List<EventActivity> activeEvents,
                                long currentParticipantCount) {
    }
}
