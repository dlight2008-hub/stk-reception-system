package com.reception.system.entity;

import com.reception.system.entity.enums.ParticipantType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "participants")
public class Participant extends BaseEntity {

    @Column(nullable = false, length = 80)
    private String fullName;

    @Column(length = 30)
    private String phone;

    @Column(length = 120)
    private String organization;

    @Column(length = 20)
    private String gender;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ParticipantType participantType = ParticipantType.GUEST;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "activity_id")
    private Activity activity;

    @Column(length = 500)
    private String note;
}
