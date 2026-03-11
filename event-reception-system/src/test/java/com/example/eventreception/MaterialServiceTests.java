package com.example.eventreception;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.MaterialTargetType;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.service.MaterialService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@Transactional
class MaterialServiceTests {

    @Autowired
    private MaterialService materialService;
    @Autowired
    private EventActivityRepository eventActivityRepository;
    @Autowired
    private ParticipantRepository participantRepository;
    @Autowired
    private RoomRepository roomRepository;

    private EventActivity event;

    @BeforeEach
    void setUp() {
        event = new EventActivity();
        event.setCode("TEST-EVT-001");
        event.setName("测试活动");
        event.setStatus(EventStatus.PUBLISHED);
        event.setStartDate(LocalDate.of(2026, 3, 12));
        event.setEndDate(LocalDate.of(2026, 3, 15));
        eventActivityRepository.save(event);

        participantRepository.save(participant("张三", Gender.MALE, ParticipantCategory.CATEGORY_A));
        participantRepository.save(participant("李四", Gender.FEMALE, ParticipantCategory.CATEGORY_A));
        participantRepository.save(participant("王五", Gender.FEMALE, ParticipantCategory.CATEGORY_B));

        roomRepository.save(room("A101", ParticipantCategory.CATEGORY_A));
        roomRepository.save(room("B201", ParticipantCategory.CATEGORY_B));
    }

    @Test
    void shouldAggregateMaterialsByParticipantCategoryAndRoom() {
        materialService.create(new MaterialService.MaterialDefinitionForm(
                event.getId(), MaterialTargetType.PARTICIPANT_CATEGORY, "CATEGORY_A", "洗漱包", BigDecimal.ONE, "套"
        ));
        materialService.create(new MaterialService.MaterialDefinitionForm(
                event.getId(), MaterialTargetType.ROOM_CATEGORY, "CATEGORY_B", "矿泉水", BigDecimal.valueOf(2), "瓶"
        ));
        materialService.create(new MaterialService.MaterialDefinitionForm(
                event.getId(), MaterialTargetType.ROOM, "A101", "插线板", BigDecimal.ONE, "个"
        ));

        MaterialService.MaterialPageView page = materialService.loadPage();
        MaterialService.EventMaterialView eventView = page.eventViews().stream()
                .filter(view -> view.event().getId().equals(event.getId()))
                .findFirst()
                .orElseThrow();

        assertThat(eventView.totalStats())
                .extracting(MaterialService.MaterialAggregate::materialName, MaterialService.MaterialAggregate::totalQty)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("插线板", BigDecimal.valueOf(1.00).setScale(2)),
                        org.assertj.core.groups.Tuple.tuple("洗漱包", BigDecimal.valueOf(2.00).setScale(2)),
                        org.assertj.core.groups.Tuple.tuple("矿泉水", BigDecimal.valueOf(2.00).setScale(2))
                );
    }

    private Participant participant(String name, Gender gender, ParticipantCategory category) {
        Participant participant = new Participant();
        participant.setEvent(event);
        participant.setName(name);
        participant.setGender(gender);
        participant.setCategory(category);
        participant.setAttendStartDate(event.getStartDate());
        participant.setAttendEndDate(event.getEndDate());
        participant.setStayNights(3);
        return participant;
    }

    private Room room(String roomNo, ParticipantCategory category) {
        Room room = new Room();
        room.setEvent(event);
        room.setRoomNo(roomNo);
        room.setRoomName(roomNo + " 房间");
        room.setCapacity(2);
        room.setCategory(category);
        room.setGenderPolicy(RoomGenderPolicy.MALE_ONLY);
        return room;
    }
}
