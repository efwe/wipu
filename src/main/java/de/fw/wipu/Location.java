package de.fw.wipu;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import io.jenetics.jpx.Length;
import io.jenetics.jpx.WayPoint;
import io.jenetics.jpx.geom.Geoid;
import org.bson.codecs.pojo.annotations.BsonIgnore;
import org.bson.codecs.pojo.annotations.BsonProperty;

import java.util.ArrayList;
import java.util.List;

public class Location {

    @JsonIgnore
    @BsonProperty("coordinates")
    private List<Double> coordinates;

    // No-arg constructor required by MongoDB PojoCodec
    public Location() {
    }

    public Location(Double lon, Double lat) {
        this.coordinates = new ArrayList<>(List.of(lon, lat));
    }

    // Expose as [lat, lon] for JSON while storing as [lon, lat] in MongoDB
    @JsonProperty("location")
    @BsonIgnore
    public Double[] getJsonCoordinates() {
        if (coordinates == null || coordinates.size() < 2) {
            return null;
        }
        return new Double[]{coordinates.getLast(), coordinates.getFirst()};
    }

    @JsonIgnore
    public String getType() {
        return "Point";
    }

    public List<Double> getCoordinates() {
        return coordinates;
    }

    /**
     * used by jackson - do not remove :)
     *
     * @param coordinates the coordinates to set
     */
    public void setCoordinates(List<Double> coordinates) {
        this.coordinates = coordinates;
    }

    @JsonIgnore
    @BsonIgnore
    public Double getLon() {
        return coordinates.getFirst();
    }

    @JsonIgnore
    @BsonIgnore
    public Double getLat() {
        return coordinates.getLast();
    }

    @JsonIgnore
    @BsonIgnore
    public Location getGraticule() {
        if (this.coordinates == null || this.coordinates.size() < 2) {
            return new Location(0.0, 0.0);
        }
        return new Location(Math.floor(this.coordinates.getFirst()), Math.floor(this.coordinates.getLast()));
    }

    @JsonIgnore
    @BsonIgnore
    public Double getLatFraction() {
        if (this.coordinates == null || this.coordinates.size() < 2) {
            return 0.0;
        }
        return this.coordinates.getLast() - Math.floor(this.coordinates.getLast());
    }

    @JsonIgnore
    @BsonIgnore
    public Double getLonFraction() {
        if (this.coordinates == null || this.coordinates.size() < 2) {
            return 0.0;
        }
        return this.coordinates.getFirst() - Math.floor(this.coordinates.getFirst());
    }

    /**
     * Calculates the distance between two locations on the WGS84 ellipsoid using JPX.
     *
     * @param a first location
     * @param b second location
     * @return distance rounded to meters, or -1 if either location or its coordinates is null
     * @throws IllegalArgumentException if a coordinate is outside its geographic range
     * @throws ArithmeticException if JPX's calculation does not converge for nearly antipodal points
     */
    public static long distance(Location a, Location b) {
        if (a == null || b == null || a.getCoordinates() == null || b.getCoordinates() == null) {
            return -1;
        }
        return Math.round(Geoid.WGS84.distance(
                WayPoint.of(a.getLat(), a.getLon()),
                WayPoint.of(b.getLat(), b.getLon())
        ).to(Length.Unit.METER));
    }
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Location location = (Location) o;
        return java.util.Objects.equals(coordinates, location.coordinates);
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(coordinates);
    }
}
