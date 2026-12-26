package de.fw.wipu.track;

import de.fw.wipu.track.internal.TrackService;
import de.fw.wipu.track.internal.TrackCreator;
import io.smallrye.mutiny.Uni;
import jakarta.annotation.security.RolesAllowed;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.bson.types.ObjectId;

import java.util.Objects;

/**
 * Placeholder for the TrackResource.
 */
@Path("/tracks")
@Produces(MediaType.APPLICATION_JSON)
public class TrackResource {

    @Inject
    TrackCreator trackCreator;

    @Inject
    TrackService trackService;

    @GET
    @Path("/")
    public Uni<java.util.List<Track>> getTracks() {
        return trackService.findAllTracks();
    }

    @GET
    @Path("/{objectId}")
    public Uni<Track> getTrack(@PathParam("objectId") String objectId) {

        if (!ObjectId.isValid(objectId)) {
            throw new BadRequestException("Invalid ObjectId format");
        }

        return trackService.findTrack(objectId)
                .onItem().ifNull().failWith(() -> new NotFoundException("Track not found"));
    }

    @POST
    @Path("/")
    @Consumes(MediaType.MULTIPART_FORM_DATA)
    @Produces(MediaType.APPLICATION_JSON)
    @RolesAllowed("infra")
    public Uni<Track> createTrack(@BeanParam TrackUploadForm form) {
        Objects.requireNonNull(form.gpxFile);
        Objects.requireNonNull(form.gpxFile.uploadedFile());

        return trackCreator.create(form.gpxFile.uploadedFile(), form.metadata);
    }
    @DELETE
    @Path("/{objectId}")
    @RolesAllowed("infra")
    public Uni<Response> deleteTrack(@PathParam("objectId") String objectId) {
        if (!ObjectId.isValid(objectId)) {
            throw new BadRequestException("Invalid ObjectId format");
        }

        return trackService.deleteTrack(objectId)
                .map(v -> Response.noContent().build());
    }
}
