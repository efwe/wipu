package de.fw.wipu;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class LocationTest {

    private static final Location SCHWABACH = new Location(11.020650, 49.329109);

    @Test
    public void testDistance() {
        // Berlin: 52.5200, 13.4050
        Location berlin = new Location(13.4050, 52.5200);
        // Munich: 48.1351, 11.5820
        Location munich = new Location(11.5820, 48.1351);

        long dist = Location.distance(berlin, munich);

        // Distance between Berlin and Munich is roughly 504 km
        assertEquals(504117, dist, 1000); // Allow 1km deviation
    }

    @Test
    public void testDistanceSamePoint() {
        Location a = new Location(13.4050, 52.5200);
        assertEquals(0, Location.distance(a, a));
    }

    @Test
    void distanceUsesWgs84AndRoundsToMeters() {
        Location origin = new Location(0.0, 0.0);
        Location east = new Location(1.0, 0.0);

        // One degree on the WGS84 equator is 111319.490793 meters.
        assertEquals(111319, Location.distance(origin, east));
        assertEquals(111319, Location.distance(east, origin));
    }

    @Test
    void distanceCrossesTheAntimeridian() {
        Location west = new Location(179.5, 0.0);
        Location east = new Location(-179.5, 0.0);

        assertEquals(111319, Location.distance(west, east));
    }

    @Test
    void distanceReturnsMinusOneForMissingLocationsOrCoordinates() {
        Location point = new Location(11.0, 49.0);

        assertEquals(-1, Location.distance(null, point));
        assertEquals(-1, Location.distance(point, null));
        assertEquals(-1, Location.distance(new Location(), point));
        assertEquals(-1, Location.distance(point, new Location()));
    }

    @Test
    public void testGraticuleEvaluation() {
        assertEquals(11, SCHWABACH.getGraticule().getLon());
        assertEquals(49, SCHWABACH.getGraticule().getLat());

    }

    @Test
    public void westOfSchwabach() {
        Location westOfSchwabach = SCHWABACH.west(25);
        System.out.println("[DEBUG_LOG] Schwabach: " + SCHWABACH.getLon() + ", " + SCHWABACH.getLat());
        System.out.println("[DEBUG_LOG] West: " + westOfSchwabach.getLon() + ", " + westOfSchwabach.getLat());
        assertEquals(10, westOfSchwabach.getGraticule().getLon());
    }


}
