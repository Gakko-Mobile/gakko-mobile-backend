package com.gakkomobile.academicgroup;

import com.gakkomobile.ScheduleDataIntegrationTest;
import com.gakkomobile.user.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class AcademicGroupEntryIntegrationTest extends ScheduleDataIntegrationTest {

    private static final String URI = "/api/v1/academic-groups";

    private UUID computerScienceId;
    private UUID graphicsId;
    private UUID semesterOneId;
    private UUID semesterTwoId;
    private UUID wisFirstGroupId;

    /*
     * WIs I.1  Computer Science  2026/2027  Semester 1
     * WIs II.1 Computer Science  2026/2027  Semester 2
     * WIs I.2  Computer Science  2025/2026  Semester 1
     * SNM I.1  Graphics          2026/2027  Semester 1
     */
    @BeforeEach
    void seedGroups() {
        computerScienceId = insertStudies("Computer Science");
        graphicsId = insertStudies("Graphics");
        semesterOneId = insertSemester("Semester 1");
        semesterTwoId = insertSemester("Semester 2");

        wisFirstGroupId = insertGroup("WIs I.1", computerScienceId, semesterOneId, "2026/2027");
        insertGroup("WIs II.1", computerScienceId, semesterTwoId, "2026/2027");
        insertGroup("WIs I.2", computerScienceId, semesterOneId, "2025/2026");
        insertGroup("SNM I.1", graphicsId, semesterOneId, "2026/2027");
    }

    @Test
    @DisplayName("Should return all groups sorted by name when no parameter is provided")
    void shouldReturnAllGroups_whenNoParameterIsProvided() {
        // when and then
        authenticatedClient.get()
                .uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(4)
                .jsonPath("$.content.length()").isEqualTo(4)
                .jsonPath("$.content[0].name").isEqualTo("SNM I.1")
                .jsonPath("$.content[1].name").isEqualTo("WIs I.1")
                .jsonPath("$.content[2].name").isEqualTo("WIs I.2")
                .jsonPath("$.content[3].name").isEqualTo("WIs II.1");
    }

    @Test
    @DisplayName("Should return the identifying data of a group together with its studies, year and semester")
    void shouldReturnGroupDetails() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("studies-id", computerScienceId)
                        .queryParam("academic-year", "2026/2027")
                        .queryParam("semester-id", semesterOneId)
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].id").isEqualTo(wisFirstGroupId.toString())
                .jsonPath("$.content[0].name").isEqualTo("WIs I.1")
                .jsonPath("$.content[0].studiesName").isEqualTo("Computer Science")
                .jsonPath("$.content[0].academicYear").isEqualTo("2026/2027")
                .jsonPath("$.content[0].semesterName").isEqualTo("Semester 1")
                .jsonPath("$.content[0].semesterId").doesNotExist();
    }

    @Test
    @DisplayName("Should filter by studies only")
    void shouldFilterByStudies() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("studies-id", graphicsId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("SNM I.1");

        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("studies-id", computerScienceId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3);
    }

    @Test
    @DisplayName("Should filter by academic year only")
    void shouldFilterByAcademicYear() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("academic-year", "2025/2026").build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("WIs I.2");
    }

    @Test
    @DisplayName("Should filter by semester only")
    void shouldFilterBySemester() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("semester-id", semesterTwoId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("WIs II.1")
                .jsonPath("$.content[0].semesterName").isEqualTo("Semester 2");

        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("semester-id", semesterOneId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3);
    }

    @Test
    @DisplayName("Should combine two filters")
    void shouldCombineFilters() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("studies-id", computerScienceId)
                        .queryParam("semester-id", semesterOneId)
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].name").isEqualTo("WIs I.1")
                .jsonPath("$.content[1].name").isEqualTo("WIs I.2");
    }

    @Test
    @DisplayName("Should count regular and ITN students of a group and ignore other roles")
    void shouldCountRegularAndItnStudents() {
        // given
        addToGroup(insertUser(Role.STUDENT, "regular1@pjatk.edu.pl", "Reg", "One").getId(), wisFirstGroupId, false);
        addToGroup(insertUser(Role.STUDENT, "regular2@pjatk.edu.pl", "Reg", "Two").getId(), wisFirstGroupId, false);
        addToGroup(insertUser(Role.STUDENT, "itn1@pjatk.edu.pl", "Itn", "One").getId(), wisFirstGroupId, true);
        addToGroup(insertUser(Role.LECTURER, "lecturer@pjatk.edu.pl", "Lec", "Turer").getId(), wisFirstGroupId, false);
        addToGroup(insertUser(Role.EMPLOYEE, "employee@pjatk.edu.pl", "Emp", "Loyee").getId(), wisFirstGroupId, true);

        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("studies-id", computerScienceId)
                        .queryParam("academic-year", "2026/2027")
                        .queryParam("semester-id", semesterOneId)
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("WIs I.1")
                .jsonPath("$.content[0].regularStudentsNum").isEqualTo(2)
                .jsonPath("$.content[0].itnStudentsNum").isEqualTo(1);
    }

    @Test
    @DisplayName("Should return zero counts for groups without members")
    void shouldReturnZeroCounts_whenGroupHasNoMembers() {
        // when and then
        authenticatedClient.get()
                .uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(4)
                .jsonPath("$.content.length()").isEqualTo(4)
                .jsonPath("$.content[0].regularStudentsNum").isEqualTo(0)
                .jsonPath("$.content[0].itnStudentsNum").isEqualTo(0)
                .jsonPath("$.content[3].regularStudentsNum").isEqualTo(0)
                .jsonPath("$.content[3].itnStudentsNum").isEqualTo(0);
    }

    @Test
    @DisplayName("Should count a student in every group they belong to and keep each group's own counts")
    void shouldCountStudentInEveryGroup() {
        // given
        UUID wisSecondGroupId = groupIdByName("WIs I.2");
        UUID shared = insertUser(Role.STUDENT, "shared@pjatk.edu.pl", "Shared", "Student").getId();
        addToGroup(shared, wisFirstGroupId, false);
        addToGroup(shared, wisSecondGroupId, true);
        addToGroup(insertUser(Role.STUDENT, "only-first@pjatk.edu.pl", "Only", "First").getId(), wisFirstGroupId, false);

        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("studies-id", computerScienceId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3)
                .jsonPath("$.content[0].name").isEqualTo("WIs I.1")
                .jsonPath("$.content[0].regularStudentsNum").isEqualTo(2)
                .jsonPath("$.content[0].itnStudentsNum").isEqualTo(0)
                .jsonPath("$.content[1].name").isEqualTo("WIs I.2")
                .jsonPath("$.content[1].regularStudentsNum").isEqualTo(0)
                .jsonPath("$.content[1].itnStudentsNum").isEqualTo(1)
                .jsonPath("$.content[2].name").isEqualTo("WIs II.1")
                .jsonPath("$.content[2].regularStudentsNum").isEqualTo(0)
                .jsonPath("$.content[2].itnStudentsNum").isEqualTo(0);
    }

    @Test
    @DisplayName("Should not multiply the counts when a group has many members")
    void shouldNotMultiplyCounts_whenGroupHasManyMembers() {
        // given
        for (int i = 0; i < 12; i++) {
            addToGroup(insertUser(Role.STUDENT, "bulk" + i + "@pjatk.edu.pl", "Bulk", "S" + i).getId(),
                    wisFirstGroupId, i % 4 == 0);
        }

        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("semester-id", semesterOneId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3)
                .jsonPath("$.content[1].name").isEqualTo("WIs I.1")
                .jsonPath("$.content[1].regularStudentsNum").isEqualTo(9)
                .jsonPath("$.content[1].itnStudentsNum").isEqualTo(3);
    }

    @Test
    @DisplayName("Should return an empty list when no group matches")
    void shouldReturnEmptyList_whenNoGroupMatches() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("studies-id", graphicsId)
                        .queryParam("semester-id", semesterTwoId)
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(0);

        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("studies-id", UUID.randomUUID()).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(0);
    }

    @Test
    @DisplayName("Should return 400 when an id is not a valid UUID")
    void shouldReturnBadRequest_whenIdIsMalformed() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("semester-id", "not-a-uuid").build())
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Should reject an unauthenticated request")
    void shouldReturnForbidden_whenUnauthenticated() {
        // when and then
        anonymousClient.get()
                .uri(URI)
                .exchange()
                .expectStatus().isForbidden();
    }

    private UUID groupIdByName(String name) {
        return jdbcTemplate.queryForObject("SELECT id FROM academic_groups WHERE name = ?", UUID.class, name);
    }
}
