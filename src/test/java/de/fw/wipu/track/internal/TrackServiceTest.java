package de.fw.wipu.track.internal;

import de.fw.wipu.BoundingBox;
import de.fw.wipu.Location;
import de.fw.wipu.geohash.GeoHash;
import de.fw.wipu.track.Track;
import de.fw.wipu.track.TrackPoint;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.mongodb.reactive.ReactiveMongoClient;
import jakarta.inject.Inject;
import org.bson.Document;
import org.bson.types.ObjectId;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.*;
import static org.hamcrest.Matchers.is;

@QuarkusTest
public class TrackServiceTest {

    @Inject
    TrackService trackService;

    @Inject
    ReactiveMongoClient mongoClient;

    @ConfigProperty(name = "quarkus.mongodb.database")
    String databaseName;

    @BeforeEach
    public void setup() {
        trackService.deleteAll().await().indefinitely();
    }

    @Test
    public void testSaveAndFindTrack() {
        Track track = new Track();
        track.setStartTime(Instant.parse("2026-01-21T10:00:00.735Z"));
        track.setEndTime(Instant.parse("2026-01-21T11:00:00.735Z"));
        track.setGeoHash(new GeoHash(new Location(11.25, 49.5), LocalDate.of(2026, 1, 21), "12345.67"));

        Location sw = new Location(10.0, 48.0);
        Location ne = new Location(11.0, 49.0);
        track.setBoundingBox(new BoundingBox(sw, ne));

        List<TrackPoint> points = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            points.add(new TrackPoint(new Location(10.0 + i * 0.1, 48.0 + i * 0.1),
                    track.getStartTime().plusSeconds(i * 600L), 100.0 + i));
        }
        track.setTrackPoints(points);

        // Save
        Track savedTrack = trackService.save(track).await().indefinitely();
        assertThat(savedTrack.getId(), is(notNullValue()));
        assertThat(savedTrack.getTrackPoints().getFirst().getTrackId(), is(new ObjectId(savedTrack.getId())));
        assertThat(savedTrack.getTrackPoints().getFirst().getId(), is(notNullValue()));

        // Retrieve
        Track retrievedTrack = trackService.findTrack(savedTrack.getId()).await().indefinitely();
        assertThat(retrievedTrack, is(notNullValue()));
        assertThat(retrievedTrack.getId(), is(savedTrack.getId()));
        assertThat(retrievedTrack.getStartTime(), is(track.getStartTime()));
        assertThat(retrievedTrack.getEndTime(), is(track.getEndTime()));
        assertThat(retrievedTrack.getGeoHash().getLocation(), is(track.getGeoHash().getLocation()));
        assertThat(retrievedTrack.getGeoHash().getDate(), is(track.getGeoHash().getDate()));
        assertThat(retrievedTrack.getGeoHash().getDjia(), is(track.getGeoHash().getDjia()));
        assertThat(retrievedTrack.getBoundingBox().getSouthWest(), is(sw));
        assertThat(retrievedTrack.getBoundingBox().getNorthEast(), is(ne));

        assertThat(retrievedTrack.getTrackPoints(), hasSize(5));
        assertThat(retrievedTrack.getTrackPoints().get(0).getLocation().getLon(), is(10.0));
        assertThat(retrievedTrack.getTrackPoints().get(0).getTime(), is(track.getStartTime()));
        assertThat(retrievedTrack.getTrackPoints().get(4).getTime(), is(track.getStartTime().plusSeconds(2400)));
        assertThat(retrievedTrack.getTrackPoints().get(4).getElevation(), is(104.0));
    }

    @Test
    void legacyTrackWithoutGeohashStillLoads() {
        ObjectId id = new ObjectId();
        mongoClient.getDatabase(databaseName).getCollection("track")
                .insertOne(new Document("_id", id).append("title", "Before campaigns"))
                .await().indefinitely();

        Track track = trackService.findTrack(id.toHexString()).await().indefinitely();

        assertThat(track.getTitle(), is("Before campaigns"));
        assertThat(track.getGeoHash(), nullValue());
        assertThat(track.getTrackPoints(), empty());
        assertThat(trackService.findAllTracks().await().indefinitely().getFirst().getGeoHash(), nullValue());
    }

}
