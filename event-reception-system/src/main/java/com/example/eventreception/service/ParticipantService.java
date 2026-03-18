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
        String normalizedIdentityCard = normalize(form.identityCard());
        validateIdentityCardConflict(participant.getId(), event, normalizedIdentityCard);
        participant.setEvent(event);
        participant.setName(form.name());
        participant.setGender(form.gender());
        participant.setCategory(form.category());
        participant.setAttendStartDate(form.attendStartDate());
        participant.setAttendEndDate(form.attendEndDate());
        participant.setStayNights((int) ChronoUnit.DAYS.between(form.attendStartDate(), form.attendEndDate()));
        participant.setPhone(form.phone());
        participant.setIdentityCard(normalizedIdentityCard);
        participant.setNotes(form.notes());
    }

    private void validateIdentityCardConflict(Long currentParticipantId, EventActivity targetEvent, String identityCard) {
        if (identityCard == null) {
            return;
        }
        List<Participant> candidates = participantRepository.findByIdentityCardOrderByIdAsc(identityCard);
        for (Participant candidate : candidates) {
            if (currentParticipantId != null && currentParticipantId.equals(candidate.getId())) {
                continue;
            }
            if (candidate.getEvent().getId().equals(targetEvent.getId())) {
                throw new IllegalArgumentException("同一活动内身份证号不能重复：" + identityCard);
            }
            if (isOverlap(candidate.getEvent().getStartDate(), candidate.getEvent().getEndDate(),
                    targetEvent.getStartDate(), targetEvent.getEndDate())) {
                throw new IllegalArgumentException("身份证号已在时间重叠的其他活动中使用：" + identityCard);
            }
        }
    }

    private boolean isOverlap(LocalDate start1, LocalDate end1, LocalDate start2, LocalDate end2) {
        return !start1.isAfter(end2) && !start2.isAfter(end1);
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record ParticipantForm(Long eventId, String name, Gender gender, ParticipantCategory category,
                                  LocalDate attendStartDate, LocalDate attendEndDate, String phone,
                                  String identityCard, String notes) {
    }
}
