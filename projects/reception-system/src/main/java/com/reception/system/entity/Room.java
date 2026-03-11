package com.reception.system.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "rooms")
public class Room extends BaseEntity {

    @Column(nullable = false, length = 80, unique = true)
    private String roomNo;

    @Column(length = 80)
    private String building;

    @Column(length = 80)
    private String floorName;

    @Column(nullable = false)
    private Integer capacity = 0;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(length = 500)
    private String note;
}
