package com.gakkomobile.schedule.groupclass;

import static org.assertj.core.api.Assertions.assertThat;

import com.gakkomobile.common.exception.ExceptionErrorConstants;
import com.gakkomobile.security.user.Role;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

class GroupClassManagementIntegrationTest extends GroupClassIntegrationTest {

    private static final String CLASSES_URI = "/api/v1/group-classes";

    // ---------------------------------------------------------------- POST /

    @Nested
    class CreateGroupClass {

        @Test
        @DisplayName("Should create a one-time class with a single slot")
        void shouldCreateOneTimeClass() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(createRequest(true, List.of(slot("2026-12-14", "teams-abc"))))
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody()
                    .jsonPath("$.id").isNotEmpty()
                    .jsonPath("$.oneTime").isEqualTo(true)
                    .jsonPath("$.classDate").doesNotExist()
                    .jsonPath("$.msTeamsCode").doesNotExist()
                    .jsonPath("$.subjectCode").isEqualTo("PRG")
                    .jsonPath("$.building").isEqualTo("Main Campus")
                    .jsonPath("$.room").isEqualTo("Aula A")
                    .jsonPath("$.startTime").isEqualTo("08:15")
                    .jsonPath("$.endTime").isEqualTo("09:45")
                    .jsonPath("$.durationInMins").isEqualTo(90)
                    .jsonPath("$.groups[0]").isEqualTo("WIs I.1")
                    .jsonPath("$.lecturers[0]").isEqualTo("Kowalski Jan")
                    .jsonPath("$.slots.length()").isEqualTo(1)
                    .jsonPath("$.slots[0].id").isNotEmpty()
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-14")
                    .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-abc");

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(1);
            assertThat(count("academic_groups_group_classes")).isEqualTo(1);
            assertThat(count("group_class_lecturers")).isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT is_one_time FROM group_classes", Boolean.class)).isTrue();
        }

        @Test
        @DisplayName("Should create a recurring class with many slots returned in date order")
        void shouldCreateRecurringClass() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(createRequest(false, List.of(
                            slot("2026-12-21", null),
                            slot("2026-12-07", "teams-1"),
                            slot("2026-12-14", null)
                    )))
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody()
                    .jsonPath("$.id").isNotEmpty()
                    .jsonPath("$.oneTime").isEqualTo(false)
                    .jsonPath("$.classDate").doesNotExist()
                    .jsonPath("$.slots.length()").isEqualTo(3)
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-07")
                    .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-1")
                    .jsonPath("$.slots[1].date").isEqualTo("2026-12-14")
                    .jsonPath("$.slots[2].date").isEqualTo("2026-12-21")
                    .jsonPath("$.slots[0].id").isNotEmpty()
                    .jsonPath("$.slots[1].id").isNotEmpty()
                    .jsonPath("$.slots[2].id").isNotEmpty();

