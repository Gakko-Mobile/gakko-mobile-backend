package com.gakkomobile.schedule.semester;

import com.gakkomobile.ScheduleDataIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class SemesterIntegrationTest extends ScheduleDataIntegrationTest {

    private static final String URI = "/api/v1/semesters";

    private UUID firstSemesterId;

    @BeforeEach
    void seedSemesters() {
        // the base class truncates every table, so the semesters are inserted here, deliberately not in name order
        insertSemester("Semester 3");
        firstSemesterId = insertSemester("Semester 1");
        insertSemester("Semester 2");
    }

    @Test
    @DisplayName("Should return a page of semesters sorted by name")
    void shouldReturnSemestersSortedByName() {
        // when and then
        authenticatedClient.get()
                .uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3)
                .jsonPath("$.totalElements").isEqualTo(3)
                .jsonPath("$.content[0].id").isEqualTo(firstSemesterId.toString())
                .jsonPath("$.content[0].name").isEqualTo("Semester 1")
                .jsonPath("$.content[1].name").isEqualTo("Semester 2")
                .jsonPath("$.content[2].name").isEqualTo("Semester 3");
    }

    @Test
    @DisplayName("Should paginate the semesters")
    void shouldPaginateSemesters() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("page", 1).queryParam("size", 2).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("Semester 3")
                .jsonPath("$.totalElements").isEqualTo(3)
                .jsonPath("$.totalPages").isEqualTo(2);

        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("page", 0).queryParam("size", 2).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].name").isEqualTo("Semester 1");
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
}
