package com.gakkomobile.groupclass;

import com.gakkomobile.exception.ExceptionErrorConstants;
import com.gakkomobile.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.util.UriBuilder;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

class GroupClassSlotSearchIntegrationTest extends GroupClassIntegrationTest {

    private static final String URI = "/api/v1/group-classes/slots";
    private static final String STUDENT_EMAIL = "student@pjatk.edu.pl";
    private static final LocalDate DAY = LocalDate.of(2026, 12, 7);
    private static final LocalDate NEXT_DAY = DAY.plusDays(1);

    private UUID annexBuildingId;
    private UUID graphicsStudiesId;
    private UUID computerScienceStudiesId;
    private UUID semesterOneId;
    private UUID semesterTwoId;
    private UUID thirdGroupId;
    private UUID recurringClassId;

    /*
     * Seeded schedule (DAY is a Monday):
     *   DAY       08:15 ENG  language course, Main Campus / Lab 12,  group 1,          lecturer Nowak
     *   DAY       10:00 PRG  lecture,         Main Campus / Aula A,  group 1,          lecturer Kowalski (recurring, repeated next week)
     *   DAY       12:00 PRG  lecture,         Annex / Studio 1,      group 3,          lecturer Kowalski
     *   NEXT_DAY  14:00 ALG  tutorial,        Main Campus / Aula A,  groups 1 and 3,   lecturer Nowak
     * Groups 1 and 2 study Computer Science (default semester), group 3 studies Graphics (semester 2).
     * The default student belongs to group 1.
     */
    @BeforeEach
    void seedSchedule() {
        UUID studentId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", UUID.class, STUDENT_EMAIL);
        addToGroup(studentId, groupId, false);

        computerScienceStudiesId = jdbcTemplate.queryForObject(
                "SELECT id FROM studies WHERE name = 'Computer Science'", UUID.class);
        graphicsStudiesId = insertStudies("Graphics");
        semesterOneId = insertSemester("Semester 1");
        semesterTwoId = insertSemester("Semester 2");
        thirdGroupId = insertGroup("SNM I.1", graphicsStudiesId, semesterTwoId, "2026/2027");

        annexBuildingId = insertBuilding("Annex");
        UUID annexRoomId = insertRoom(annexBuildingId, "Studio 1");
        UUID tutorialSubjectId = insertSubject("ALG", "Algorithms", "TUTORIAL");

        UUID englishClass = insertClass(secondSubjectId, secondRoomId, LocalTime.of(8, 15), LocalTime.of(9, 45),
                true, Set.of(groupId), Set.of(secondLecturerId));
        insertSlot(englishClass, DAY, null);

        recurringClassId = insertClass(subjectId, roomId, LocalTime.of(10, 0), LocalTime.of(11, 30),
                false, Set.of(groupId), Set.of(lecturerId));
        insertSlot(recurringClassId, DAY, "teams-recurring-1");
        insertSlot(recurringClassId, DAY.plusWeeks(1), "teams-recurring-2");

        UUID annexClass = insertClass(subjectId, annexRoomId, LocalTime.of(12, 0), LocalTime.of(13, 30),
                true, Set.of(thirdGroupId), Set.of(lecturerId));
        insertSlot(annexClass, DAY, null);

        UUID sharedClass = insertClass(tutorialSubjectId, roomId, LocalTime.of(14, 0), LocalTime.of(15, 30),
                true, Set.of(groupId, thirdGroupId), Set.of(secondLecturerId));
        insertSlot(sharedClass, NEXT_DAY, null);
    }

    // ---------------------------------------------------------------- date range

    @Test
    @DisplayName("Should return the slots of a single day ordered by start time with the entry fields only")
    void shouldReturnSlotsOfSingleDayOrderedByStartTime() {
        // when and then
        search(DAY, DAY, uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3)
                .jsonPath("$.totalElements").isEqualTo(3)
                .jsonPath("$.content[0].id").isNotEmpty()
                .jsonPath("$.content[0].groupClassId").isNotEmpty()
                .jsonPath("$.content[0].startTime").isEqualTo("08:15")
                .jsonPath("$.content[0].endTime").isEqualTo("09:45")
                .jsonPath("$.content[0].subjectName").isEqualTo("English B22")
                .jsonPath("$.content[0].subjectCode").isEqualTo("ENG")
                .jsonPath("$.content[0].classType").isEqualTo("language course")
                .jsonPath("$.content[0].oneTime").isEqualTo(true)
                .jsonPath("$.content[0].room").isEqualTo("Lab 12")
                .jsonPath("$.content[0].building").isEqualTo("Main Campus")
                .jsonPath("$.content[0].lecturers[0]").isEqualTo("Nowak Anna")
                .jsonPath("$.content[0].msTeamsCode").doesNotExist()
                .jsonPath("$.content[0].groups").doesNotExist()
                .jsonPath("$.content[1].startTime").isEqualTo("10:00")
                .jsonPath("$.content[1].subjectCode").isEqualTo("PRG")
                .jsonPath("$.content[1].oneTime").isEqualTo(false)
                .jsonPath("$.content[1].groupClassId").isEqualTo(recurringClassId.toString())
                .jsonPath("$.content[2].startTime").isEqualTo("12:00")
                .jsonPath("$.content[2].building").isEqualTo("Annex");
    }

