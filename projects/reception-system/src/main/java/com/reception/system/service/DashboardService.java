package com.reception.system.service;

import com.reception.system.repository.ActivityRepository;
import com.reception.system.repository.MaterialStatRepository;
import com.reception.system.repository.ParticipantRepository;
import com.reception.system.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ActivityRepository activityRepository;
    private final ParticipantRepository participantRepository;
    private final RoomRepository roomRepository;
    private final MaterialStatRepository materialStatRepository;

    public DashboardSummary getSummary() {
        return new DashboardSummary(
                activityRepository.count(),
                participantRepository.count(),
                roomRepository.count(),
                materialStatRepository.count()
        );
    }
}
