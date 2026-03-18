package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.Participant;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ParticipantRepository extends JpaRepository<Participant, Long> {
    long countByEventId(Long eventId);

    List<Participant> findAllByOrderByEventIdAscNameAsc();

    List<Participant> findByIdentityCardOrderByIdAsc(String identityCard);
}
