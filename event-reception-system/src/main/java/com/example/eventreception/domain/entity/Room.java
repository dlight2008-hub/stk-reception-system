package com.example.eventreception.domain.entity;

import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "room")
public class Room {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "event_id", nullable = false)
    private EventActivity event;

    @Column(nullable = false, length = 32)
    private String roomNo;

    @Column(nullable = false, length = 128)
    private String roomName;

    @Column(nullable = false)
    private Integer capacity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private ParticipantCategory category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RoomGenderPolicy genderPolicy;
}
