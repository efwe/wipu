package de.fw.wipu.geohash.internal;

import de.fw.wipu.Location;
import de.fw.wipu.geohash.Forecast;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Set;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.closeTo;
import static org.hamcrest.Matchers.is;


public class GeoHashWorkerTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
    private static final Location SCHWABACH = new Location(11.020650, 49.329109);
    private static final Location PAPPENHEIM = new Location(10.97461, 48.93548);
    private static final Location KRAKOW = new Location(19.90590703597749, 50.01508184349393);

    // As soon as our worker gets more dependencies we will switch to @QuarkusTest
    GeoHashWorker geoHashWorker = new GeoHashWorker();

    @Test
    public void testForecast20260114At1430NoResult() {
        ZonedDateTime dateTime = LocalDateTime.of(2026, 1, 14, 12, 30)
                .atZone(BERLIN);

        List<Forecast> result = geoHashWorker.forecast(dateTime);
        assertThat(result.size(), is(0));
    }

    @Test
    public void testForecast20260114At1600OneResult() {
        ZonedDateTime dateTime = LocalDateTime.of(2026, 1, 14, 16, 0).atZone(BERLIN);
        List<Forecast> result = geoHashWorker.forecast(dateTime);
        assertThat(result.size(), is(1));
        assertThat(result.getFirst().latFraction(), is(closeTo(0.89864, 0.0001)));
        assertThat(result.getFirst().lonFraction(), is(closeTo(0.96908, 0.0001)));
    }

    @Test
    public void testForecast20260116At1730ThreeResults() {
        ZonedDateTime dateTime = LocalDateTime.of(2026, 1, 16, 17, 30).atZone(BERLIN);
        List<Forecast> result = geoHashWorker.forecast(dateTime);
        assertThat(result.size(), is(3));
    }


    @Test
    public void testDjiaFor20251217() {
        String djia = geoHashWorker.djiaFor(LocalDate.of(2025, 12, 17));
        assertThat(djia, is("48128.05"));
    }

    @Test
    public void Checiny20251217() {
        Location location = geoHashWorker.locationFor(50, 20, "2025-12-17-48380.17");
        assertThat(location.getLon(), is(closeTo(20.40782, 0.0001)));
        assertThat(location.getLat(), is(closeTo(50.81788, 0.0001)));

    }

    @Test
    public void Schwabach20260111() {
        Location location = geoHashWorker.locationFor(49, 11, "2026-01-11-49234.81");
        assertThat(location.getLon(), is(closeTo(11.016798, 0.0001)));
        assertThat(location.getLat(), is(closeTo(49.396008, 0.0001)));
    }

    @Test
    public void afftectedGraticulesForSchwabachSameGraticule() {
        Set<Location> result = geoHashWorker.hashPointsWithinReach(SCHWABACH, new Location(11.0674, 49.4561), 25);
        assertThat(result.size(), is(1));
        Location hashPoint = result.iterator().next();
        assertThat(hashPoint.getGraticule().getLat(), is(49.0));
        assertThat(hashPoint.getGraticule().getLon(), is(11.0));
    }

    @Test
    public void afftectedGraticulesForSchwabachWestGraticule() {
        Set<Location> result = geoHashWorker.hashPointsWithinReach(SCHWABACH, new Location(10.88642, 49.34131), 25);
        assertThat(result.size(), is(1));
        Location hashPoint = result.iterator().next();
        assertThat(hashPoint.getGraticule().getLat(), is(49.0));
        assertThat(hashPoint.getGraticule().getLon(), is(10.0));
    }

    @Test
    public void affectedGraticulesForConfluenceMultiple() {
        // Center exactly at the confluence: corner of the 49/11 graticule
        Location center = new Location(11.0, 49.0);

        // Hashpoint roughly in the center of the same graticule
        Location geoHash = new Location(11.5, 49.5);

        // Large enough radius to catch all 3x3 neighboring graticules
        Set<Location> result = geoHashWorker.hashPointsWithinReach(center, geoHash, 200);

        // We expect all 9 hashpoints from the 3x3 neighborhood
        assertThat(result.size(), is(9));

        // Sanity-check that a corner graticule like (50, 12) is included
        boolean hasNorthEast =
                result.stream().anyMatch(l -> l.getGraticule().getLat() == 50.0
                        && l.getGraticule().getLon() == 12.0);
        assertThat(hasNorthEast, is(true));
    }

    @Test
    public void krakowFindsHashInHomeGraticule() {
        assertThat(geoHashWorker.hashPointsWithinReach(KRAKOW, new Location(19.95, 50.05), 25),
                is(Set.of(new Location(19.95, 50.05))));
    }

    @Test
    public void krakowFindsHashAcrossSouthernBoundary() {
        assertThat(geoHashWorker.hashPointsWithinReach(KRAKOW, new Location(19.95, 50.95), 25),
                is(Set.of(new Location(19.95, 49.95))));
    }

    @Test
    public void krakowFindsHashAcrossEasternBoundary() {
        assertThat(geoHashWorker.hashPointsWithinReach(KRAKOW, new Location(19.05, 50.05), 25),
                is(Set.of(new Location(20.05, 50.05))));
    }

    @Test
    public void krakowFindsHashAcrossSouthEasternCorner() {
        assertThat(geoHashWorker.hashPointsWithinReach(KRAKOW, new Location(19.05, 50.95), 25),
                is(Set.of(new Location(20.05, 49.95))));
    }

    @Test
    public void krakowHasNoReachableHashWhenFractionsAreFarFromBoundary() {
        assertThat(geoHashWorker.hashPointsWithinReach(KRAKOW, new Location(19.5, 50.5), 25),
                is(Set.of()));
    }

    @Test
    public void krakowExcludesHashJustOutside25Km() {
        Location hash = new Location(KRAKOW.getLon(), 49.7867);
        assertThat(Location.distance(KRAKOW, hash) > 25000, is(true));
        assertThat(Location.distance(KRAKOW, hash) < 26000, is(true));
        assertThat(geoHashWorker.hashPointsWithinReach(KRAKOW, hash, 25), is(Set.of()));
    }

    @Test
    public void neighboringSeedGraticuleDoesNotShiftSearchArea() {
        Location center = new Location(11.0, 49.0);
        Set<Location> homeSeed = geoHashWorker.hashPointsWithinReach(center, new Location(11.5, 49.5), 200);
        Set<Location> neighborSeed = geoHashWorker.hashPointsWithinReach(center, new Location(10.5, 48.5), 200);
        assertThat(neighborSeed, is(homeSeed));
    }

    @Test
    public void testGlobalHash() {
        // 49.69500, 11.57306
        Location location = geoHashWorker.globalHash(0.69500, 0.57306);
        assertThat(location.getLat(), is(closeTo(35.100019764173, 0.001)));
        assertThat(location.getLon(), is(closeTo(26.302346388900, 0.001)));
    }

}
