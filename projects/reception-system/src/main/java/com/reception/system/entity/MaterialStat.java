package com.reception.system.entity;

import com.reception.system.entity.enums.MaterialStatType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "material_stats")
public class MaterialStat extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_id")
    private Activity activity;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "material_definition_id", nullable = false)
    private MaterialDefinition materialDefinition;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MaterialStatType statType = MaterialStatType.IN_STOCK;

    @Column(nullable = false)
    private Integer quantity = 0;

    @Column(length = 500)
    private String note;
}
