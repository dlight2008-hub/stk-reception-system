package com.example.eventreception.service;

import com.example.eventreception.domain.entity.Bed;
import com.example.eventreception.domain.entity.EventActivity;
import com.example.eventreception.domain.entity.Room;
import com.example.eventreception.domain.enums.ParticipantCategory;
import com.example.eventreception.domain.enums.RoomGenderPolicy;
import com.example.eventreception.repository.BedRepository;
import com.example.eventreception.repository.EventActivityRepository;
import com.example.eventreception.repository.RoomRepository;
import com.example.eventreception.repository.StayAssignmentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.IntStream;

@Service
@Transactional
public class RoomService {
    private final RoomRepository roomRepository;
    private final EventActivityRepository eventActivityRepository;
    private final BedRepository bedRepository;
    private final StayAssignmentRepository stayAssignmentRepository;

    public RoomService(RoomRepository roomRepository, EventActivityRepository eventActivityRepository,
                       BedRepository bedRepository, StayAssignmentRepository stayAssignmentRepository) {
        this.roomRepository = roomRepository;
        this.eventActivityRepository = eventActivityRepository;
        this.bedRepository = bedRepository;
        this.stayAssignmentRepository = stayAssignmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Room> findAll() {
        return roomRepository.findAllByOrderByEventIdAscRoomNoAsc();
    }

    @Transactional(readOnly = true)
    public List<Bed> findBeds(Long roomId) {
        return bedRepository.findByRoomIdOrderBySortOrderAsc(roomId);
    }

    public void create(RoomForm form) {
        Room room = new Room();
        apply(room, form);
        Room saved = roomRepository.save(room);
        initBeds(saved, form.capacity());
    }

    public void update(Long id, RoomForm form) {
        Room room = roomRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("房间不存在: " + id));
        apply(room, form);
        Room saved = roomRepository.save(room);
        syncBeds(saved, form.capacity());
    }

    public void delete(Long id) {
        List<Bed> beds = bedRepository.findByRoomIdOrderBySortOrderAsc(id);
        boolean assigned = beds.stream().anyMatch(bed -> stayAssignmentRepository.countByBedId(bed.getId()) > 0);
        if (assigned) {
            throw new IllegalArgumentException("当前房间已有床位分配记录，不能删除");
        }
        bedRepository.deleteAll(beds);
        roomRepository.deleteById(id);
    }

    public void reinitBeds(Long roomId, Integer count) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new IllegalArgumentException("房间不存在: " + roomId));
        syncBeds(room, count);
    }

    private void apply(Room room, RoomForm form) {
        if (form.capacity() == null || form.capacity() <= 0) {
            throw new IllegalArgumentException("房间容量必须大于 0");
        }
        EventActivity event = eventActivityRepository.findById(form.eventId())
                .orElseThrow(() -> new IllegalArgumentException("活动不存在: " + form.eventId()));
        room.setEvent(event);
        room.setRoomNo(form.roomNo());
        room.setRoomName(form.roomName());
        room.setCapacity(form.capacity());
        room.setCategory(form.category());
        room.setGenderPolicy(form.genderPolicy());
    }

    private void syncBeds(Room room, Integer count) {
        List<Bed> existing = bedRepository.findByRoomIdOrderBySortOrderAsc(room.getId());
        boolean assigned = existing.stream().anyMatch(bed -> stayAssignmentRepository.countByBedId(bed.getId()) > 0);
        if (assigned) {
            throw new IllegalArgumentException("当前房间已有床位分配记录，不能重新初始化床位");
        }
        bedRepository.deleteAll(existing);
        initBeds(room, count);
    }

    private void initBeds(Room room, Integer count) {
        List<Bed> beds = IntStream.rangeClosed(1, count)
                .mapToObj(index -> {
                    Bed bed = new Bed();
                    bed.setRoom(room);
                    bed.setBedNo(room.getRoomNo() + "-" + index);
                    bed.setSortOrder(index);
                    return bed;
                })
                .toList();
        bedRepository.saveAll(beds);
    }

    public record RoomForm(Long eventId, String roomNo, String roomName, Integer capacity,
                           ParticipantCategory category, RoomGenderPolicy genderPolicy) {
    }
}
