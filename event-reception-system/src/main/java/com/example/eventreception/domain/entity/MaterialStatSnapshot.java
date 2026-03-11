package com.example.eventreception.domain.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "material_stat_snapshot")
public class MaterialStatSnapshot {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "event_id", nullable = false)
    private EventActivity event;

    @Column(nullable = false, length = 128)
    private String materialName;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal totalQty;

    @Column(nullable = false, length = 32)
    private String unit;

    @Column(nullable = false, length = 32)
    private String statScope;
}
