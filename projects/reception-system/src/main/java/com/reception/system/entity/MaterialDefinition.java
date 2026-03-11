package com.reception.system.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "material_definitions")
public class MaterialDefinition extends BaseEntity {

    @Column(nullable = false, length = 120, unique = true)
    private String materialName;

    @Column(length = 40)
    private String unit;

    @Column(nullable = false)
    private Integer warningThreshold = 0;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(length = 500)
    private String note;
}
