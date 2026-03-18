package com.example.eventreception.service;

import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.enums.EventStatus;
import com.example.eventreception.repository.EventActivityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@Transactional
public class EventService {
    private final EventActivityRepository eventActivityRepository;

    public EventService(EventActivityRepository eventActivityRepository) {
        this.eventActivityRepository = eventActivityRepository;
    }

    @Transactional(readOnly = true)
    public List<EventActivity> findAll() {
        return eventActivityRepository.findAll();
    }

    public void create(EventForm form) {
        EventActivity event = new EventActivity();
        apply(event, form);
        eventActivityRepository.save(event);
    }

    public void update(Long id, EventForm form) {
        EventActivity event = eventActivityRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("活动不存在: " + id));
        apply(event, form);
        eventActivityRepository.save(event);
    }

    public void delete(Long id) {
        eventActivityRepository.deleteById(id);
    }

    private void apply(EventActivity event, EventForm form) {
        if (form.startDate().isAfter(form.endDate())) {
            throw new IllegalArgumentException("活动开始日期不能晚于结束日期");
        }
        event.setCode(form.code());
        event.setName(form.name());
        event.setStatus(form.status());
        event.setStartDate(form.startDate());
        event.setEndDate(form.endDate());
        event.setProvince(normalize(form.province()));
        event.setCity(normalize(form.city()));
        event.setCounty(normalize(form.county()));
        event.setDescription(form.description());
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public record EventForm(String code, String name, EventStatus status, LocalDate startDate, LocalDate endDate,
                            String province, String city, String county, String description) {
    }
}
