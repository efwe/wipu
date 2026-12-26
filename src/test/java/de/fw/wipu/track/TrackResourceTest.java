package de.fw.wipu.track;

import de.fw.wipu.track.internal.TrackService;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.net.URL;
import java.nio.file.Files;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;
import tools.jackson.databind.node.ObjectNode;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.hamcrest.Matchers.equalTo;

@QuarkusTest
@TestProfile(TrackCampaignTestProfile.class)
class TrackResourceTest {

    @ConfigProperty(name = "wipu.basic-auth.user")
    String testUsername;

    @ConfigProperty(name = "wipu.basic-auth.password")
    String testPassword;

    @Inject
    TrackService trackService;

    @BeforeEach
    public void setup() {
        trackService.deleteAll().await().indefinitely();
    }

    @Test
    void createTrack_shouldParseGpxAndReturnSavedTrack() {
        URL gpxResource = getClass().getClassLoader().getResource("polar_00.gpx");
        Assertions.assertNotNull(gpxResource);
        File gpxFile = new File(gpxResource.getFile());

        String metadata = """
                {"title":"Morning ride","description":"Nice route"}
                """;

        given()
                .auth().basic(testUsername, testPassword)
                .multiPart("metadata", metadata, "application/json")
                .multiPart("gpx", gpxFile, "application/gpx+xml")
                .when()
                .post("/tracks")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("id", notNullValue())
                .body("title", equalTo("Morning ride"))
                .body("description", equalTo("Nice route"))
                .body("trackPoints", not(empty()))
                .body("trackPoints[0].id", nullValue()) // for now we don't need the PK of the point
                .body("trackPoints[0].trackId", nullValue()) // and we rather never need the track-id in the result
                .body("trackPoints[0].location", notNullValue())
                .body("trackPoints[0].time", equalTo("2026-01-16T15:37:23.735Z"))
                .body("trackPoints[0].elevation", notNullValue())
                .body("distance", notNullValue())
                .body("startTime", equalTo("2026-01-16T15:37:23.735Z"))
                .body("endTime", equalTo("2026-01-16T16:34:54.735Z"))
                .body("boundingBox", notNullValue());
    }

    @Test
    void getTracks_shouldReturnAllTracksWithoutPoints() {
        URL gpxResource = getClass().getClassLoader().getResource("polar_00.gpx");
        Assertions.assertNotNull(gpxResource);
        File gpxFile = new File(gpxResource.getFile());

        for (int i = 0; i < 3; i++) {
            String metadata = """
                {"title":"Track %d","description":"Description %d"}
                """.formatted(i, i);

            given()
                    .auth().basic(testUsername, testPassword)
                    .multiPart("metadata", metadata, "application/json")
                    .multiPart("gpx", gpxFile, "application/gpx+xml")
                    .when()
                    .post("/tracks")
                    .then()
                    .statusCode(200);
        }

        given()
                .auth().basic(testUsername, testPassword)
                .when()
                .get("/tracks")
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .body("$", hasSize(3))
                .body("title", containsInAnyOrder("Track 0", "Track 1", "Track 2"))
                .body("trackPoints", everyItem(nullValue()));
    }

    @Test
    void createAndGetATrack() throws java.io.IOException {
        URL gpxResource = getClass().getClassLoader().getResource("polar_00.gpx");
        Assertions.assertNotNull(gpxResource);
        File gpxFile = new File(gpxResource.getFile());

        String metadata = """
                {"title":"Morning ride","description":"Nice route"}
                """;

        Object trackId = given()
                .auth().basic(testUsername, testPassword)
                .multiPart("metadata", metadata, "application/json")
                .multiPart("gpx", gpxFile, "application/gpx+xml")
                .when()
                .post("/tracks")
                .then()
                .statusCode(200).extract().path("id");

        URL expectedJsonResource = getClass().getClassLoader().getResource("get_track_00.json");
        Assertions.assertNotNull(expectedJsonResource);
        File expectedJsonFile = new File(expectedJsonResource.getFile());
        String expectedJson = Files.readString(expectedJsonFile.toPath());

        String actualJson = given()
                .auth().basic(testUsername, testPassword)
                .when()
                .get("/tracks/{id}", trackId)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract().body().asString();

        JsonMapper mapper = JsonMapper.builder().build();
        JsonNode expectedNode = mapper.readTree(expectedJson);
        ((ObjectNode) expectedNode).put("id", trackId.toString());
        ((ObjectNode) expectedNode).putNull("geoHash");

        JsonNode actualNode = mapper.readTree(actualJson);
        Assertions.assertEquals(expectedNode, actualNode);
    }

