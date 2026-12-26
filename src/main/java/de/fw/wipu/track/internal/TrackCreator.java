package de.fw.wipu.track.internal;

import de.fw.wipu.BoundingBox;
import de.fw.wipu.Graticule;
import de.fw.wipu.geohash.internal.GeoHashWorker;
import de.fw.wipu.track.Track;
import de.fw.wipu.track.TrackInput;
import io.smallrye.mutiny.Uni;
import io.smallrye.mutiny.infrastructure.Infrastructure;
import io.smallrye.mutiny.unchecked.Unchecked;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.ZoneId;

@ApplicationScoped
public class TrackCreator {

    private static final ZoneId TRACK_ZONE = ZoneId.of("Europe/Berlin");

    @Inject
    TrackWorker trackWorker;

    @Inject
    GeoHashWorker geoHashWorker;

    @Inject
    TrackService trackService;

    public Uni<Track> create(Path gpxFile, TrackInput metadata) {
        if (metadata == null) {
            throw new BadRequestException("Track metadata is required");
        }
        metadata.validate();

        return Uni.createFrom().item(Unchecked.supplier(() -> {
                    try (InputStream input = Files.newInputStream(gpxFile)) {
                        Track track = trackWorker.parseTrack(input);
                        track.setTitle(metadata.getTitle());
                        track.setDescription(metadata.getDescription());
                        if (metadata.isGeohashCampaign()) {
                            LocalDate date = metadata.getGeohashDate();
                            if (date == null) {
                                date = track.getStartTime().atZone(TRACK_ZONE).toLocalDate();
                            }
                            Graticule graticule = graticuleFor(metadata, track);
                            track.setGeoHash(geoHashWorker.hashPointFor(graticule.lat(), graticule.lon(), date));
                        }
                        return track;
                    } catch (IOException e) {
                        throw new WebApplicationException("Unable to parse GPX", e, Response.Status.INTERNAL_SERVER_ERROR);
                    }
                }))
                .runSubscriptionOn(Infrastructure.getDefaultWorkerPool())
                .flatMap(trackService::save);
    }

    private static Graticule graticuleFor(TrackInput metadata, Track track) {
        Graticule graticule = metadata.getGeohashGraticule();
        if (graticule == null) {
            BoundingBox bounds = track.getBoundingBox();
            if (bounds == null) {
                throw new BadRequestException("A bounding box or geohashGraticule is required");
            }
            double lat = (bounds.getSouthWest().getLat() + bounds.getNorthEast().getLat()) / 2;
            double lon = (bounds.getSouthWest().getLon() + bounds.getNorthEast().getLon()) / 2;
            graticule = new Graticule((int) lat, (int) lon);
        }
        return graticule;
    }
}
