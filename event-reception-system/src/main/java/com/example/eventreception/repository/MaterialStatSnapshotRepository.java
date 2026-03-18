package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.MaterialStatSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface MaterialStatSnapshotRepository extends JpaRepository<MaterialStatSnapshot, Long> {
    List<MaterialStatSnapshot> findByEventIdOrderByStatScopeAscMaterialNameAsc(Long eventId);

    List<MaterialStatSnapshot> findAllByOrderByEventIdAscStatScopeAscMaterialNameAsc();

    @Transactional
    void deleteByEventId(Long eventId);
}
