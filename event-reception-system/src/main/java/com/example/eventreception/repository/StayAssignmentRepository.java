package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.StayAssignment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StayAssignmentRepository extends JpaRepository<StayAssignment, Long> {
    long countByBedId(Long bedId);
}
