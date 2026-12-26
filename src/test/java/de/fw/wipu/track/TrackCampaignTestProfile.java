package de.fw.wipu.track;

import de.fw.wipu.Location;
import de.fw.wipu.geohash.GeoHash;
import de.fw.wipu.geohash.internal.GeoHashWorker;
import io.quarkus.test.junit.QuarkusTestProfile;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;

import java.time.LocalDate;
import java.util.Set;

/** Keep track API tests independent of the external DJIA service. */
public class TrackCampaignTestProfile implements QuarkusTestProfile {
    @Override
    public Set<Class<?>> getEnabledAlternatives() {
        return Set.of(TestGeoHashWorker.class);
    }

    @Alternative
    @ApplicationScoped
    public static class TestGeoHashWorker extends GeoHashWorker {
        @Override
        public GeoHash hashPointFor(int lat, int lon, LocalDate date) {
            if (lat == 88) {
                throw new IllegalStateException("DJIA unavailable");
            }
            return new GeoHash(new Location(lon + 0.25, lat + 0.5), date, "12345.67");
        }
    }
}
