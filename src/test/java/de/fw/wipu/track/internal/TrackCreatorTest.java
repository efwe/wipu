package de.fw.wipu.track.internal;

import de.fw.wipu.BoundingBox;
import de.fw.wipu.Graticule;
import de.fw.wipu.Location;
import de.fw.wipu.geohash.GeoHash;
import de.fw.wipu.geohash.internal.GeoHashWorker;
import de.fw.wipu.track.Track;
import de.fw.wipu.track.TrackInput;
import io.smallrye.mutiny.Uni;
import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.InputStream;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class TrackCreatorTest {

    TrackCreator creator;
    RecordingResolver resolver;
    RecordingService service;
    Path gpx;
    TrackInput metadata;

    @BeforeEach
    void setup() throws Exception {
        gpx = Path.of(getClass().getResource("/polar_00.gpx").toURI());
        resolver = new RecordingResolver();
        service = new RecordingService();
        creator = new TrackCreator();
        creator.trackWorker = new TrackWorker();
        creator.geoHashWorker = resolver;
        creator.trackService = service;
        metadata = new TrackInput();
        metadata.setTitle("Campaign ride");
        metadata.setDescription("Just for fun");
    }

    @Test
    void ordinaryTrackDoesNotResolveGeohash() {
        Track track = creator.create(gpx, metadata).await().indefinitely();

        assertNull(track.getGeoHash());
        assertEquals(0, resolver.calls);
        assertEquals(1, service.saves);
        assertEquals("Campaign ride", track.getTitle());
        assertEquals("Just for fun", track.getDescription());
    }

    @Test
    void campaignDefaultsToBoundingBoxCentreAndTrackDate() {
        metadata.setGeohashCampaign(true);

        Track track = creator.create(gpx, metadata).await().indefinitely();

        assertEquals(49, resolver.lat);
        assertEquals(11, resolver.lon);
        assertEquals(LocalDate.of(2026, 1, 16), resolver.date);
        assertEquals(1, resolver.calls);
        assertSame(resolver.result, track.getGeoHash());
        assertSame(track, service.saved);
    }

    @Test
    void explicitDateAndGraticuleOverrideDefaults() {
        metadata.setGeohashCampaign(true);
        metadata.setGeohashGraticule(new Graticule(50, 20));
        metadata.setGeohashDate(LocalDate.of(2025, 12, 17));

        creator.create(gpx, metadata).await().indefinitely();

        assertEquals(50, resolver.lat);
        assertEquals(20, resolver.lon);
        assertEquals(LocalDate.of(2025, 12, 17), resolver.date);
    }

    @Test
    void dateOverrideStillUsesDefaultGraticule() {
        metadata.setGeohashCampaign(true);
        metadata.setGeohashDate(LocalDate.of(2025, 12, 17));

        creator.create(gpx, metadata).await().indefinitely();

        assertEquals(49, resolver.lat);
        assertEquals(11, resolver.lon);
        assertEquals(metadata.getGeohashDate(), resolver.date);
    }

    @Test
    void graticuleOverrideStillUsesDefaultDate() {
        metadata.setGeohashCampaign(true);
        metadata.setGeohashGraticule(new Graticule(50, 20));

        creator.create(gpx, metadata).await().indefinitely();

        assertEquals(50, resolver.lat);
        assertEquals(20, resolver.lon);
        assertEquals(LocalDate.of(2026, 1, 16), resolver.date);
    }

    @Test
    void defaultDateUsesBerlinWinterAndSummerTime() {
        metadata.setGeohashCampaign(true);
        for (String start : new String[]{"2026-01-16T23:30:00Z", "2026-07-16T22:30:00Z"}) {
            Track parsed = new Track();
            parsed.setStartTime(Instant.parse(start));
            // Centre falls in 49/11, while the south-west corner falls in 48/10.
            parsed.setBoundingBox(new BoundingBox(new Location(10.9, 48.9), new Location(11.5, 49.5)));
            creator.trackWorker = new TrackWorker() {
                @Override
                public Track parseTrack(InputStream input) {
                    return parsed;
                }
            };

            creator.create(gpx, metadata).await().indefinitely();

            assertEquals(17, resolver.date.getDayOfMonth());
            assertEquals(49, resolver.lat);
            assertEquals(11, resolver.lon);
        }
    }

    @Test
    void resolutionFailurePreventsSaving() {
        metadata.setGeohashCampaign(true);
        resolver.failure = new IllegalStateException("DJIA unavailable");

        IllegalStateException failure = assertThrows(IllegalStateException.class,
                () -> creator.create(gpx, metadata).await().indefinitely());

        assertSame(resolver.failure, failure);
        assertEquals(0, service.saves);
    }

    @Test
    void invalidOverridesAreRejectedBeforeSavingOrResolving() {
        metadata.setGeohashDate(LocalDate.of(2026, 1, 16));
        assertThrows(BadRequestException.class, () -> creator.create(gpx, metadata));

        metadata.setGeohashDate(null);
        metadata.setGeohashGraticule(new Graticule(49, 11));
        assertThrows(BadRequestException.class, () -> creator.create(gpx, metadata));

        assertEquals(0, resolver.calls);
        assertEquals(0, service.saves);
    }

    static class RecordingResolver extends GeoHashWorker {
        int calls;
        int lat;
        int lon;
        LocalDate date;
        GeoHash result;
        IllegalStateException failure;

        @Override
        public GeoHash hashPointFor(int lat, int lon, LocalDate date) {
            calls++;
            if (failure != null) {
                throw failure;
            }
            this.lat = lat;
            this.lon = lon;
            this.date = date;
            result = new GeoHash(new Location(lon + 0.25, lat + 0.5), date, "12345.67");
            return result;
        }
    }

    static class RecordingService extends TrackService {
        int saves;
        Track saved;

        @Override
        public Uni<Track> save(Track track) {
            saves++;
            saved = track;
            return Uni.createFrom().item(track);
        }
    }
}
