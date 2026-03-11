package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.Bed;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByRoomIdOrderBySortOrderAsc(Long roomId);

    long countByRoomId(Long roomId);
}