    @Test
    @DisplayName("Should return the slots of a week ordered by date and then by start time")
    void shouldReturnSlotsOfWeekOrderedByDateThenStartTime() {
        // when and then
        search(DAY, DAY.plusDays(6), uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(4)
                .jsonPath("$.content[0].startTime").isEqualTo("08:15")
                .jsonPath("$.content[1].startTime").isEqualTo("10:00")
                .jsonPath("$.content[2].startTime").isEqualTo("12:00")
                .jsonPath("$.content[3].startTime").isEqualTo("14:00")
                .jsonPath("$.content[3].subjectCode").isEqualTo("ALG")
                .jsonPath("$.content[3].classType").isEqualTo("tutorial");
    }

    @Test
    @DisplayName("Should include both boundary dates and exclude the slots outside the range")
    void shouldIncludeBoundaryDatesOnly() {
        // when and then
        search(DAY.plusWeeks(1), DAY.plusWeeks(1), uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(1)
                .jsonPath("$.content[0].startTime").isEqualTo("10:00");

        search(DAY, DAY.plusWeeks(1), uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(5);
    }

    @Test
    @DisplayName("Should return slots of all dates when neither start nor end date is provided")
    void shouldReturnSlotsOfAllDates_whenNoDateIsProvided() {
        // when and then
        search(null, null, uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(5)
                .jsonPath("$.content[0].startTime").isEqualTo("08:15")
                .jsonPath("$.content[4].startTime").isEqualTo("10:00");
    }

    @Test
    @DisplayName("Should return slots from the start date onwards when only the start date is provided")
    void shouldReturnSlotsFromStartDate_whenOnlyStartDateIsProvided() {
        // when and then
        search(NEXT_DAY, null, uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].startTime").isEqualTo("14:00")
                .jsonPath("$.content[1].startTime").isEqualTo("10:00");
    }

    @Test
    @DisplayName("Should return slots up to the end date when only the end date is provided")
    void shouldReturnSlotsUpToEndDate_whenOnlyEndDateIsProvided() {
        // when and then
        search(null, DAY, uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(3)
                .jsonPath("$.content[2].startTime").isEqualTo("12:00");

        search(null, DAY.minusDays(1), uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(0);
    }

    @Test
    @DisplayName("Should return an empty page when there are no slots in the range")
    void shouldReturnEmptyPage_whenThereAreNoSlotsInTheRange() {
        // when and then
        search(DAY.minusDays(10), DAY.minusDays(5), uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(0)
                .jsonPath("$.totalElements").isEqualTo(0);
    }

    @Test
    @DisplayName("Should not return a deleted slot")
    void shouldNotReturnDeletedSlot() {
        // given
        jdbcTemplate.update("DELETE FROM class_slots WHERE ms_teams_code = 'teams-recurring-1'");

        // when and then
        search(DAY, DAY, uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2);
    }

    // ---------------------------------------------------------------- filters

    @Test
    @DisplayName("Should filter by building")
    void shouldFilterByBuilding() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("building-id", annexBuildingId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(1)
                .jsonPath("$.content[0].building").isEqualTo("Annex")
                .jsonPath("$.content[0].room").isEqualTo("Studio 1");

        search(DAY, NEXT_DAY, uri -> uri.queryParam("building-id", buildingId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(3);
    }

    @Test
    @DisplayName("Should filter by study and list a class shared by groups of two studies for both")
    void shouldFilterByStudy() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("study-id", graphicsStudiesId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].startTime").isEqualTo("12:00")
                .jsonPath("$.content[1].startTime").isEqualTo("14:00");

        search(DAY, NEXT_DAY, uri -> uri.queryParam("study-id", computerScienceStudiesId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(3)
                .jsonPath("$.content[2].startTime").isEqualTo("14:00");
    }

    @Test
    @DisplayName("Should filter by semester")
    void shouldFilterBySemester() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("semester-id", semesterTwoId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].startTime").isEqualTo("12:00")
                .jsonPath("$.content[1].startTime").isEqualTo("14:00");

        search(DAY, NEXT_DAY, uri -> uri.queryParam("semester-id", semesterOneId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(0);
    }

    @Test
    @DisplayName("Should filter by several groups and return a class shared by them only once")
    void shouldFilterBySeveralGroups() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("group-ids", groupId, thirdGroupId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(4)
                .jsonPath("$.content.length()").isEqualTo(4);

        search(DAY, NEXT_DAY, uri -> uri.queryParam("group-ids", thirdGroupId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2);

        search(DAY, NEXT_DAY, uri -> uri.queryParam("group-ids", secondGroupId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(0);
    }

    @Test
    @DisplayName("Should filter by several class types")
    void shouldFilterBySeveralClassTypes() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("class-types", "LECTURE"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].classType").isEqualTo("lecture")
                .jsonPath("$.content[1].classType").isEqualTo("lecture");

        search(DAY, NEXT_DAY, uri -> uri.queryParam("class-types", "LANGUAGE_COURSE", "TUTORIAL"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].classType").isEqualTo("language course")
                .jsonPath("$.content[1].classType").isEqualTo("tutorial");
    }

    @Test
    @DisplayName("Should return the slots of a student through the groups the student belongs to")
    void shouldFilterByStudentEmail() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("user-email", STUDENT_EMAIL))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(3)
                .jsonPath("$.content[0].startTime").isEqualTo("08:15")
                .jsonPath("$.content[1].startTime").isEqualTo("10:00")
                .jsonPath("$.content[2].startTime").isEqualTo("14:00");
    }

    @Test
    @DisplayName("Should return the slots taught by a lecturer, who is not a member of any group")
    void shouldFilterByLecturerEmail() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("user-email", "jan.kowalski@pjatk.edu.pl"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].startTime").isEqualTo("10:00")
                .jsonPath("$.content[1].startTime").isEqualTo("12:00");

        search(DAY, NEXT_DAY, uri -> uri.queryParam("user-email", "anna.nowak@pjatk.edu.pl"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2)
                .jsonPath("$.content[0].subjectCode").isEqualTo("ENG")
                .jsonPath("$.content[1].subjectCode").isEqualTo("ALG");
    }

    @Test
    @DisplayName("Should return nothing for a student without a group")
    void shouldReturnEmptyPage_forStudentWithoutGroup() {
        // given
        insertUser(Role.STUDENT, "loner@pjatk.edu.pl", "Lone", "Student");

        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("user-email", "loner@pjatk.edu.pl"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(0);
    }

    @Test
    @DisplayName("Should combine all filters with AND")
    void shouldCombineFilters() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri
                .queryParam("study-id", computerScienceStudiesId)
                .queryParam("building-id", buildingId)
                .queryParam("class-types", "LECTURE"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(1)
                .jsonPath("$.content[0].startTime").isEqualTo("10:00");

        search(DAY, NEXT_DAY, uri -> uri
                .queryParam("user-email", STUDENT_EMAIL)
                .queryParam("class-types", "TUTORIAL", "LANGUAGE_COURSE")
                .queryParam("group-ids", groupId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(2);
    }

    @Test
    @DisplayName("Should apply the study and the group filter to the same group")
    void shouldApplyStudyAndGroupFiltersToTheSameGroup() {
        // the shared class has a Computer Science group and a Graphics group, but the Graphics group
        // is the only one selected, so a Computer Science study filter must not match it
        // when and then
        search(NEXT_DAY, NEXT_DAY, uri -> uri
                .queryParam("study-id", computerScienceStudiesId)
                .queryParam("group-ids", thirdGroupId))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(0);
    }

    // ---------------------------------------------------------------- pagination

    @Test
    @DisplayName("Should paginate the result")
    void shouldPaginateResult() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("page", 0).queryParam("size", 3))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3)
                .jsonPath("$.totalElements").isEqualTo(4)
                .jsonPath("$.totalPages").isEqualTo(2)
                .jsonPath("$.content[0].startTime").isEqualTo("08:15");

        search(DAY, NEXT_DAY, uri -> uri.queryParam("page", 1).queryParam("size", 3))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.totalElements").isEqualTo(4)
                .jsonPath("$.content[0].startTime").isEqualTo("14:00");
    }

    @Test
    @DisplayName("Should ignore a client supplied sort")
    void shouldIgnoreClientSort() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("sort", "createdAt,desc"))
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content[0].startTime").isEqualTo("08:15")
                .jsonPath("$.content[3].startTime").isEqualTo("14:00");
    }

    @Test
    @DisplayName("Should return 20 slots per page by default")
    void shouldUseDefaultPageSize() {
        // given
        UUID bulkClass = insertClass(subjectId, roomId, LocalTime.of(16, 0), LocalTime.of(17, 30),
                false, Set.of(groupId), Set.of(lecturerId));
        for (int day = 0; day < 25; day++) {
            insertSlot(bulkClass, DAY.plusDays(30 + day), null);
        }

        // when and then
        search(DAY.plusDays(30), DAY.plusDays(60), uri -> { })
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(20)
                .jsonPath("$.totalElements").isEqualTo(25)
                .jsonPath("$.totalPages").isEqualTo(2);
    }

    // ---------------------------------------------------------------- validation

    @Test
    @DisplayName("Should return 404 when the building does not exist")
    void shouldReturnNotFound_whenBuildingDoesNotExist() {
        // given
        UUID unknownId = UUID.randomUUID();

        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("building-id", unknownId))
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.BUILDING_NOT_FOUND.formatted(unknownId));
    }

    @Test
    @DisplayName("Should return 404 when the study does not exist")
    void shouldReturnNotFound_whenStudyDoesNotExist() {
        // given
        UUID unknownId = UUID.randomUUID();

        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("study-id", unknownId))
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.STUDIES_NOT_FOUND.formatted(unknownId));
    }

    @Test
    @DisplayName("Should return 404 when the semester does not exist")
    void shouldReturnNotFound_whenSemesterDoesNotExist() {
        // given
        UUID unknownId = UUID.randomUUID();

        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("semester-id", unknownId))
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.SEMESTER_NOT_FOUND.formatted(unknownId));
    }

    @Test
    @DisplayName("Should return 404 when any of the groups does not exist")
    void shouldReturnNotFound_whenAnyGroupDoesNotExist() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("group-ids", groupId, UUID.randomUUID()))
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo(ExceptionErrorConstants.ACADEMIC_GROUP_NOT_FOUND);
    }

    @Test
    @DisplayName("Should return 404 when the user does not exist")
    void shouldReturnNotFound_whenUserDoesNotExist() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("user-email", "unknown@pjatk.edu.pl"))
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.message").isEqualTo(
                        ExceptionErrorConstants.USER_NOT_FOUND.formatted("unknown@pjatk.edu.pl"));
    }

    @Test
    @DisplayName("Should return 400 when the end date is before the start date")
    void shouldReturnBadRequest_whenEndDateIsBeforeStartDate() {
        // when and then
        search(NEXT_DAY, DAY, uri -> { })
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.message").isEqualTo(
                        ExceptionErrorConstants.SCHEDULE_SEARCH_END_DATE_BEFORE_START_DATE.formatted(DAY, NEXT_DAY));
    }

    @Test
    @DisplayName("Should return 400 when a date is malformed or a class type is unknown")
    void shouldReturnBadRequest_forInvalidParameters() {
        // when and then
        search(DAY, NEXT_DAY, uri -> uri.queryParam("class-types", "SEMINAR"))
                .expectStatus().isBadRequest();

        authenticatedClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("start-date", "07-12-2026")
                        .queryParam("end-date", "08-12-2026")
                        .build())
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Should reject an unauthenticated request")
    void shouldReturnForbidden_whenUnauthenticated() {
        // when and then
        anonymousClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("start-date", DAY)
                        .queryParam("end-date", NEXT_DAY)
                        .build())
                .exchange()
                .expectStatus().isForbidden();
    }

    private WebTestClient.ResponseSpec search(
            LocalDate startDate,
            LocalDate endDate,
            Consumer<UriBuilder> additionalParams
    ) {
        return authenticatedClient.get()
                .uri(uri -> {
                    uri.path(URI);
                    if (startDate != null) {
                        uri.queryParam("start-date", startDate);
                    }
                    if (endDate != null) {
                        uri.queryParam("end-date", endDate);
                    }
                    additionalParams.accept(uri);
                    return uri.build();
                })
                .exchange();
    }
}
