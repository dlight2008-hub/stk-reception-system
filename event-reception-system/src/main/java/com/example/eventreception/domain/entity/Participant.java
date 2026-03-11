package com.example.eventreception.domain.entity;

import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.ParticipantCategory;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "participant")
public class Participant {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id", nullable = false)
    private EventActivity event;

    @Column(nullable = false, length = 64)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Gender gender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ParticipantCategory category;

    @Column(nullable = false)
    private LocalDate attendStartDate;

    @Column(nullable = false)
    private LocalDate attendEndDate;

    @Column(nullable = false)
    private Integer stayNights;

    @Column(length = 32)
    private String phone;

    @Column(length = 255)
    private String notes;
}
