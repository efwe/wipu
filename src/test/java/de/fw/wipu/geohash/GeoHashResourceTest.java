package de.fw.wipu.geohash;

import de.fw.wipu.Location;
import de.fw.wipu.geohash.internal.GeoHashWorker;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class GeoHashResourceTest {

    @Test
    void rejectsInvalidGraticulesBeforeResolving() {
        GeoHashResource resource = new GeoHashResource();
        // No worker: invalid input must be rejected before attempting resolution.
        for (int[] coordinates : new int[][]{
                {-90, 11}, {90, 11}, {49, -180}, {49, 180},
                {Integer.MIN_VALUE, 11}, {49, Integer.MAX_VALUE}
        }) {
            try (Response response = resource.geoHash(coordinates[0], coordinates[1], LocalDate.now().toString())) {
                assertEquals(400, response.getStatus());
                assertEquals("Graticule requires integer lat (-89..89) and lon (-179..179)", response.getEntity());
            }
        }
    }

    @Test
    void acceptsBoundaryGraticules() {
        GeoHashResource resource = new GeoHashResource();
        LocalDate date = LocalDate.now();
        resource.geoHashWorker = new GeoHashWorker() {
            @Override
            public GeoHash hashPointFor(int lat, int lon, LocalDate requestedDate) {
                assertEquals(date, requestedDate);
                return new GeoHash(new Location((double) lon, (double) lat), requestedDate, "12345.67");
            }
        };

        for (int lat : new int[]{-89, 89}) {
            for (int lon : new int[]{-179, 179}) {
                try (Response response = resource.geoHash(lat, lon, date.toString())) {
                    assertEquals(200, response.getStatus());
                    GeoHash result = (GeoHash) response.getEntity();
                    assertEquals((double) lat, result.getLocation().getLat());
                    assertEquals((double) lon, result.getLocation().getLon());
                }
            }
        }
    }
}
