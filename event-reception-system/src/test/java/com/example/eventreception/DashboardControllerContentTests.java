package com.example.eventreception;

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
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DashboardControllerContentTests {

    @Autowired
    private MockMvc mockMvc;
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
    void dashboardShouldHideDraftEventsFromOngoingSectionAndShowZeroBedCopy() throws Exception {
        LocalDate today = LocalDate.now();
        saveEvent("EVT-DRAFT", "草稿活动", EventStatus.DRAFT, today.minusDays(1), today.plusDays(1));
        saveEvent("EVT-LIVE", "正式活动", EventStatus.IN_PROGRESS, today.minusDays(1), today.plusDays(1));

        mockMvc.perform(get("/dashboard"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("EVT-LIVE - 正式活动")))
                .andExpect(content().string(org.hamcrest.Matchers.not(org.hamcrest.Matchers.containsString("EVT-DRAFT - 草稿活动"))))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("当前尚未配置床位")));
    }

    private EventActivity saveEvent(String code, String name, EventStatus status, LocalDate startDate, LocalDate endDate) {
        EventActivity event = new EventActivity();
        event.setCode(code);
        event.setName(name);
        event.setStatus(status);
        event.setStartDate(startDate);
        event.setEndDate(endDate);
        return eventActivityRepository.save(event);
    }
}
