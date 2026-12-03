package com.gakkomobile.groupclass;

import com.gakkomobile.academicgroup.AcademicGroupEntity;
import com.gakkomobile.groupmembership.GroupMembershipEntity;
import com.gakkomobile.user.UserEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;

final class ClassSlotSpecifications {

    private ClassSlotSpecifications() {
    }

    static Specification<ClassSlotEntity> matching(GroupClassSearchCriteria criteria) {
        return dateBetween(criteria)
                .and(inBuilding(criteria))
                .and(ofClassTypes(criteria))
                .and(forGroups(criteria))
                .and(forUser(criteria));
    }

    private static Specification<ClassSlotEntity> dateBetween(GroupClassSearchCriteria criteria) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (Objects.nonNull(criteria.startDate())) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("classDate"), criteria.startDate()));
            }
            if (Objects.nonNull(criteria.endDate())) {
                predicates.add(cb.lessThanOrEqualTo(root.get("classDate"), criteria.endDate()));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Specification<ClassSlotEntity> inBuilding(GroupClassSearchCriteria criteria) {
        return (root, query, cb) -> Objects.isNull(criteria.buildingId())
                ? cb.conjunction()
                : cb.equal(
                        root.get("groupClass").get("room").get("building").get("id"),
                        criteria.buildingId()
                );
    }

    private static Specification<ClassSlotEntity> ofClassTypes(GroupClassSearchCriteria criteria) {
        return (root, query, cb) -> isEmpty(criteria.classTypes())
                ? cb.conjunction()
                : root.get("groupClass").get("subject").get("type").in(criteria.classTypes());
    }

    /**
     * Study, semester and group ids are applied to the same group, so a class matches when
     * at least one of its groups satisfies all provided group filters.
     */
    private static Specification<ClassSlotEntity> forGroups(GroupClassSearchCriteria criteria) {
        return (root, query, cb) -> {
            if (Objects.isNull(criteria.studyId())
                    && Objects.isNull(criteria.semesterId())
                    && isEmpty(criteria.groupIds())) {
                return cb.conjunction();
            }

            Subquery<Integer> subquery = query.subquery(Integer.class);
            Root<ClassSlotEntity> slot = subquery.correlate(root);
            Join<GroupClassEntity, AcademicGroupEntity> group = slot.join("groupClass").join("groups");

            List<Predicate> predicates = new ArrayList<>();
            if (Objects.nonNull(criteria.studyId())) {
                predicates.add(cb.equal(group.get("studies").get("id"), criteria.studyId()));
            }
            if (Objects.nonNull(criteria.semesterId())) {
                predicates.add(cb.equal(group.get("semester").get("id"), criteria.semesterId()));
            }
            if (!isEmpty(criteria.groupIds())) {
                predicates.add(group.get("id").in(criteria.groupIds()));
            }

            subquery.select(cb.literal(1)).where(predicates.toArray(Predicate[]::new));

            return cb.exists(subquery);
        };
    }

    /**
     * Matches classes attended by the user as a student (through group membership)
     * or taught by the user as a lecturer.
     */
    private static Specification<ClassSlotEntity> forUser(GroupClassSearchCriteria criteria) {
        return (root, query, cb) -> {
            if (Objects.isNull(criteria.userEmail())) {
                return cb.conjunction();
            }

            return cb.or(
                    cb.exists(studentSubquery(root, query, cb, criteria.userEmail())),
                    cb.exists(lecturerSubquery(root, query, cb, criteria.userEmail()))
            );
        };
    }

    private static Subquery<Integer> studentSubquery(
            Root<ClassSlotEntity> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            String email
    ) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ClassSlotEntity> slot = subquery.correlate(root);
        Join<GroupClassEntity, AcademicGroupEntity> group = slot.join("groupClass").join("groups");
        Root<GroupMembershipEntity> membership = subquery.from(GroupMembershipEntity.class);

        return subquery.select(cb.literal(1)).where(
                cb.equal(membership.get("group"), group),
                cb.equal(membership.<UserEntity>get("user").get("email"), email)
        );
    }

    private static Subquery<Integer> lecturerSubquery(
            Root<ClassSlotEntity> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            String email
    ) {
        Subquery<Integer> subquery = query.subquery(Integer.class);
        Root<ClassSlotEntity> slot = subquery.correlate(root);
        Join<GroupClassEntity, UserEntity> lecturer = slot.join("groupClass").join("lecturers");

        return subquery.select(cb.literal(1)).where(cb.equal(lecturer.get("email"), email));
    }

    private static boolean isEmpty(Collection<?> values) {
        return Objects.isNull(values) || values.isEmpty();
    }
}
