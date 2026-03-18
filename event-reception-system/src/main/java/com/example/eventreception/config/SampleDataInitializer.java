package com.example.eventreception.config;

import com.example.eventreception.domain.entity.Bed;
import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.MaterialDefinition;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.entity.StayAssignment;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.MaterialTargetType;
import com.example.eventreception.domain.enums.OccupancyStatus;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
import com.example.eventreception.repository.BedRepository;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.MaterialDefinitionRepository;
import com.example.eventreception.repository.ParticipantRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.repository.StayAssignmentRepository;
import com.example.eventreception.service.MaterialService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class SampleDataInitializer {

    @Bean
    CommandLineRunner initSampleData(EventActivityRepository eventRepository,
                                     ParticipantRepository participantRepository,
                                     RoomRepository roomRepository,
                                     BedRepository bedRepository,
                                     StayAssignmentRepository stayAssignmentRepository,
                                     MaterialDefinitionRepository materialDefinitionRepository,
                                     MaterialService materialService) {
        return args -> {
            if (eventRepository.count() > 0) {
                backfillMaterialsIfMissing(eventRepository, roomRepository, materialDefinitionRepository, materialService);
                return;
            }

            EventActivity event1 = new EventActivity();
            event1.setCode("EVT-202603");
            event1.setName("春季活动接待演练");
            event1.setStatus(EventStatus.IN_PROGRESS);
            event1.setStartDate(LocalDate.now().minusDays(1));
            event1.setEndDate(LocalDate.now().plusDays(2));
            event1.setProvince("广东省");
            event1.setCity("广州市");
            event1.setCounty("天河区");
            event1.setDescription("用于演示活动、人员、房间与床位管理流程");

            EventActivity event2 = new EventActivity();
            event2.setCode("EVT-202604");
            event2.setName("四月培训营");
            event2.setStatus(EventStatus.PUBLISHED);
            event2.setStartDate(LocalDate.now().plusDays(20));
            event2.setEndDate(LocalDate.now().plusDays(24));
            event2.setProvince("浙江省");
            event2.setCity("杭州市");
            event2.setCounty("西湖区");
            event2.setDescription("第二个样例活动");

            eventRepository.saveAll(List.of(event1, event2));

            Room room1 = createRoom(event1, "A101", "A101 双人间", 2, ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY);
            Room room2 = createRoom(event1, "A102", "A102 双人间", 2, ParticipantCategory.CATEGORY_B, RoomGenderPolicy.FEMALE_ONLY);
            Room room3 = createRoom(event2, "B201", "B201 三人间", 3, ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY);
            roomRepository.saveAll(List.of(room1, room2, room3));

            List<Bed> beds = new ArrayList<>();
            beds.addAll(createBeds(room1));
            beds.addAll(createBeds(room2));
            beds.addAll(createBeds(room3));
            bedRepository.saveAll(beds);

            Participant p1 = createParticipant(event1, "张三", Gender.MALE, ParticipantCategory.CATEGORY_A,
                    LocalDate.now().minusDays(1), LocalDate.now().plusDays(1), "13800000001", "440101199001010011", "首批到达");
            Participant p2 = createParticipant(event1, "李四", Gender.FEMALE, ParticipantCategory.CATEGORY_B,
                    LocalDate.now(), LocalDate.now().plusDays(2), "13800000002", "440101199202020022", "需要安静房间");
            Participant p3 = createParticipant(event2, "王五", Gender.MALE, ParticipantCategory.CATEGORY_A,
                    LocalDate.now().plusDays(20), LocalDate.now().plusDays(23), "13800000003", "330106199303030033", "培训讲师");
            participantRepository.saveAll(List.of(p1, p2, p3));

            List<Bed> room1Beds = bedRepository.findByRoomIdOrderBySortOrderAsc(room1.getId());
            List<Bed> room2Beds = bedRepository.findByRoomIdOrderBySortOrderAsc(room2.getId());

            StayAssignment a1 = new StayAssignment();
            a1.setEvent(event1);
            a1.setParticipant(p1);
            a1.setRoom(room1);
            a1.setBed(room1Beds.get(0));
            a1.setCheckInDate(p1.getAttendStartDate());
            a1.setCheckOutDate(p1.getAttendEndDate());
            a1.setStatus(OccupancyStatus.CHECKED_IN);

            StayAssignment a2 = new StayAssignment();
            a2.setEvent(event1);
            a2.setParticipant(p2);
            a2.setRoom(room2);
            a2.setBed(room2Beds.get(0));
            a2.setCheckInDate(p2.getAttendStartDate());
            a2.setCheckOutDate(p2.getAttendEndDate());
            a2.setStatus(OccupancyStatus.RESERVED);

            stayAssignmentRepository.saveAll(List.of(a1, a2));

            MaterialDefinition m1 = createMaterialDefinition(event1, MaterialService.TARGET_TYPE_PARTICIPANT,
                    ParticipantCategory.CATEGORY_A.name(), "洗漱包", 1, "套");
            MaterialDefinition m2 = createMaterialDefinition(event1, MaterialService.TARGET_TYPE_PARTICIPANT,
                    ParticipantCategory.CATEGORY_B.name(), "欢迎手册", 1, "本");
            MaterialDefinition m3 = createMaterialDefinition(event1, MaterialService.TARGET_TYPE_ROOM,
                    ParticipantCategory.CATEGORY_A.name(), "矿泉水", 2, "瓶");
            MaterialDefinition m4 = createMaterialDefinition(event1, MaterialService.TARGET_TYPE_ROOM,
                    ParticipantCategory.CATEGORY_B.name(), "欢迎水果", 1, "份");
            MaterialDefinition m5 = createMaterialDefinition(event2, MaterialTargetType.ROOM,
                    "B201", "投影延长线", 1, "根");
            materialDefinitionRepository.saveAll(List.of(m1, m2, m3, m4, m5));
            materialService.refreshSnapshots(event1.getId());
            materialService.refreshSnapshots(event2.getId());
        };
    }

    private void backfillMaterialsIfMissing(EventActivityRepository eventRepository,
                                            RoomRepository roomRepository,
                                            MaterialDefinitionRepository materialDefinitionRepository,
                                            MaterialService materialService) {
        if (materialDefinitionRepository.count() > 0) {
            eventRepository.findAll().forEach(event -> materialService.refreshSnapshots(event.getId()));
            return;
        }

        List<EventActivity> events = eventRepository.findAll();
        if (events.isEmpty()) {
            return;
        }

        EventActivity event1 = events.stream().findFirst().orElse(null);
        EventActivity event2 = events.size() > 1 ? events.get(1) : null;
        List<MaterialDefinition> definitions = new ArrayList<>();
        if (event1 != null) {
            definitions.add(createMaterialDefinition(event1, MaterialService.TARGET_TYPE_PARTICIPANT,
                    ParticipantCategory.CATEGORY_A.name(), "洗漱包", 1, "套"));
            definitions.add(createMaterialDefinition(event1, MaterialService.TARGET_TYPE_PARTICIPANT,
                    ParticipantCategory.CATEGORY_B.name(), "欢迎手册", 1, "本"));
            definitions.add(createMaterialDefinition(event1, MaterialService.TARGET_TYPE_ROOM,
                    ParticipantCategory.CATEGORY_A.name(), "矿泉水", 2, "瓶"));
            definitions.add(createMaterialDefinition(event1, MaterialService.TARGET_TYPE_ROOM,
                    ParticipantCategory.CATEGORY_B.name(), "欢迎水果", 1, "份"));
        }
        if (event2 != null) {
            String fallbackRoomNo = roomRepository.findAllByOrderByEventIdAscRoomNoAsc().stream()
                    .filter(room -> room.getEvent().getId().equals(event2.getId()))
                    .map(Room::getRoomNo)
                    .findFirst()
                    .orElse("B201");
            definitions.add(createMaterialDefinition(event2, MaterialTargetType.ROOM,
                    fallbackRoomNo, "投影延长线", 1, "根"));
        }
        if (!definitions.isEmpty()) {
            materialDefinitionRepository.saveAll(definitions);
        }
        eventRepository.findAll().forEach(event -> materialService.refreshSnapshots(event.getId()));
    }

    private Room createRoom(EventActivity event, String roomNo, String roomName, int capacity,
                            ParticipantCategory category, RoomGenderPolicy policy) {
        Room room = new Room();
        room.setEvent(event);
        room.setRoomNo(roomNo);
        room.setRoomName(roomName);
        room.setCapacity(capacity);
        room.setCategory(category);
        room.setGenderPolicy(policy);
        return room;
    }

    private List<Bed> createBeds(Room room) {
        List<Bed> result = new ArrayList<>();
        for (int i = 1; i <= room.getCapacity(); i++) {
            Bed bed = new Bed();
            bed.setRoom(room);
            bed.setBedNo(room.getRoomNo() + "-" + i);
            bed.setSortOrder(i);
            result.add(bed);
        }
        return result;
    }

    private MaterialDefinition createMaterialDefinition(EventActivity event,
                                                        MaterialTargetType targetType,
                                                        String targetCode,
                                                        String materialName,
                                                        int unitQty,
                                                        String unit) {
        MaterialDefinition definition = new MaterialDefinition();
        definition.setEvent(event);
        definition.setTargetType(targetType);
        definition.setTargetCode(targetCode);
        definition.setMaterialName(materialName);
        definition.setUnitQty(BigDecimal.valueOf(unitQty));
        definition.setUnit(unit);
        return definition;
    }

    private Participant createParticipant(EventActivity event,
                                          String name,
                                          Gender gender,
                                          ParticipantCategory category,
                                          LocalDate start,
                                          LocalDate end,
                                          String phone,
                                          String identityCard,
                                          String notes) {
        Participant participant = new Participant();
        participant.setEvent(event);
        participant.setName(name);
        participant.setGender(gender);
        participant.setCategory(category);
        participant.setAttendStartDate(start);
        participant.setAttendEndDate(end);
        participant.setStayNights((int) ChronoUnit.DAYS.between(start, end));
        participant.setPhone(phone);
        participant.setIdentityCard(identityCard);
        participant.setNotes(notes);
        return participant;
    }
}