    @Test
    void deleteTrack_shouldRemoveTrack() {
        URL gpxResource = getClass().getClassLoader().getResource("polar_00.gpx");
        Assertions.assertNotNull(gpxResource);
        File gpxFile = new File(gpxResource.getFile());

        String metadata = """
                {"title":"Track to delete","description":"Delete me"}
                """;

        String trackId = given()
                .auth().basic(testUsername, testPassword)
                .multiPart("metadata", metadata, "application/json")
                .multiPart("gpx", gpxFile, "application/gpx+xml")
                .when()
                .post("/tracks")
                .then()
                .statusCode(200)
                .extract().path("id");

        given()
                .auth().basic(testUsername, testPassword)
                .when()
                .delete("/tracks/{id}", trackId)
                .then()
                .statusCode(204);

        given()
                .auth().basic(testUsername, testPassword)
                .when()
                .get("/tracks/{id}", trackId)
                .then()
                .statusCode(404);
    }

    @Test
    void campaignIsResolvedSavedAndReturnedByDetailAndList() {
        String metadata = """
                {"title":"Campaign","description":"Just for fun","geohashCampaign":true,
                 "geohashGraticule":{"lat":50,"lon":20},"geohashDate":"2025-12-17"}
                """;

        String id = given()
                .auth().basic(testUsername, testPassword)
                .multiPart("metadata", metadata, "application/json")
                .multiPart("gpx", new File(getClass().getResource("/polar_00.gpx").getFile()), "application/gpx+xml")
                .when().post("/tracks")
                .then().statusCode(200)
                .body("geoHash.date", equalTo("2025-12-17"))
                .body("geoHash.location", contains(50.5F, 20.25F))
                .body("geoHash.djia", equalTo("12345.67"))
                .extract().path("id");

        given().when().get("/tracks/{id}", id)
                .then().statusCode(200)
                .body("geoHash.date", equalTo("2025-12-17"))
                .body("geoHash.location", contains(50.5F, 20.25F))
                .body("geoHash.djia", equalTo("12345.67"));

        given().when().get("/tracks")
                .then().statusCode(200)
                .body("[0].geoHash.date", equalTo("2025-12-17"))
                .body("[0].geoHash.location", contains(50.5F, 20.25F))
                .body("[0].trackPoints", nullValue());
    }

    @Test
    void campaignWithoutOverridesUsesDefaults() {
        given()
                .auth().basic(testUsername, testPassword)
                .multiPart("metadata", """
                        {"title":"Campaign","description":"Defaults","geohashCampaign":true}
                        """, "application/json")
                .multiPart("gpx", new File(getClass().getResource("/polar_00.gpx").getFile()), "application/gpx+xml")
                .when().post("/tracks")
                .then().statusCode(200)
                .body("geoHash.date", equalTo("2026-01-16"))
                .body("geoHash.location", contains(49.5F, 11.25F));
    }

    @Test
    void failedResolutionDoesNotCreateATrackOrPoints() {
        given()
                .auth().basic(testUsername, testPassword)
                .multiPart("metadata", """
                        {"title":"Campaign","description":"Fails","geohashCampaign":true,
                         "geohashGraticule":{"lat":88,"lon":11}}
                        """, "application/json")
                .multiPart("gpx", new File(getClass().getResource("/polar_00.gpx").getFile()), "application/gpx+xml")
                .when().post("/tracks")
                .then().statusCode(500);

        given().when().get("/tracks")
                .then().statusCode(200).body("$", empty());
    }

    @Test
    void invalidCampaignInputsReturnBadRequest() {
        for (String optionalFields : new String[]{
                "\"geohashDate\":\"2025-12-17\"",
                "\"geohashGraticule\":{\"lat\":49,\"lon\":11}",
                "\"geohashCampaign\":true,\"geohashGraticule\":{\"lat\":90,\"lon\":11}",
                "\"geohashCampaign\":true,\"geohashGraticule\":{\"lat\":-90,\"lon\":11}",
                "\"geohashCampaign\":true,\"geohashGraticule\":{\"lat\":49,\"lon\":180}",
                "\"geohashCampaign\":true,\"geohashGraticule\":{\"lat\":49,\"lon\":-180}",
                "\"geohashCampaign\":true,\"geohashGraticule\":{\"lat\":null,\"lon\":11}",
                "\"geohashCampaign\":true,\"geohashGraticule\":{\"lat\":49}",
                "\"geohashCampaign\":true,\"geohashDate\":\"not-a-date\""
        }) {
            given()
                    .auth().basic(testUsername, testPassword)
                    .multiPart("metadata", "{\"title\":\"Invalid\",\"description\":\"Invalid\"," + optionalFields + "}", "application/json")
                    .multiPart("gpx", new File(getClass().getResource("/polar_00.gpx").getFile()), "application/gpx+xml")
                    .when().post("/tracks")
                    .then().statusCode(400);
        }
        given().when().get("/tracks")
                .then().statusCode(200).body("$", empty());
    }

}
