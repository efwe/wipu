package de.fw.wipu;

import de.fw.wipu.track.TrackInput;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.exc.ValueInstantiationException;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

class GraticuleTest {

    @Test
    void acceptsInteriorAndBoundaryIndices() {
        for (int lat : new int[]{-89, 0, 89}) {
            for (int lon : new int[]{-179, 0, 179}) {
                Graticule graticule = new Graticule(lat, lon);
                assertEquals(lat, graticule.lat());
                assertEquals(lon, graticule.lon());
            }
        }
    }

    @Test
    void rejectsMissingCoordinatesAndPointEndpoints() {
        for (Integer lat : new Integer[]{null, -91, -90, 90, 91}) {
            assertThrows(IllegalArgumentException.class, () -> new Graticule(lat, 11));
        }
        for (Integer lon : new Integer[]{null, -181, -180, 180, 181}) {
            assertThrows(IllegalArgumentException.class, () -> new Graticule(49, lon));
        }
    }

    @Test
    void trackMetadataRetainsItsJsonShape() {
        JsonMapper mapper = JsonMapper.builder().build();
        String json = """
                {"geohashCampaign":true,"geohashGraticule":{"lat":-89,"lon":179}}
                """;
        TrackInput input = mapper.readValue(json, TrackInput.class);

        input.validate();
        assertEquals(new Graticule(-89, 179), input.getGeohashGraticule());
        assertEquals(mapper.readTree(json).get("geohashGraticule"),
                mapper.readTree(mapper.writeValueAsString(input)).get("geohashGraticule"));
    }

    @Test
    void invalidJsonCannotCreateAGraticule() {
        JsonMapper mapper = JsonMapper.builder().build();
        for (String coordinates : new String[]{
                "{}", "{\"lat\":49}", "{\"lon\":11}", "{\"lat\":null,\"lon\":11}",
                "{\"lat\":90,\"lon\":11}", "{\"lat\":49,\"lon\":-180}"
        }) {
            String json = "{\"geohashCampaign\":true,\"geohashGraticule\":" + coordinates + "}";
            assertThrows(ValueInstantiationException.class, () -> mapper.readValue(json, TrackInput.class));
        }
    }
}
