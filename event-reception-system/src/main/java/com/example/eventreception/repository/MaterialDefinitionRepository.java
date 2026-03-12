package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.MaterialDefinition;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MaterialDefinitionRepository extends JpaRepository<MaterialDefinition, Long> {
    List<MaterialDefinition> findAllByOrderByEventIdAscTargetTypeAscTargetCodeAscMaterialNameAsc();

    List<MaterialDefinition> findByEventIdOrderByTargetTypeAscTargetCodeAscMaterialNameAsc(Long eventId);

    long countByEventId(Long eventId);
}
