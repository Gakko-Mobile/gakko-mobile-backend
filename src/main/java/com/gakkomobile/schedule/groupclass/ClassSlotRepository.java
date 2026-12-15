package com.gakkomobile.schedule.groupclass;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.lang.NonNull;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.UUID;

@Repository
interface ClassSlotRepository extends JpaRepository<ClassSlotEntity, UUID>, JpaSpecificationExecutor<ClassSlotEntity> {
    boolean existsByGroupClassId(UUID groupClassId);

    boolean existsByGroupClassIdAndClassDate(UUID groupClassId, LocalDate classDate);

    @Override
    @EntityGraph(attributePaths = {"groupClass.subject", "groupClass.room.building"})
    @NonNull
    Page<ClassSlotEntity> findAll(Specification<ClassSlotEntity> specification, @NonNull Pageable pageable);
}
