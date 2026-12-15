package com.gakkomobile.schedule.groupclass;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.security.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;

class GroupClassGetByIdIntegrationTest extends GroupClassIntegrationTest {

    private static final LocalDate FIRST_DATE = LocalDate.of(2026, 12, 7);

    private UUID recurringClassId;
    private UUID oneTimeClassId;

    @BeforeEach
    void seedClasses() {
        // groups: two students in group 1 (one regular, one ITN), one regular student in group 2
        UUID regularInFirst = insertUser(Role.STUDENT, "regular1@pjatk.edu.pl", "Reg", "One").getId();
        UUID itnInFirst = insertUser(Role.STUDENT, "itn1@pjatk.edu.pl", "Itn", "One").getId();
        UUID regularInSecond = insertUser(Role.STUDENT, "regular2@pjatk.edu.pl", "Reg", "Two").getId();
        addToGroup(regularInFirst, groupId, false);
        addToGroup(itnInFirst, groupId, true);
        addToGroup(regularInSecond, secondGroupId, false);

        // slots are inserted out of order on purpose
        recurringClassId = insertClass(subjectId, roomId, LocalTime.of(10, 0), LocalTime.of(11, 30),
                false, Set.of(groupId, secondGroupId), Set.of(lecturerId, secondLecturerId));
        insertSlot(recurringClassId, FIRST_DATE.plusWeeks(2), null);
        insertSlot(recurringClassId, FIRST_DATE, "teams-1");
        insertSlot(recurringClassId, FIRST_DATE.plusWeeks(1), "teams-2");

        oneTimeClassId = insertClass(secondSubjectId, secondRoomId, LocalTime.of(8, 15), LocalTime.of(9, 45),
                true, Set.of(groupId), Set.of(secondLecturerId));
        insertSlot(oneTimeClassId, FIRST_DATE, "teams-once");
    }

    @Test
    @DisplayName("Should return the class with its slots sorted by date")
    void shouldReturnClassWithSlotsSortedByDate() {
        // when and then
        authenticatedClient.get()
                .uri("/api/v1/group-classes/{id}", recurringClassId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(recurringClassId.toString())
                .jsonPath("$.subjectName").isEqualTo("Java Programming")
                .jsonPath("$.subjectCode").isEqualTo("PRG")
                .jsonPath("$.classType").isEqualTo("lecture")
                .jsonPath("$.oneTime").isEqualTo(false)
                .jsonPath("$.building").isEqualTo("Main Campus")
                .jsonPath("$.room").isEqualTo("Aula A")
                .jsonPath("$.startTime").isEqualTo("10:00")
                .jsonPath("$.endTime").isEqualTo("11:30")
                .jsonPath("$.durationInMins").isEqualTo(90)
                .jsonPath("$.groups.length()").isEqualTo(2)
                .jsonPath("$.lecturers.length()").isEqualTo(2)
                .jsonPath("$.regularStudentsNum").isEqualTo(2)
                .jsonPath("$.itnStudentsNum").isEqualTo(1)
                .jsonPath("$.slots.length()").isEqualTo(3)
                .jsonPath("$.slots[0].id").isNotEmpty()
                .jsonPath("$.slots[0].date").isEqualTo("2026-12-07")
                .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-1")
                .jsonPath("$.slots[1].date").isEqualTo("2026-12-14")
                .jsonPath("$.slots[1].msTeamsCode").isEqualTo("teams-2")
                .jsonPath("$.slots[2].date").isEqualTo("2026-12-21")
                .jsonPath("$.slots[2].msTeamsCode").doesNotExist();
    }

    @Test
    @DisplayName("Should not expose a class date or a Teams code on the class level")
    void shouldNotExposeClassDateAndTeamsCodeOnClassLevel() {
        // when and then
        authenticatedClient.get()
                .uri("/api/v1/group-classes/{id}", recurringClassId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.classDate").doesNotExist()
                .jsonPath("$.msTeamsCode").doesNotExist();
    }

    @Test
    @DisplayName("Should return the ids of the stored slots")
    void shouldReturnIdsOfStoredSlots() {
        // given
        UUID firstSlotId = jdbcTemplate.queryForObject(
                "SELECT id FROM class_slots WHERE group_class_id = ? AND class_date = ?",
                UUID.class, recurringClassId, FIRST_DATE);

        // when and then
        authenticatedClient.get()
                .uri("/api/v1/group-classes/{id}", recurringClassId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.slots[0].id").isEqualTo(firstSlotId.toString());
    }

    @Test
    @DisplayName("Should return exactly one slot for a one-time class")
    void shouldReturnOneSlotForOneTimeClass() {
        // when and then
        authenticatedClient.get()
                .uri("/api/v1/group-classes/{id}", oneTimeClassId)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(oneTimeClassId.toString())
                .jsonPath("$.classType").isEqualTo("language course")
                .jsonPath("$.oneTime").isEqualTo(true)
                .jsonPath("$.groups.length()").isEqualTo(1)
                .jsonPath("$.lecturers[0]").isEqualTo("Nowak Anna")
                .jsonPath("$.slots.length()").isEqualTo(1)
                .jsonPath("$.slots[0].date").isEqualTo("2026-12-07")
                .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-once");
    }

    @Test
    @DisplayName("Should return 404 when the class does not exist")
    void shouldReturnNotFound_whenClassDoesNotExist() {
        // given
        UUID unknownId = UUID.randomUUID();

        // when and then
        authenticatedClient.get()
                .uri("/api/v1/group-classes/{id}", unknownId)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(unknownId));
    }

    @Test
    @DisplayName("Should return 400 when the id is not a valid UUID")
    void shouldReturnBadRequest_whenIdIsMalformed() {
        // when and then
        authenticatedClient.get()
                .uri("/api/v1/group-classes/not-a-uuid")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Should reject an unauthenticated request")
    void shouldReturnForbidden_whenUnauthenticated() {
        // when and then
        anonymousClient.get()
                .uri("/api/v1/group-classes/{id}", recurringClassId)
                .exchange()
                .expectStatus().isForbidden();
    }
}
