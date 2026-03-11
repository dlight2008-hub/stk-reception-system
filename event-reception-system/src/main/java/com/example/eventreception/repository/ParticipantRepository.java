package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    long countByEventId(Long eventId);
}
