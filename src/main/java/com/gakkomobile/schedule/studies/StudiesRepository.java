package com.gakkomobile.schedule.studies;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
interface StudiesRepository extends JpaRepository<StudiesEntity, UUID> {
}
