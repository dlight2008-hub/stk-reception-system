package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.enums.EventStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface EventActivityRepository extends JpaRepository<EventActivity, Long> {
    List<EventActivity> findByStatusInOrderByStartDateAsc(List<EventStatus> statuses);
    List<EventActivity> findByStartDateLessThanEqualAndEndDateGreaterThanEqual(LocalDate start, LocalDate end);
}
