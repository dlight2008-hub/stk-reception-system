package com.example.eventreception.domain.entity;

import com.example.eventreception.domain.enums.MaterialTargetType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "material_definition")
public class MaterialDefinition {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id", nullable = false)
    private EventActivity event;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private MaterialTargetType targetType;

    @Column(nullable = false, length = 64)
    private String targetCode;

    @Column(nullable = false, length = 128)
    private String materialName;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal unitQty;

    @Column(nullable = false, length = 32)
    private String unit;
}
