package com.gakkomobile.schedule.room;

import com.gakkomobile.ScheduleDataIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.UUID;

class RoomEntryIntegrationTest extends ScheduleDataIntegrationTest {

    private static final String URI = "/api/v1/rooms";

    private UUID mainBuildingId;
    private UUID annexBuildingId;
    private UUID roomA2Id;

    @BeforeEach
    void seedRooms() {
        mainBuildingId = insertBuilding("Main Campus");
        annexBuildingId = insertBuilding("Annex");

        insertRoom(mainBuildingId, "Lab 12");
        roomA2Id = insertRoom(mainBuildingId, "Aula A");
        insertRoom(mainBuildingId, "Room 7");
        insertRoom(annexBuildingId, "Annex 1");
    }

    @Test
    @DisplayName("Should return only rooms of the given building sorted by name")
    void shouldReturnRoomsOfTheBuildingSortedByName() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("buildingId", mainBuildingId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(3)
                .jsonPath("$.content[0].id").isEqualTo(roomA2Id.toString())
                .jsonPath("$.content[0].name").isEqualTo("Aula A")
                .jsonPath("$.content[0].buildingName").isEqualTo("Main Campus")
                .jsonPath("$.content[1].name").isEqualTo("Lab 12")
                .jsonPath("$.content[2].name").isEqualTo("Room 7");
    }

    @Test
    @DisplayName("Should not mix rooms of different buildings")
    void shouldNotReturnRoomsOfOtherBuildings() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("buildingId", annexBuildingId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(1)
                .jsonPath("$.content[0].name").isEqualTo("Annex 1")
                .jsonPath("$.content[0].buildingName").isEqualTo("Annex");
    }

    @Test
    @DisplayName("Should return an empty list for a building without rooms")
    void shouldReturnEmptyList_whenBuildingHasNoRooms() {
        // given
        UUID emptyBuildingId = insertBuilding("Empty Building");

        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("buildingId", emptyBuildingId).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(0);
    }

    @Test
    @DisplayName("Should return an empty list for an unknown building")
    void shouldReturnEmptyList_whenBuildingDoesNotExist() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("buildingId", UUID.randomUUID()).build())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(0);
    }

    @Test
    @DisplayName("Should return rooms of all buildings sorted by building name and room name when the building id is missing")
    void shouldReturnRoomsOfAllBuildings_whenBuildingIdIsMissing() {
        // when and then
        authenticatedClient.get()
                .uri(URI)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content.length()").isEqualTo(4)
                .jsonPath("$.content[0].buildingName").isEqualTo("Annex")
                .jsonPath("$.content[0].name").isEqualTo("Annex 1")
                .jsonPath("$.content[1].buildingName").isEqualTo("Main Campus")
                .jsonPath("$.content[1].name").isEqualTo("Aula A")
                .jsonPath("$.content[2].name").isEqualTo("Lab 12")
                .jsonPath("$.content[3].name").isEqualTo("Room 7");
    }

    @Test
    @DisplayName("Should return 400 when the building id is not a valid UUID")
    void shouldReturnBadRequest_whenBuildingIdIsMalformed() {
        // when and then
        authenticatedClient.get()
                .uri(uri -> uri.path(URI).queryParam("buildingId", "not-a-uuid").build())
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    @DisplayName("Should reject an unauthenticated request")
    void shouldReturnForbidden_whenUnauthenticated() {
        // when and then
        anonymousClient.get()
                .uri(uri -> uri.path(URI).queryParam("buildingId", mainBuildingId).build())
                .exchange()
                .expectStatus().isForbidden();
    }
}
