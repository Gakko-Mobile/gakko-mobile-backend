package com.gakkomobile.schedule.academicgroup;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Set;
import java.util.UUID;

@Repository
interface AcademicGroupRepository extends JpaRepository<AcademicGroupEntity, UUID> {
    boolean existsByName(String name);

    @Query("""
        SELECT g FROM AcademicGroupEntity g
        WHERE (:studiesId IS NULL OR g.studies.id = :studiesId)
        AND (:academicYear IS NULL OR g.academicYear = :academicYear)
        AND (:semesterId IS NULL OR g.semester.id = :semesterId)
        """)
    Page<AcademicGroupEntity> searchByStudiesIdAndAcademicYearAndSemesterId(
            @Param("studiesId") UUID studiesId,
            @Param("academicYear") String academicYear,
            @Param("semesterId") UUID semesterId,
            Pageable pageable
    );

    Set<AcademicGroupEntity> findAllByIdIn(Set<UUID> ids);
}
