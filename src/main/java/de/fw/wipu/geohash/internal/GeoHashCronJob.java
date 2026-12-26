package de.fw.wipu.geohash.internal;

import de.fw.wipu.Location;
import de.fw.wipu.geohash.GeoHash;
import io.quarkus.mailer.Mail;
import io.quarkus.mailer.Mailer;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

@ApplicationScoped
public class GeoHashCronJob {

    private static final String TIME_ZONE = "Europe/Warsaw";
    private static final int RADIUS_KM = 25;
    private record AlertLocation(String name, Location location) {}
    private static final List<AlertLocation> LOCATIONS = List.of(
            new AlertLocation("SCHWABACH", new Location(11.020650, 49.329109)),
            new AlertLocation("CHECINY", new Location(20.465209, 50.799461)),
            new AlertLocation("KRAKOW", new Location(19.90590703597749, 50.01508184349393)));
    private static final Logger LOG = Logger.getLogger(GeoHashCronJob.class);

    @Inject
    Mailer mailer;

    @Inject
    GeoHashWorker geoHashWorker;

    @Scheduled(cron = "0 15 9 * * ?", timeZone = TIME_ZONE)
    public void runJob() {
        LOG.info("Running GeoHashCronJob");
        try {
            LocalDate today = LocalDate.now(ZoneId.of(TIME_ZONE));
            StringBuilder body = new StringBuilder("GeoHashes within " + RADIUS_KM + " km for " + today + ":\n");
            boolean hasMatches = false;
            for (AlertLocation alert : LOCATIONS) {
                Location center = alert.location();
                GeoHash geoHash = geoHashWorker.hashPointFor(center.getLat().intValue(), center.getLon().intValue(), today);
                Set<Location> locations = geoHashWorker.hashPointsWithinReach(center, geoHash.getLocation(), RADIUS_KM);
                body.append("\n").append(alert.name()).append(":\n");
                if (locations.isEmpty()) {
                    body.append("No GeoHashes within reach.\n");
                } else {
                    hasMatches = true;
                    locations.stream()
                            .sorted(Comparator.comparing(Location::getLat).thenComparing(Location::getLon))
                            .forEach(hashPoint -> body.append("https://123k.org/geohashing/")
                                    .append(hashPoint.getGraticule().getLat().intValue()).append("/")
                                    .append(hashPoint.getGraticule().getLon().intValue()).append("/\n"));
                }
            }
            if (hasMatches) {
                body.append("\nSincerely yours, WIPU");
                mailer.send(Mail.withText("fw@123k.org",
                                String.format("GeoHash for %s is near!", today), body.toString())
                        .addTo("frank.waldheim@empic.aero"));
            }

        } catch (Exception e) {
            LOG.error("Failed to run GeoHashCronJob", e);
        }
    }

}
