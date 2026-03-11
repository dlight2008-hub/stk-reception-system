package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.Participant;
import com.example.eventreception.domain.enums.Gender;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.ParticipantRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional
public class ParticipantService {
    private final ParticipantRepository participantRepository;
    private final EventActivityRepository eventActivityRepository;

    public ParticipantService(ParticipantRepository participantRepository, EventActivityRepository eventActivityRepository) {
        this.participantRepository = participantRepository;
        this.eventActivityRepository = eventActivityRepository;
    }

    @Transactional(readOnly = true)
    public List<Participant> findAll() {
        return participantRepository.findAllByOrderByEventIdAscNameAsc();
    }

    public void create(ParticipantForm form) {
        Participant participant = new Participant();
        apply(participant, form);
        participantRepository.save(participant);
    }

    public void update(Long id, ParticipantForm form) {
        Participant participant = participantRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("人员不存在: " + id));
        apply(participant, form);
        participantRepository.save(participant);
    }

    public void delete(Long id) {
        participantRepository.deleteById(id);
    }

    private void apply(Participant participant, ParticipantForm form) {
        if (form.attendStartDate().isAfter(form.attendEndDate())) {
            throw new IllegalArgumentException("参会开始日期不能晚于结束日期");
        }
        EventActivity event = eventActivityRepository.findById(form.eventId())
                .orElseThrow(() -> new IllegalArgumentException("活动不存在: " + form.eventId()));
        participant.setEvent(event);
        participant.setName(form.name());
        participant.setGender(form.gender());
        participant.setCategory(form.category());
        participant.setAttendStartDate(form.attendStartDate());
        participant.setAttendEndDate(form.attendEndDate());
        participant.setStayNights((int) ChronoUnit.DAYS.between(form.attendStartDate(), form.attendEndDate()));
        participant.setPhone(form.phone());
        participant.setNotes(form.notes());
    }

    public record ParticipantForm(Long eventId, String name, Gender gender, ParticipantCategory category,
                                  LocalDate attendStartDate, LocalDate attendEndDate, String phone, String notes) {
    }
}
