package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.StayAssignment;
import com.example.eventreception.domain.enums.OccupancyStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface StayAssignmentRepository extends JpaRepository<StayAssignment, Long> {
    long countByBedId(Long bedId);

    boolean existsByParticipantIdAndStatusIn(Long participantId, List<OccupancyStatus> statuses);

    List<StayAssignment> findByBedIdOrderByCheckInDateAsc(Long bedId);

    List<StayAssignment> findAllByOrderByEventIdAscRoomIdAscBedIdAscCheckInDateAsc();
}
