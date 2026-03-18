package com.example.eventreception.service;

import com.example.eventreception.domain.entity.Bed;
import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.entity.StayAssignment;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.OccupancyStatus;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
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
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class DashboardServiceTest {

    @Autowired
    private DashboardService dashboardService;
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
    @Autowired
    private EventActivityRepository eventActivityRepository;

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
    void loadDashboard_shouldIgnoreCancelledAssignmentsAndPickMostPressuredFocusEvent() {
        LocalDate today = LocalDate.now();

        EventActivity highPressureEvent = saveEvent("EVT-HIGH", "高压活动", EventStatus.IN_PROGRESS, today.minusDays(1), today.plusDays(1));
        EventActivity lowerPressureEvent = saveEvent("EVT-LOW", "低压活动", EventStatus.PUBLISHED, today.minusDays(1), today.plusDays(1));

        Room highRoom = saveRoom(highPressureEvent, "A101", ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY, 2);
        Bed highBed1 = saveBed(highRoom, 1);
        saveBed(highRoom, 2);

        Room lowRoom = saveRoom(lowerPressureEvent, "B201", ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY, 2);
        Bed lowBed1 = saveBed(lowRoom, 1);
        saveBed(lowRoom, 2);

        Participant highP1 = saveParticipant(highPressureEvent, "高压-1");
        Participant highP2 = saveParticipant(highPressureEvent, "高压-2");
        Participant highP3 = saveParticipant(highPressureEvent, "高压-3");
        Participant lowP1 = saveParticipant(lowerPressureEvent, "低压-1");
        Participant lowP2 = saveParticipant(lowerPressureEvent, "低压-2");

        saveAssignment(highPressureEvent, highP1, highRoom, highBed1, OccupancyStatus.CANCELLED);
        saveAssignment(lowerPressureEvent, lowP1, lowRoom, lowBed1, OccupancyStatus.CHECKED_IN);

        DashboardService.DashboardView view = dashboardService.loadDashboard();

        assertThat(view.assignedBedCount()).isEqualTo(1);
        assertThat(view.pendingAssignments()).isEqualTo(4);
        assertThat(view.availableBeds()).isEqualTo(3);
        assertThat(view.occupancyRate()).isEqualTo(25);
        assertThat(view.focusEvent()).isNotNull();
        assertThat(view.focusEvent().eventName()).isEqualTo("高压活动");
        assertThat(view.focusEvent().pendingAssignments()).isEqualTo(3);
        assertThat(view.ongoingEventSummaries())
                .anyMatch(summary -> summary.eventName().equals("高压活动")
                        && summary.assignedBedCount() == 0
                        && summary.pendingAssignments() == 3)
                .anyMatch(summary -> summary.eventName().equals("低压活动")
                        && summary.assignedBedCount() == 1
                        && summary.pendingAssignments() == 1);
    }

    private EventActivity saveEvent(String code, String name, EventStatus status, LocalDate start, LocalDate end) {
        EventActivity event = new EventActivity();
        event.setCode(code);
        event.setName(name);
        event.setStatus(status);
        event.setStartDate(start);
        event.setEndDate(end);
        return eventActivityRepository.save(event);
    }

    private Room saveRoom(EventActivity event, String roomNo, ParticipantCategory category, RoomGenderPolicy policy, int capacity) {
        Room room = new Room();
        room.setEvent(event);
        room.setRoomNo(roomNo);
        room.setRoomName(roomNo);
        room.setCategory(category);
        room.setGenderPolicy(policy);
        room.setCapacity(capacity);
        return roomRepository.save(room);
    }

    private Bed saveBed(Room room, int sortOrder) {
        Bed bed = new Bed();
        bed.setRoom(room);
        bed.setSortOrder(sortOrder);
        bed.setBedNo(room.getRoomNo() + "-" + sortOrder);
        return bedRepository.save(bed);
    }

    private Participant saveParticipant(EventActivity event, String name) {
        Participant participant = new Participant();
        participant.setEvent(event);
        participant.setName(name);
        participant.setGender(Gender.MALE);
        participant.setCategory(ParticipantCategory.CATEGORY_A);
        participant.setAttendStartDate(event.getStartDate());
        participant.setAttendEndDate(event.getEndDate());
        participant.setStayNights((int) ChronoUnit.DAYS.between(event.getStartDate(), event.getEndDate()));
        return participantRepository.save(participant);
    }

    private StayAssignment saveAssignment(EventActivity event, Participant participant, Room room, Bed bed, OccupancyStatus status) {
        StayAssignment assignment = new StayAssignment();
        assignment.setEvent(event);
        assignment.setParticipant(participant);
        assignment.setRoom(room);
        assignment.setBed(bed);
        assignment.setCheckInDate(participant.getAttendStartDate());
        assignment.setCheckOutDate(participant.getAttendEndDate());
        assignment.setStatus(status);
        return stayAssignmentRepository.save(assignment);
    }
}