            assertThat(count("class_slots")).isEqualTo(3);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT is_one_time FROM group_classes", Boolean.class)).isFalse();
        }

        @ParameterizedTest
        @EnumSource(value = Role.class, names = {"STUDENT", "LECTURER", "USER"})
        @DisplayName("Should return 403 for roles other than employee and admin")
        void shouldReturnForbidden_forOtherRoles(Role role) {
            // given
            loginAs(role);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(createRequest(true, List.of(slot("2026-12-14", null))))
                    .exchange()
                    .expectStatus().isForbidden();

            assertThat(count("group_classes")).isZero();
        }

        @Test
        @DisplayName("Should return 400 when a one-time class has more than one slot")
        void shouldReturnBadRequest_whenOneTimeClassHasManySlots() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(createRequest(true, List.of(slot("2026-12-14", null), slot("2026-12-21", null))))
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.ONE_TIME_CLASS_MULTIPLE_SLOTS.formatted(2));

            assertThat(count("group_classes")).isZero();
        }

        @Test
        @DisplayName("Should return 400 when slot dates are duplicated")
        void shouldReturnBadRequest_whenSlotDatesAreDuplicated() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(createRequest(false, List.of(slot("2026-12-14", null), slot("2026-12-14", "x"))))
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.DUPLICATE_SLOT_DATES.formatted(List.of("2026-12-14")));

            assertThat(count("group_classes")).isZero();
        }

        @Test
        @DisplayName("Should return 400 when the end time is not after the start time")
        void shouldReturnBadRequest_whenEndTimeIsNotAfterStartTime() {
            // given
            loginAs(Role.EMPLOYEE);

            Map<String, Object> request = createRequest(true, List.of(slot("2026-12-14", null)));
            request.put("startTime", "10:00");
            request.put("endTime", "09:00");

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.SCHEDULE_SLOT_END_TIME_NOT_AFTER_START_TIME
                            .formatted("09:00", "10:00"));
        }

        @Test
        @DisplayName("Should return 400 with validation errors when required fields are missing")
        void shouldReturnBadRequest_whenFieldsAreMissing() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(Map.of())
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.validationErrors.subjectId").exists()
                    .jsonPath("$.validationErrors.roomId").exists()
                    .jsonPath("$.validationErrors.groupIds").exists()
                    .jsonPath("$.validationErrors.lecturerIds").exists()
                    .jsonPath("$.validationErrors.startTime").exists()
                    .jsonPath("$.validationErrors.endTime").exists()
                    .jsonPath("$.validationErrors.oneTime").exists()
                    .jsonPath("$.validationErrors.slots").exists();
        }

        @Test
        @DisplayName("Should return 400 when the teams code is longer than 100 characters")
        void shouldReturnBadRequest_whenTeamsCodeIsTooLong() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(createRequest(true, List.of(slot("2026-12-14", "x".repeat(101)))))
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.validationErrors").exists();
        }

        @Test
        @DisplayName("Should return 400 when a lecturer id belongs to a non-lecturer")
        void shouldReturnBadRequest_whenUserIsNotALecturer() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID employeeId = insertUser(Role.EMPLOYEE, "other.employee@pjatk.edu.pl", "Other", "Employee").getId();

            Map<String, Object> request = createRequest(true, List.of(slot("2026-12-14", null)));
            request.put("lecturerIds", List.of(employeeId.toString()));

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.USER_IS_NOT_A_LECTURER.formatted(employeeId));

            assertThat(count("group_classes")).isZero();
        }

        @Test
        @DisplayName("Should return 404 when the subject, room, group or lecturer does not exist")
        void shouldReturnNotFound_whenReferencedEntityDoesNotExist() {
            // given
            loginAs(Role.EMPLOYEE);
            String unknown = UUID.randomUUID().toString();

            // when and then
            for (Map.Entry<String, Object> replacement : Map.<String, Object>of(
                    "subjectId", unknown,
                    "roomId", unknown,
                    "groupIds", List.of(unknown),
                    "lecturerIds", List.of(unknown)
            ).entrySet()) {
                Map<String, Object> request = createRequest(true, List.of(slot("2026-12-14", null)));
                request.put(replacement.getKey(), replacement.getValue());

                authenticatedClient.post()
                        .uri(CLASSES_URI)
                        .bodyValue(request)
                        .exchange()
                        .expectStatus().isNotFound();
            }

            assertThat(count("group_classes")).isZero();
        }
    }

    // ---------------------------------------------------------------- PUT /{id}

    @Nested
    class UpdateGroupClass {

        @Test
        @DisplayName("Should replace the class details and keep its slots")
        void shouldUpdateDetailsAndKeepSlots() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(updateRequest())
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.oneTime").isEqualTo(false)
                    .jsonPath("$.classDate").doesNotExist()
                    .jsonPath("$.msTeamsCode").doesNotExist()
                    .jsonPath("$.subjectCode").isEqualTo("ENG")
                    .jsonPath("$.classType").isEqualTo("language course")
                    .jsonPath("$.room").isEqualTo("Lab 12")
                    .jsonPath("$.startTime").isEqualTo("10:00")
                    .jsonPath("$.endTime").isEqualTo("11:30")
                    .jsonPath("$.groups.length()").isEqualTo(2)
                    .jsonPath("$.lecturers.length()").isEqualTo(1)
                    .jsonPath("$.lecturers[0]").isEqualTo("Nowak Anna")
                    .jsonPath("$.slots.length()").isEqualTo(2)
                    .jsonPath("$.slots[0].id").isNotEmpty();

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(2);
            assertThat(count("academic_groups_group_classes")).isEqualTo(2);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT lecturer_id FROM group_class_lecturers", UUID.class)).isEqualTo(secondLecturerId);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT start_time FROM group_classes", LocalTime.class)).isEqualTo(LocalTime.of(10, 0));
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT is_one_time FROM group_classes", Boolean.class)).isFalse();
        }

        @Test
        @DisplayName("Should return 404 when the class does not exist")
        void shouldReturnNotFound_whenClassDoesNotExist() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID unknownClassId = UUID.randomUUID();

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + unknownClassId)
                    .bodyValue(updateRequest())
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(unknownClassId));
        }

        @Test
        @DisplayName("Should return 400 and keep the class unchanged when the time range is invalid")
        void shouldReturnBadRequest_whenTimeRangeIsInvalid() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            Map<String, Object> request = updateRequest();
            request.put("startTime", "12:00");
            request.put("endTime", "11:00");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest();

            assertThat(jdbcTemplate.queryForObject(
                    "SELECT start_time FROM group_classes", LocalTime.class)).isEqualTo(LocalTime.of(8, 15));
        }

        @Test
        @DisplayName("Should return 400 when a lecturer id belongs to a non-lecturer")
        void shouldReturnBadRequest_whenUserIsNotALecturer() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            Map<String, Object> request = updateRequest();
            request.put("lecturerIds", List.of(currentUserIdOf("employee@pjatk.edu.pl").toString()));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest();

            assertThat(jdbcTemplate.queryForObject(
                    "SELECT lecturer_id FROM group_class_lecturers", UUID.class)).isEqualTo(lecturerId);
        }

        @Test
        @DisplayName("Should return 400 with validation errors when required fields are missing")
        void shouldReturnBadRequest_whenFieldsAreMissing() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(Map.of())
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.validationErrors.subjectId").exists()
                    .jsonPath("$.validationErrors.lecturerIds").exists();
        }

        @Test
        @DisplayName("Should return 403 for a student")
        void shouldReturnForbidden_forStudent() {
            // given
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(updateRequest())
                    .exchange()
                    .expectStatus().isForbidden();
        }

        // ------------------------------------------------------------ dateFrom and slot

        @Test
        @DisplayName("Should return 400 when dateFrom and slot are provided together")
        void shouldReturnBadRequest_whenDateFromAndSlotAreProvidedTogether() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");

            Map<String, Object> request = updateRequest();
            request.put("dateFrom", "2026-12-14");
            request.put("slot", slotRequest(slotIdOf(classId, "2026-12-07"), "2026-12-09", null));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.UPDATE_DATE_FROM_AND_SLOT_TOGETHER);

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(slotDatesOf(classId)).containsExactly(
                    LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
        }

        @Test
        @DisplayName("Should move the slots from dateFrom to a new recurring class with the new data")
        void shouldSplitClassFromDate() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14", "2026-12-21");
            jdbcTemplate.update("UPDATE class_slots SET ms_teams_code = 'teams-2' WHERE class_date = ?",
                    LocalDate.of(2026, 12, 14));

            Map<String, Object> request = updateRequest();
            request.put("dateFrom", "2026-12-14");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").value(id -> assertThat(id).isNotEqualTo(classId.toString()))
                    .jsonPath("$.oneTime").isEqualTo(false)
                    .jsonPath("$.subjectCode").isEqualTo("ENG")
                    .jsonPath("$.startTime").isEqualTo("10:00")
                    .jsonPath("$.slots.length()").isEqualTo(2)
                    .jsonPath("$.slots[0].id").isNotEmpty()
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-14")
                    .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-2")
                    .jsonPath("$.slots[1].date").isEqualTo("2026-12-21");

            UUID newClassId = otherClassIdThan(classId);
            assertThat(count("group_classes")).isEqualTo(2);
            assertThat(count("class_slots")).isEqualTo(3);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7));
            assertThat(slotDatesOf(newClassId)).containsExactly(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21));
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT subject_id FROM group_classes WHERE id = ?", UUID.class, newClassId))
                    .isEqualTo(secondSubjectId);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT subject_id FROM group_classes WHERE id = ?", UUID.class, classId))
                    .isEqualTo(subjectId);
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT is_one_time FROM group_classes WHERE id = ?", Boolean.class, newClassId)).isFalse();
        }

        @Test
        @DisplayName("Should delete the old class when all of its slots are moved")
        void shouldDeleteOldClass_whenAllSlotsAreMoved() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");

            Map<String, Object> request = updateRequest();
            request.put("dateFrom", "2026-12-07");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.slots.length()").isEqualTo(2);

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(2);
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM group_classes WHERE id = ?",
                    Long.class, classId)).isZero();
        }

        @Test
        @DisplayName("Should return 404 when no slots are on or after dateFrom")
        void shouldReturnNotFound_whenNoSlotsOnOrAfterDateFrom() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            Map<String, Object> request = updateRequest();
            request.put("dateFrom", "2027-01-01");

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(
                            ExceptionErrorConstants.NO_SLOTS_FROM_DATE.formatted(classId, LocalDate.of(2027, 1, 1)));

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7));
        }

        @Test
        @DisplayName("Should update only the slot when the class data is unchanged")
        void shouldUpdateSlotInPlace_whenClassDataIsUnchanged() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            Map<String, Object> request = sameDataRequest();
            request.put("slot", slotRequest(slotId, "2026-12-09", "teams-new"));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.oneTime").isEqualTo(false)
                    .jsonPath("$.slots.length()").isEqualTo(2)
                    .jsonPath("$.slots[0].id").isEqualTo(slotId.toString())
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-09")
                    .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-new")
                    .jsonPath("$.slots[1].date").isEqualTo("2026-12-14");

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 9), LocalDate.of(2026, 12, 14));
        }

        @Test
        @DisplayName("Should create a one-time class with the slot when the class data differs")
        void shouldCreateOneTimeClass_whenClassDataDiffers() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            Map<String, Object> request = updateRequest();
            request.put("slot", slotRequest(slotId, "2026-12-09", "teams-new"));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").value(id -> assertThat(id).isNotEqualTo(classId.toString()))
                    .jsonPath("$.oneTime").isEqualTo(true)
                    .jsonPath("$.subjectCode").isEqualTo("ENG")
                    .jsonPath("$.slots.length()").isEqualTo(1)
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-09")
                    .jsonPath("$.slots[0].msTeamsCode").isEqualTo("teams-new");

            UUID newClassId = otherClassIdThan(classId);
            assertThat(count("group_classes")).isEqualTo(2);
            assertThat(count("class_slots")).isEqualTo(2);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 14));
            assertThat(slotDatesOf(newClassId)).containsExactly(LocalDate.of(2026, 12, 9));
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT is_one_time FROM group_classes WHERE id = ?", Boolean.class, newClassId)).isTrue();
            assertThat(jdbcTemplate.queryForObject(
                    "SELECT subject_id FROM group_classes WHERE id = ?", UUID.class, classId))
                    .isEqualTo(subjectId);
        }

        @Test
        @DisplayName("Should delete the old class when its only slot moves to a new one-time class")
        void shouldDeleteOldClass_whenItsOnlySlotMoves() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            Map<String, Object> request = updateRequest();
            request.put("slot", slotRequest(slotId, "2026-12-07", null));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.oneTime").isEqualTo(true);

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM group_classes WHERE id = ?",
                    Long.class, classId)).isZero();
        }

        @Test
        @DisplayName("Should edit an already one-time class in place when slot and data are provided")
        void shouldEditOneTimeClassInPlace() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = oneTimeClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            Map<String, Object> request = updateRequest();
            request.put("slot", slotRequest(slotId, "2026-12-08", "teams-new"));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.oneTime").isEqualTo(true)
                    .jsonPath("$.subjectCode").isEqualTo("ENG")
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-08");

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(1);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 8));
        }

        @Test
        @DisplayName("Should return 404 when the slot id does not belong to the class")
        void shouldReturnNotFound_whenSlotIdIsUnknown() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");
            UUID unknownSlotId = UUID.randomUUID();

            Map<String, Object> request = sameDataRequest();
            request.put("slot", slotRequest(unknownSlotId, "2026-12-09", null));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(
                            ExceptionErrorConstants.CLASS_SLOT_ID_NOT_FOUND.formatted(classId, unknownSlotId));
        }

        @Test
        @DisplayName("Should return 409 when the slot is moved to a date that is already taken")
        void shouldReturnConflict_whenSlotIsMovedToTakenDate() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            Map<String, Object> request = sameDataRequest();
            request.put("slot", slotRequest(slotId, "2026-12-14", null));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isEqualTo(409)
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.CLASS_SLOT_ALREADY_EXISTS
                            .formatted(classId, LocalDate.of(2026, 12, 14)));

            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 14));
        }

        @ParameterizedTest
        @ValueSource(strings = {"2026-12-9", "09.12.2026", "2026-02-31", ""})
        @DisplayName("Should return 400 when the slot date is not a valid yyyy-MM-dd date")
        void shouldReturnBadRequest_whenSlotDateIsInvalid(String invalidDate) {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            Map<String, Object> request = sameDataRequest();
            request.put("slot", slotRequest(slotId, invalidDate, null));

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest();

            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7));
        }

        @Test
        @DisplayName("Should return 400 when the slot has no id")
        void shouldReturnBadRequest_whenSlotHasNoId() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            Map<String, Object> slot = new HashMap<>();
            slot.put("date", "2026-12-09");
            Map<String, Object> request = sameDataRequest();
            request.put("slot", slot);

            // when and then
            authenticatedClient.put()
                    .uri(CLASSES_URI + "/" + classId)
                    .bodyValue(request)
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.validationErrors['slot.id']").exists();
        }
    }

    // ---------------------------------------------------------------- DELETE /{id}

    @Nested
    class DeleteGroupClass {

        @Test
        @DisplayName("Should delete the class together with its slots and links")
        void shouldDeleteClassWithSlotsAndLinks() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");
            UUID otherClassId = recurringClass("2026-12-08");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId)
                    .exchange()
                    .expectStatus().isNoContent();

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(1);
            assertThat(count("academic_groups_group_classes")).isEqualTo(1);
            assertThat(count("group_class_lecturers")).isEqualTo(1);
            assertThat(jdbcTemplate.queryForObject("SELECT id FROM group_classes", UUID.class))
                    .isEqualTo(otherClassId);
        }

        @Test
        @DisplayName("Should return 404 when the class does not exist")
        void shouldReturnNotFound_whenClassDoesNotExist() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + UUID.randomUUID())
                    .exchange()
                    .expectStatus().isNotFound();
        }

        @Test
        @DisplayName("Should return 403 for a student and keep the class")
        void shouldReturnForbidden_forStudent() {
            // given
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId)
                    .exchange()
                    .expectStatus().isForbidden();

            assertThat(count("group_classes")).isEqualTo(1);
        }
    }

    // ---------------------------------------------------------------- POST /{id}/slots

    @Nested
    class CreateClassSlot {

        @Test
        @DisplayName("Should add a slot to a recurring class and return all slots")
        void shouldAddSlotToRecurringClass() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-21");

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .bodyValue(slot("2026-12-14", "teams-new"))
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.oneTime").isEqualTo(false)
                    .jsonPath("$.classDate").doesNotExist()
                    .jsonPath("$.slots.length()").isEqualTo(3)
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-07")
                    .jsonPath("$.slots[1].date").isEqualTo("2026-12-14")
                    .jsonPath("$.slots[1].id").isNotEmpty()
                    .jsonPath("$.slots[1].msTeamsCode").isEqualTo("teams-new")
                    .jsonPath("$.slots[2].date").isEqualTo("2026-12-21")
                    .jsonPath("$.slots[0].id").isNotEmpty()
                    .jsonPath("$.slots[1].id").isNotEmpty()
                    .jsonPath("$.slots[2].id").isNotEmpty();

            assertThat(count("class_slots")).isEqualTo(3);
        }

        @Test
        @DisplayName("Should add the first slot to a one-time class that has none")
        void shouldAddSlotToEmptyOneTimeClass() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = insertClass(subjectId, roomId, LocalTime.of(8, 15), LocalTime.of(9, 45),
                    true, Set.of(groupId), Set.of(lecturerId));

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .bodyValue(slot("2026-12-14", null))
                    .exchange()
                    .expectStatus().isCreated()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.oneTime").isEqualTo(true)
                    .jsonPath("$.slots.length()").isEqualTo(1)
                    .jsonPath("$.slots[0].id").isNotEmpty();
        }

        @Test
        @DisplayName("Should return 409 when a one-time class already has a slot")
        void shouldReturnConflict_whenOneTimeClassAlreadyHasSlot() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = oneTimeClass("2026-12-07");

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .bodyValue(slot("2026-12-14", null))
                    .exchange()
                    .expectStatus().isEqualTo(409)
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.ONE_TIME_CLASS_ALREADY_HAS_SLOT.formatted(classId));

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return 409 when the class already has a slot on that date")
        void shouldReturnConflict_whenDateIsTaken() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .bodyValue(slot("2026-12-07", null))
                    .exchange()
                    .expectStatus().isEqualTo(409)
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.CLASS_SLOT_ALREADY_EXISTS.formatted(classId, "2026-12-07"));

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return 404 when the class does not exist")
        void shouldReturnNotFound_whenClassDoesNotExist() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + UUID.randomUUID() + "/slots")
                    .bodyValue(slot("2026-12-14", null))
                    .exchange()
                    .expectStatus().isNotFound();
        }

        @Test
        @DisplayName("Should return 400 when the class date is missing")
        void shouldReturnBadRequest_whenDateIsMissing() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .bodyValue(Map.of())
                    .exchange()
                    .expectStatus().isBadRequest()
                    .expectBody()
                    .jsonPath("$.validationErrors.classDate").exists();
        }

        @Test
        @DisplayName("Should return 403 for a student")
        void shouldReturnForbidden_forStudent() {
            // given
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.post()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .bodyValue(slot("2026-12-14", null))
                    .exchange()
                    .expectStatus().isForbidden();
        }
    }

    // ---------------------------------------------------------------- DELETE /slots/{id}

    @Nested
    class DeleteClassSlot {

        @Test
        @DisplayName("Should delete only the slot with the given id and return the class with the remaining ones")
        void shouldDeleteSingleSlot() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14", "2026-12-21");
            UUID slotId = slotIdOf(classId, "2026-12-14");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/slots/" + slotId)
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.classDate").doesNotExist()
                    .jsonPath("$.msTeamsCode").doesNotExist()
                    .jsonPath("$.slots.length()").isEqualTo(2)
                    .jsonPath("$.slots[0].id").isNotEmpty()
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-07")
                    .jsonPath("$.slots[1].date").isEqualTo("2026-12-21");

            assertThat(count("class_slots")).isEqualTo(2);
            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 21));
        }

        @Test
        @DisplayName("Should delete the class and return 204 when its last slot is deleted")
        void shouldDeleteClassWhenLastSlotIsDeleted() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/slots/" + slotId)
                    .exchange()
                    .expectStatus().isNoContent()
                    .expectBody().isEmpty();

            assertThat(count("class_slots")).isZero();
            assertThat(count("group_classes")).isZero();
        }

        @Test
        @DisplayName("Should delete a one-time class together with its only slot")
        void shouldDeleteOneTimeClassWithItsSlot() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = oneTimeClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/slots/" + slotId)
                    .exchange()
                    .expectStatus().isNoContent();

            assertThat(count("class_slots")).isZero();
            assertThat(count("group_classes")).isZero();
        }

        @Test
        @DisplayName("Should return 404 when the slot does not exist")
        void shouldReturnNotFound_whenSlotDoesNotExist() {
            // given
            loginAs(Role.EMPLOYEE);
            recurringClass("2026-12-07");
            UUID unknownSlotId = UUID.randomUUID();

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/slots/" + unknownSlotId)
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.SLOT_NOT_FOUND.formatted(unknownSlotId));

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return 400 when the id is not a valid UUID")
        void shouldReturnBadRequest_whenIdIsMalformed() {
            // given
            loginAs(Role.EMPLOYEE);

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/slots/not-a-uuid")
                    .exchange()
                    .expectStatus().isBadRequest();
        }

        @Test
        @DisplayName("Should return 403 for a student")
        void shouldReturnForbidden_forStudent() {
            // given
            UUID classId = recurringClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/slots/" + slotId)
                    .exchange()
                    .expectStatus().isForbidden();

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should reject an unauthenticated request")
        void shouldReturnForbidden_whenUnauthenticated() {
            // given
            UUID classId = recurringClass("2026-12-07");
            UUID slotId = slotIdOf(classId, "2026-12-07");

            // when and then
            anonymousClient.delete()
                    .uri(CLASSES_URI + "/slots/" + slotId)
                    .exchange()
                    .expectStatus().isForbidden();

            assertThat(count("class_slots")).isEqualTo(1);
        }
    }

    // ---------------------------------------------------------------- DELETE /{id}/slots?from=

    @Nested
    class DeleteClassSlotsFromDate {

        @Test
        @DisplayName("Should delete the slots on or after the date and return the class with the earlier ones")
        void shouldDeleteSlotsFromDate() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14", "2026-12-21");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=2026-12-14")
                    .exchange()
                    .expectStatus().isOk()
                    .expectBody()
                    .jsonPath("$.id").isEqualTo(classId.toString())
                    .jsonPath("$.slots.length()").isEqualTo(1)
                    .jsonPath("$.slots[0].id").isNotEmpty()
                    .jsonPath("$.slots[0].date").isEqualTo("2026-12-07");

            assertThat(count("group_classes")).isEqualTo(1);
            assertThat(count("class_slots")).isEqualTo(1);
            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7));
        }

        @Test
        @DisplayName("Should delete the class and return 204 when all of its slots are on or after the date")
        void shouldDeleteClassWhenAllSlotsAreRemoved() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=2026-12-01")
                    .exchange()
                    .expectStatus().isNoContent()
                    .expectBody().isEmpty();

            assertThat(count("group_classes")).isZero();
            assertThat(count("class_slots")).isZero();
        }

        @Test
        @DisplayName("Should not touch the slots of other classes")
        void shouldNotTouchOtherClasses() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07", "2026-12-14");
            UUID otherClassId = recurringClass("2026-12-14", "2026-12-21");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=2026-12-14")
                    .exchange()
                    .expectStatus().isOk();

            assertThat(slotDatesOf(classId)).containsExactly(LocalDate.of(2026, 12, 7));
            assertThat(slotDatesOf(otherClassId)).containsExactly(LocalDate.of(2026, 12, 14), LocalDate.of(2026, 12, 21));
        }

        @Test
        @DisplayName("Should return 404 when no slot is on or after the date")
        void shouldReturnNotFound_whenNoSlotsOnOrAfterDate() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=2027-01-01")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectBody()
                    .jsonPath("$.message").isEqualTo(
                            ExceptionErrorConstants.NO_SLOTS_FROM_DATE.formatted(classId, LocalDate.of(2027, 1, 1)));

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return 404 when the class does not exist")
        void shouldReturnNotFound_whenClassDoesNotExist() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID unknownClassId = UUID.randomUUID();

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + unknownClassId + "/slots?from=2026-12-07")
                    .exchange()
                    .expectStatus().isNotFound()
                    .expectBody()
                    .jsonPath("$.message")
                    .isEqualTo(ExceptionErrorConstants.GROUP_CLASS_NOT_FOUND.formatted(unknownClassId));
        }

        @Test
        @DisplayName("Should return 400 when the from parameter is missing")
        void shouldReturnBadRequest_whenFromIsMissing() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots")
                    .exchange()
                    .expectStatus().isBadRequest();

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return 400 when the from parameter is not a valid date")
        void shouldReturnBadRequest_whenFromIsMalformed() {
            // given
            loginAs(Role.EMPLOYEE);
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=not-a-date")
                    .exchange()
                    .expectStatus().isBadRequest();

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should return 403 for a student")
        void shouldReturnForbidden_forStudent() {
            // given
            UUID classId = recurringClass("2026-12-07");

            // when and then
            authenticatedClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=2026-12-07")
                    .exchange()
                    .expectStatus().isForbidden();

            assertThat(count("class_slots")).isEqualTo(1);
        }

        @Test
        @DisplayName("Should reject an unauthenticated request")
        void shouldReturnForbidden_whenUnauthenticated() {
            // given
            UUID classId = recurringClass("2026-12-07");

            // when and then
            anonymousClient.delete()
                    .uri(CLASSES_URI + "/" + classId + "/slots?from=2026-12-07")
                    .exchange()
                    .expectStatus().isForbidden();

            assertThat(count("class_slots")).isEqualTo(1);
        }
    }

    // ---------------------------------------------------------------- helpers

    private Map<String, Object> createRequest(boolean oneTime, List<Map<String, Object>> slots) {
        Map<String, Object> request = new HashMap<>();
        request.put("subjectId", subjectId.toString());
        request.put("roomId", roomId.toString());
        request.put("groupIds", List.of(groupId.toString()));
        request.put("lecturerIds", List.of(lecturerId.toString()));
        request.put("startTime", "08:15");
        request.put("endTime", "09:45");
        request.put("oneTime", oneTime);
        request.put("slots", slots);
        return request;
    }

    private Map<String, Object> updateRequest() {
        Map<String, Object> request = new HashMap<>();
        request.put("subjectId", secondSubjectId.toString());
        request.put("roomId", secondRoomId.toString());
        request.put("groupIds", List.of(groupId.toString(), secondGroupId.toString()));
        request.put("lecturerIds", List.of(secondLecturerId.toString()));
        request.put("startTime", "10:00");
        request.put("endTime", "11:30");
        return request;
    }

    private Map<String, Object> slot(String date, String msTeamsCode) {
        Map<String, Object> slot = new HashMap<>();
        slot.put("classDate", date);
        slot.put("msTeamsCode", msTeamsCode);
        return slot;
    }

    private UUID recurringClass(String... dates) {
        return classWithSlots(false, dates);
    }

    private UUID oneTimeClass(String date) {
        return classWithSlots(true, date);
    }

    private UUID classWithSlots(boolean oneTime, String... dates) {
        UUID classId = insertClass(subjectId, roomId, LocalTime.of(8, 15), LocalTime.of(9, 45),
                oneTime, Set.of(groupId), Set.of(lecturerId));
        for (String date : dates) {
            insertSlot(classId, LocalDate.parse(date), null);
        }
        return classId;
    }

    private Map<String, Object> sameDataRequest() {
        Map<String, Object> request = new HashMap<>();
        request.put("subjectId", subjectId.toString());
        request.put("roomId", roomId.toString());
        request.put("groupIds", List.of(groupId.toString()));
        request.put("lecturerIds", List.of(lecturerId.toString()));
        request.put("startTime", "08:15");
        request.put("endTime", "09:45");
        return request;
    }

    private Map<String, Object> slotRequest(UUID id, String date, String msTeamsCode) {
        Map<String, Object> slot = new HashMap<>();
        slot.put("id", id.toString());
        slot.put("date", date);
        slot.put("msTeamsCode", msTeamsCode);
        return slot;
    }

    private UUID slotIdOf(UUID classId, String date) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM class_slots WHERE group_class_id = ? AND class_date = ?",
                UUID.class, classId, LocalDate.parse(date));
    }

    private List<LocalDate> slotDatesOf(UUID classId) {
        return jdbcTemplate.queryForList(
                "SELECT class_date FROM class_slots WHERE group_class_id = ? ORDER BY class_date",
                LocalDate.class, classId);
    }

    private UUID otherClassIdThan(UUID classId) {
        return jdbcTemplate.queryForObject(
                "SELECT id FROM group_classes WHERE id <> ?", UUID.class, classId);
    }

    private UUID currentUserIdOf(String email) {
        return jdbcTemplate.queryForObject("SELECT id FROM users WHERE email = ?", UUID.class, email);
    }
}
