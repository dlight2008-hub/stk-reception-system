package com.reception.system.entity;

import com.reception.system.entity.enums.BedGenderPolicy;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "beds")
public class Bed extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String bedNo;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "room_id", nullable = false)
    private Room room;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BedGenderPolicy genderPolicy = BedGenderPolicy.ANY;

    @Column(nullable = false)
    private Boolean occupied = false;

    @Column(length = 300)
    private String note;
}
