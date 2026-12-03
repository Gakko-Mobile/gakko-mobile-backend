package com.gakkomobile.subject;

import com.gakkomobile.ScheduleDataIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class SubjectEntryIntegrationTest extends ScheduleDataIntegrationTest {

    private static final String URI = "/api/v1/subjects";

    private UUID algorithmsId;

    @BeforeEach
    void seedSubjects() {
        insertSubject("MAD", "Mathematical Analysis", "LECTURE");
        algorithmsId = insertSubject("ALG", "Algorithms", "LECTURE");
        insertSubject("ENG", "English B22", "LANGUAGE_COURSE");
        insertSubject("JAV", "Java Programming", "TUTORIAL");
        insertSubject("BAZ", "Database Basics", "LECTURE");
        insertSubject("PRJ", "Diploma Project", "DIPLOMA_PROJECT");
        insertSubject("NET", "Computer Networks", "LECTURE");
    }

    @Test
    @DisplayName("Should return all subjects sorted by name when search is omitted")
    void shouldReturnAllSubjectsSortedByName_whenSearchIsOmitted() {
        // when and then
        authenticatedClient.get()
                .uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(7)
                .jsonPath("$.content.length()").isEqualTo(7)
                .jsonPath("$.content[0].name").isEqualTo("Algorithms")
                .jsonPath("$.content[1].name").isEqualTo("Computer Networks")
                .jsonPath("$.content[2].name").isEqualTo("Database Basics")
                .jsonPath("$.content[3].name").isEqualTo("Diploma Project")
                .jsonPath("$.content[4].name").isEqualTo("English B22");
    }

    @Test
    @DisplayName("Should return id, code, name and type")
    void shouldReturnIdCodeNameAndType() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("name-or-code-search", "algo").build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].id").isEqualTo(algorithmsId.toString())
                .jsonPath("$.content[0].code").isEqualTo("ALG")
                .jsonPath("$.content[0].name").isEqualTo("Algorithms")
                .jsonPath("$.content[0].type").isEqualTo("LECTURE")
                .jsonPath("$.content[0].ectsPoints").doesNotExist();
    }

    @Test
    @DisplayName("Should find subjects by a case-insensitive part of the name")
    void shouldSearchByName() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("name-or-code-search", "JAVA").build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].code").isEqualTo("JAV");
    }

    @Test
    @DisplayName("Should find subjects by a case-insensitive part of the code")
    void shouldSearchByCode() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("name-or-code-search", "baz").build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].code").isEqualTo("BAZ")
                .jsonPath("$.content[0].name").isEqualTo("Database Basics");
    }

    @Test
    @DisplayName("Should return subjects matching either the name or the code, sorted by name")
    void shouldSearchByNameOrCode() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("name-or-code-search", "pr").build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].name").isEqualTo("Diploma Project")
                .jsonPath("$.content[1].name").isEqualTo("Java Programming");
    }

    @Test
    @DisplayName("Should return the requested page")
    void shouldReturnRequestedPage() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI)
                        .queryParam("page", 1)
                        .queryParam("size", 5)
                        .build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(7)
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].name").isEqualTo("Java Programming")
                .jsonPath("$.content[1].name").isEqualTo("Mathematical Analysis");
    }

    @Test
    @DisplayName("Should respect a custom page size")
    void shouldRespectSize() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("size", 2).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(2)
                .jsonPath("$.content[0].name").isEqualTo("Algorithms")
                .jsonPath("$.content[1].name").isEqualTo("Computer Networks");
    }

    @Test
    @DisplayName("Should return an empty page when nothing matches")
    void shouldReturnEmptyPage_whenNothingMatches() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("name-or-code-search", "zzz").build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.totalElements").isEqualTo(0)
                .jsonPath("$.content.length()").isEqualTo(0);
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
