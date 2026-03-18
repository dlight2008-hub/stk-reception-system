package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.repository.BedRepository;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.MaterialDefinitionRepository;
import com.example.eventreception.repository.MaterialStatSnapshotRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.repository.StayAssignmentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class ParticipantServiceTest {

    @Autowired
    private ParticipantService participantService;
    @Autowired
    private ParticipantRepository participantRepository;
    @Autowired
    private EventActivityRepository eventActivityRepository;
    @Autowired
    private StayAssignmentRepository stayAssignmentRepository;
    @Autowired
    private BedRepository bedRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private MaterialStatSnapshotRepository materialStatSnapshotRepository;
    @Autowired
    private MaterialDefinitionRepository materialDefinitionRepository;

    @BeforeEach
    void setUp() {
        stayAssignmentRepository.deleteAll();
        bedRepository.deleteAll();
        roomRepository.deleteAll();
        participantRepository.deleteAll();
        materialStatSnapshotRepository.deleteAll();
        materialDefinitionRepository.deleteAll();
        eventActivityRepository.deleteAll();
    }

    @Test
    void createAndUpdate_shouldPersistIdentityCard() {
        EventActivity event = saveEvent("EVT-PART-ID", "身份证录入测试", LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 18));

        participantService.create(new ParticipantService.ParticipantForm(
                event.getId(),
                "张三",
                Gender.MALE,
                ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 17),
                "13800000000",
                " 440101199001010011 ",
                "首批接站"
        ));

        Participant created = participantRepository.findAll().get(0);
        assertThat(created.getIdentityCard()).isEqualTo("440101199001010011");
        assertThat(created.getStayNights()).isEqualTo(2);

        participantService.update(created.getId(), new ParticipantService.ParticipantForm(
                event.getId(),
                "张三",
                Gender.MALE,
                ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 18),
                "13800000000",
                "440101199001010099",
                "已更新证件"
        ));

        Participant updated = participantRepository.findById(created.getId()).orElseThrow();
        assertThat(updated.getIdentityCard()).isEqualTo("440101199001010099");
        assertThat(updated.getNotes()).isEqualTo("已更新证件");
        assertThat(updated.getStayNights()).isEqualTo(3);
    }

    @Test
    void create_shouldRejectDuplicateIdentityCardWithinSameEvent() {
        EventActivity event = saveEvent("EVT-SAME", "同活动校验", LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 18));
        participantService.create(form(event.getId(), "张三", "440101199001010011"));

        assertThatThrownBy(() -> participantService.create(form(event.getId(), "李四", "440101199001010011")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("同一活动内身份证号不能重复");
    }

    @Test
    void create_shouldRejectDuplicateIdentityCardAcrossOverlappingEvents() {
        EventActivity event1 = saveEvent("EVT-OVER-1", "重叠活动一", LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 18));
        EventActivity event2 = saveEvent("EVT-OVER-2", "重叠活动二", LocalDate.of(2026, 3, 18), LocalDate.of(2026, 3, 20));
        participantService.create(form(event1.getId(), "张三", "440101199001010011"));

        assertThatThrownBy(() -> participantService.create(form(event2.getId(), "李四", "440101199001010011")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("时间重叠的其他活动");
    }

    @Test
    void create_shouldAllowDuplicateIdentityCardAcrossNonOverlappingEvents() {
        EventActivity event1 = saveEvent("EVT-SPLIT-1", "非重叠活动一", LocalDate.of(2026, 3, 15), LocalDate.of(2026, 3, 18));
        EventActivity event2 = saveEvent("EVT-SPLIT-2", "非重叠活动二", LocalDate.of(2026, 3, 19), LocalDate.of(2026, 3, 21));
        participantService.create(form(event1.getId(), "张三", "440101199001010011"));
        participantService.create(form(event2.getId(), "李四", "440101199001010011"));

        assertThat(participantRepository.findAll()).hasSize(2);
    }

    private ParticipantService.ParticipantForm form(Long eventId, String name, String identityCard) {
        return new ParticipantService.ParticipantForm(
                eventId,
                name,
                Gender.MALE,
                ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 17),
                "13800000000",
                identityCard,
                "测试"
        );
    }

    private EventActivity saveEvent(String code, String name, LocalDate startDate, LocalDate endDate) {
        EventActivity event = new EventActivity();
        event.setCode(code);
        event.setName(name);
        event.setStatus(EventStatus.PUBLISHED);
        event.setStartDate(startDate);
        event.setEndDate(endDate);
        event.setProvince("广东省");
        event.setCity("广州市");
        event.setCounty("天河区");
        return eventActivityRepository.save(event);
    }
}
