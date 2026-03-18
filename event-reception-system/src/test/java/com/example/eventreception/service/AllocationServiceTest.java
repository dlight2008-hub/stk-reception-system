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
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class AllocationServiceTest {

    @Autowired
    private AllocationService allocationService;
    @Autowired
    private StayAssignmentRepository stayAssignmentRepository;
    @Autowired
    private ParticipantRepository participantRepository;
    @Autowired
    private BedRepository bedRepository;
    @Autowired
    private RoomRepository roomRepository;
    @Autowired
    private EventActivityRepository eventActivityRepository;
    @Autowired
    private MaterialDefinitionRepository materialDefinitionRepository;
    @Autowired
    private MaterialStatSnapshotRepository materialStatSnapshotRepository;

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
    void autoAssign_shouldAllocateCompatibleParticipantsAndSkipUnmatchedOnes() {
        EventActivity event = saveEvent("EVT-AUTO-1", LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 14));
        Room maleRoom = saveRoom(event, "A101", ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY, 2);
        Room femaleRoom = saveRoom(event, "A102", ParticipantCategory.CATEGORY_B, RoomGenderPolicy.FEMALE_ONLY, 1);
        Bed maleBed1 = saveBed(maleRoom, 1);
        Bed maleBed2 = saveBed(maleRoom, 2);
        Bed femaleBed1 = saveBed(femaleRoom, 1);

        Participant maleParticipant = saveParticipant(event, "张三", Gender.MALE, ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        Participant femaleParticipant = saveParticipant(event, "李四", Gender.FEMALE, ParticipantCategory.CATEGORY_B,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        Participant unmatchedParticipant = saveParticipant(event, "王五", Gender.MALE, ParticipantCategory.CATEGORY_B,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));

        AllocationService.AutoAssignResult result = allocationService.autoAssign();

        List<StayAssignment> assignments = stayAssignmentRepository.findAll();
        assertThat(result.totalCount()).isEqualTo(3);
        assertThat(result.successCount()).isEqualTo(2);
        assertThat(result.failures()).hasSize(1);
        assertThat(result.failures().get(0).participantId()).isEqualTo(unmatchedParticipant.getId());
        assertThat(assignments).hasSize(2);
        assertThat(assignments).anyMatch(assignment -> assignment.getParticipant().getId().equals(maleParticipant.getId())
                && assignment.getBed().getId().equals(maleBed1.getId()));
        assertThat(assignments).anyMatch(assignment -> assignment.getParticipant().getId().equals(femaleParticipant.getId())
                && assignment.getBed().getId().equals(femaleBed1.getId()));
        assertThat(assignments).noneMatch(assignment -> assignment.getParticipant().getId().equals(unmatchedParticipant.getId()));
        assertThat(assignments).noneMatch(assignment -> assignment.getBed().getId().equals(maleBed2.getId())
                && assignment.getParticipant().getId().equals(maleParticipant.getId()));
    }

    @Test
    void autoAssign_shouldPreferPartiallyUsedRoomToReduceFragmentation() {
        EventActivity event = saveEvent("EVT-AUTO-2", LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 14));
        Room room101 = saveRoom(event, "A101", ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY, 2);
        Room room102 = saveRoom(event, "A102", ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY, 2);
        Bed room101Bed1 = saveBed(room101, 1);
        Bed room101Bed2 = saveBed(room101, 2);
        saveBed(room102, 1);
        saveBed(room102, 2);

        Participant existing = saveParticipant(event, "已入住", Gender.MALE, ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        Participant waiting = saveParticipant(event, "待分配", Gender.MALE, ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        saveAssignment(event, existing, room101, room101Bed1, OccupancyStatus.CHECKED_IN);

        AllocationService.AutoAssignResult result = allocationService.autoAssign();

        assertThat(result.successCount()).isEqualTo(1);
        List<StayAssignment> assignments = stayAssignmentRepository.findAll();
        assertThat(assignments).anyMatch(assignment -> assignment.getParticipant().getId().equals(waiting.getId())
                && assignment.getBed().getId().equals(room101Bed2.getId()));
    }

    @Test
    void loadPage_shouldBuildSummaryAndCandidateStatusForAllocationView() {
        EventActivity event = saveEvent("EVT-AUTO-3", LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 14));
        Room room101 = saveRoom(event, "A101", ParticipantCategory.CATEGORY_A, RoomGenderPolicy.MALE_ONLY, 2);
        Room room102 = saveRoom(event, "A102", ParticipantCategory.CATEGORY_B, RoomGenderPolicy.FEMALE_ONLY, 1);
        Bed room101Bed1 = saveBed(room101, 1);
        saveBed(room101, 2);
        saveBed(room102, 1);

        Participant assigned = saveParticipant(event, "已入住", Gender.MALE, ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        Participant autoCandidate = saveParticipant(event, "可自动", Gender.MALE, ParticipantCategory.CATEGORY_A,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        saveParticipant(event, "需人工", Gender.MALE, ParticipantCategory.CATEGORY_B,
                LocalDate.of(2026, 3, 10), LocalDate.of(2026, 3, 12));
        saveAssignment(event, assigned, room101, room101Bed1, OccupancyStatus.CHECKED_IN);

        AllocationService.AllocationPageView view = allocationService.loadPage();

        assertThat(view.summary().pendingParticipants()).isEqualTo(2);
        assertThat(view.summary().autoAssignableParticipants()).isEqualTo(1);
        assertThat(view.summary().manualReviewParticipants()).isEqualTo(1);
        assertThat(view.summary().availableBeds()).isEqualTo(2);
        assertThat(view.summary().activeAssignments()).isEqualTo(1);
        assertThat(view.roomBlocks()).anyMatch(room -> room.roomNo().equals("A101")
                && room.occupancyLabel().equals("部分入住")
                && room.occupiedBeds().equals(1L)
                && room.genderPolicy().equals("男房")
                && room.occupancyDetail().contains("仍有 1 个床位可补位"));
        assertThat(view.autoAssignCandidates()).anyMatch(candidate -> candidate.participantName().equals("可自动")
                && candidate.canAssign()
                && candidate.statusLabel().equals("可自动分配")
                && candidate.suggestedGenderPolicy().equals("男房")
                && candidate.note().contains("优先填满已部分入住房间"));
        assertThat(view.autoAssignCandidates()).anyMatch(candidate -> candidate.participantName().equals("需人工")
                && !candidate.canAssign()
                && candidate.statusLabel().equals("需人工处理"));
    }

    private EventActivity saveEvent(String code, LocalDate start, LocalDate end) {
        EventActivity event = new EventActivity();
        event.setCode(code);
        event.setName(code);
        event.setStatus(EventStatus.PUBLISHED);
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

    private Participant saveParticipant(EventActivity event, String name, Gender gender, ParticipantCategory category,
                                        LocalDate start, LocalDate end) {
        Participant participant = new Participant();
        participant.setEvent(event);
        participant.setName(name);
        participant.setGender(gender);
        participant.setCategory(category);
        participant.setAttendStartDate(start);
        participant.setAttendEndDate(end);
        participant.setStayNights((int) ChronoUnit.DAYS.between(start, end));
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
