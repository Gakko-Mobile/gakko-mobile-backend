package com.gakkomobile.security.user;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserRepository extends JpaRepository<UserEntity, UUID> {
    Optional<UserEntity> findByEmail(String email);

    boolean existsByIndexNumber(String index);

    boolean existsByEmail(String email);

    boolean existsByPesel(String pesel);

    @Query("""
        SELECT u FROM UserEntity u
        WHERE (:filterByRole = false OR u.role IN :roles)
          AND (
            :search IS NULL OR :search = ''
            OR LOWER(CONCAT(u.firstName, ' ', u.lastName)) LIKE LOWER(CONCAT('%', :search, '%'))
            OR LOWER(CONCAT(u.lastName, ' ', u.firstName)) LIKE LOWER(CONCAT('%', :search, '%'))
            OR (
              :includeIndex = true
              AND LOWER(u.indexNumber) LIKE LOWER(CONCAT('%', :search, '%'))
            )
          )
        """)
    Page<UserEntity> search(
            @Param("search") String search,
            @Param("filterByRole") boolean filterByRole,
            @Param("roles") Collection<Role> roles,
            @Param("includeIndex") boolean includeIndex,
            Pageable pageable
    );
}
