package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.schedule.academicgroup.AcademicGroupEntity;
import com.gakkomobile.schedule.academicgroup.GroupMembershipEntity;
import com.gakkomobile.security.user.UserEntity;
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
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            addDateRange(predicates, root, cb, criteria);
            addBuilding(predicates, root, cb, criteria);
            addClassTypes(predicates, root, criteria);
            addGroupFilters(predicates, root, query, cb, criteria);
            addUserFilter(predicates, root, query, cb, criteria);
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void addDateRange(
            List<Predicate> predicates,
            Root<ClassSlotEntity> root,
            CriteriaBuilder cb,
            GroupClassSearchCriteria criteria
    ) {
        if (Objects.nonNull(criteria.startDate())) {
            predicates.add(cb.greaterThanOrEqualTo(root.get("classDate"), criteria.startDate()));
        }
        if (Objects.nonNull(criteria.endDate())) {
            predicates.add(cb.lessThanOrEqualTo(root.get("classDate"), criteria.endDate()));
        }
    }

    private static void addBuilding(
            List<Predicate> predicates,
            Root<ClassSlotEntity> root,
            CriteriaBuilder cb,
            GroupClassSearchCriteria criteria
    ) {
        if (Objects.isNull(criteria.buildingId())) {
            return;
        }
        predicates.add(cb.equal(
                root.get("groupClass").get("room").get("building").get("id"),
                criteria.buildingId()
        ));
    }

    private static void addClassTypes(
            List<Predicate> predicates,
            Root<ClassSlotEntity> root,
            GroupClassSearchCriteria criteria
    ) {
        if (isEmpty(criteria.classTypes())) {
            return;
        }
        predicates.add(root.get("groupClass").get("subject").get("type").in(criteria.classTypes()));
    }

    /**
     * Study, semester and group ids are applied to the same group, so a class matches when
     * at least one of its groups satisfies all provided group filters.
     */
    private static void addGroupFilters(
            List<Predicate> predicates,
            Root<ClassSlotEntity> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            GroupClassSearchCriteria criteria
    ) {
        if (Objects.isNull(criteria.studyId())
                && Objects.isNull(criteria.semesterId())
                && isEmpty(criteria.groupIds())) {
            return;
        }
        predicates.add(cb.exists(groupExists(root, query, cb, criteria)));
    }

    /**
     * Matches classes attended by the user as a student (through group membership)
     * or taught by the user as a lecturer.
     */
    private static void addUserFilter(
            List<Predicate> predicates,
            Root<ClassSlotEntity> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            GroupClassSearchCriteria criteria
    ) {
        if (Objects.isNull(criteria.userEmail())) {
            return;
        }
        predicates.add(cb.or(
                cb.exists(studentExists(root, query, cb, criteria.userEmail())),
                cb.exists(lecturerExists(root, query, cb, criteria.userEmail()))
        ));
    }

    private static Subquery<Integer> groupExists(
            Root<ClassSlotEntity> root,
            CriteriaQuery<?> query,
            CriteriaBuilder cb,
            GroupClassSearchCriteria criteria
    ) {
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

        return subquery.select(cb.literal(1)).where(predicates.toArray(Predicate[]::new));
    }

    private static Subquery<Integer> studentExists(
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

    private static Subquery<Integer> lecturerExists(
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
