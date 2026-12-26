package de.fw.wipu.geohash.internal;

import de.fw.wipu.Location;
import de.fw.wipu.geohash.GeoHash;
import io.quarkus.mailer.Mail;
import io.quarkus.scheduler.Scheduled;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GeoHashCronJobTest {

    private final GeoHashCronJob job = new GeoHashCronJob();
    private final List<Mail> sent = new ArrayList<>();
    private final RecordingWorker worker = new RecordingWorker();

    @BeforeEach
    void init() {
        job.mailer = mails -> sent.addAll(Arrays.asList(mails));
        job.geoHashWorker = worker;
    }

    @Test
    void sendsOneEmailToBothRecipientsForAllThreeLocations() {
        worker.results = List.of(
                Set.of(new Location(11.02, 49.33)),
                Set.of(new Location(20.46, 50.80)),
                Set.of(new Location(19.95, 49.95), new Location(20.05, 49.95)));

        job.runJob();

        assertEquals(1, sent.size());
        Mail mail = sent.getFirst();
        assertEquals(List.of("fw@123k.org", "frank.waldheim@empic.aero"), mail.getTo());
        assertTrue(mail.getSubject().contains(worker.dates.getFirst().toString()));
        assertTrue(mail.getText().contains("SCHWABACH:\nhttps://123k.org/geohashing/49/11/"));
        assertTrue(mail.getText().contains("CHECINY:\nhttps://123k.org/geohashing/50/20/"));
        assertTrue(mail.getText().contains("KRAKOW:\nhttps://123k.org/geohashing/49/19/\nhttps://123k.org/geohashing/49/20/"));
        assertEquals(List.of(new Location(11.0, 49.0), new Location(20.0, 50.0), new Location(19.0, 50.0)), worker.graticules);
        assertEquals(new Location(19.90590703597749, 50.01508184349393), worker.centers.getLast());
        assertEquals(1, worker.dates.stream().distinct().count());
    }

    @Test
    void sendsKrakowOnlyMatchAndIncludesEmptyLocations() {
        worker.results = List.of(Set.of(), Set.of(), Set.of(new Location(19.95, 49.95)));

        job.runJob();

        assertEquals(1, sent.size());
        assertTrue(sent.getFirst().getText().contains("SCHWABACH:\nNo GeoHashes within reach."));
        assertTrue(sent.getFirst().getText().contains("CHECINY:\nNo GeoHashes within reach."));
        assertTrue(sent.getFirst().getText().contains("KRAKOW:\nhttps://123k.org/geohashing/49/19/"));
    }

    @Test
    void sendsNoEmailWhenNothingIsWithinReach() {
        job.runJob();

        assertEquals(3, worker.centers.size());
        assertTrue(sent.isEmpty());
    }

    @Test
    void runsAt0915InCentralEuropeanTime() throws NoSuchMethodException {
        Scheduled schedule = GeoHashCronJob.class.getMethod("runJob").getAnnotation(Scheduled.class);
        assertEquals("0 15 9 * * ?", schedule.cron());
        assertEquals("Europe/Warsaw", schedule.timeZone());
    }

    private static class RecordingWorker extends GeoHashWorker {
        List<Set<Location>> results = List.of(Set.of(), Set.of(), Set.of());
        final List<Location> graticules = new ArrayList<>();
        final List<Location> centers = new ArrayList<>();
        final List<LocalDate> dates = new ArrayList<>();

        @Override
        public GeoHash hashPointFor(int lat, int lon, LocalDate date) {
            graticules.add(new Location((double) lon, (double) lat));
            dates.add(date);
            return new GeoHash(new Location(lon + 0.5, lat + 0.5), date, "unused");
        }

        @Override
        public Set<Location> hashPointsWithinReach(Location center, Location geoHash, int radiusKm) {
            assertEquals(25, radiusKm);
            centers.add(center);
            return results.get(centers.size() - 1);
        }
    }
}
