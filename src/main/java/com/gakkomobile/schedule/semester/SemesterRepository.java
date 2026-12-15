package com.gakkomobile.schedule.semester;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
interface SemesterRepository extends JpaRepository<SemesterEntity, UUID> {
}
