package com.example.eventreception.repository;

import com.example.eventreception.domain.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findAllByOrderByEventIdAscRoomNoAsc();

    long countByEventId(Long eventId);
}
