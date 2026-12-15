package com.gakkomobile.schedule.room;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
interface RoomRepository extends JpaRepository<RoomEntity, UUID> {
    Page<RoomEntity> findAllByBuildingId(UUID buildingId, Pageable pageable);
}
