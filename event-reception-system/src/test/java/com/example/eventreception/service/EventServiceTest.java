package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.enums.EventStatus;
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

@SpringBootTest
class EventServiceTest {

    @Autowired
    private EventService eventService;
    @Autowired
    private EventActivityRepository eventActivityRepository;
    @Autowired
    private StayAssignmentRepository stayAssignmentRepository;
    @Autowired
    private BedRepository bedRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private ParticipantRepository participantRepository;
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
    void createAndUpdate_shouldPersistProvinceCityAndCounty() {
        eventService.create(new EventService.EventForm(
                "EVT-AREA-1",
                "活动地区测试",
                EventStatus.PUBLISHED,
                LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 18),
                "广东省",
                "广州市",
                "天河区",
                "首场测试"
        ));

        EventActivity created = eventActivityRepository.findAll().get(0);
        assertThat(created.getProvince()).isEqualTo("广东省");
        assertThat(created.getCity()).isEqualTo("广州市");
        assertThat(created.getCounty()).isEqualTo("天河区");

        eventService.update(created.getId(), new EventService.EventForm(
                "EVT-AREA-1",
                "活动地区测试",
                EventStatus.IN_PROGRESS,
                LocalDate.of(2026, 3, 15),
                LocalDate.of(2026, 3, 19),
                "广东省",
                "深圳市",
                "南山区",
                "已切换接待地区"
        ));

        EventActivity updated = eventActivityRepository.findById(created.getId()).orElseThrow();
        assertThat(updated.getProvince()).isEqualTo("广东省");
        assertThat(updated.getCity()).isEqualTo("深圳市");
        assertThat(updated.getCounty()).isEqualTo("南山区");
        assertThat(updated.getDescription()).isEqualTo("已切换接待地区");
        assertThat(updated.getStatus()).isEqualTo(EventStatus.IN_PROGRESS);
    }
}
