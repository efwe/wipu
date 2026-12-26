package de.fw.wipu;

import io.jenetics.jpx.Latitude;
import io.jenetics.jpx.Longitude;

/**
 * Integer latitude/longitude identifying a geohashing graticule.
 * Unlike point coordinates, graticule indices exclude the poles and antimeridian
 * endpoints: latitude is -89..89 and longitude is -179..179.
 */
public record Graticule(Integer lat, Integer lon) {

    public Graticule {
        if (lat == null || lon == null
                || lat <= Latitude.MIN_DEGREES || lat >= Latitude.MAX_DEGREES
                || lon <= Longitude.MIN_DEGREES || lon >= Longitude.MAX_DEGREES) {
            throw new IllegalArgumentException("Graticule requires integer lat (-89..89) and lon (-179..179)");
        }
    }
}
