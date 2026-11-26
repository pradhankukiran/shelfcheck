package org.shelfcheck;

import jakarta.ejb.Asynchronous;
import jakarta.ejb.EJB;
import jakarta.ejb.Lock;
import jakarta.ejb.LockType;
import jakarta.ejb.Singleton;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

@Singleton
@Lock(LockType.READ)
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class RecallImporter {
    public enum Status { PREPARING, IMPORTING, COMPLETE, FEED_FAILED, DATABASE_FAILED }

    static final String CPSC_TIME_ZONE = "America/New_York";
    static final ZoneId CPSC_ZONE = ZoneId.of(CPSC_TIME_ZONE);
    private static final int FIRST_ARCHIVE_YEAR = 2016;
    private static final Logger LOGGER = Logger.getLogger(RecallImporter.class.getName());

    @EJB
    private RecallStore store;

    private final CpscClient client = new CpscClient();
    private final AtomicBoolean importing = new AtomicBoolean();
    private volatile Status status = Status.PREPARING;

    public LocalDate windowStart() {
        return LocalDate.now(CPSC_ZONE).minusDays(29);
    }

    public Status status() {
        return status;
    }

    @Asynchronous
    public void importRecent(String trigger) {
        if (!importing.compareAndSet(false, true)) {
            LOGGER.info(() -> "Skipped " + trigger + " CPSC import because one is already running");
            return;
        }

        try {
            runImport(trigger);
            if (status == Status.COMPLETE) {
                importArchive(windowStart());
            }
        } finally {
            importing.set(false);
        }
    }

    private void runImport(String trigger) {
        try {
            if (status == Status.PREPARING || status == Status.DATABASE_FAILED) {
                store.initialize();
            }
            status = Status.IMPORTING;
        } catch (RuntimeException failure) {
            status = Status.DATABASE_FAILED;
            LOGGER.log(Level.SEVERE, "Shelfcheck could not prepare the recall database", failure);
            return;
        }

        LocalDate from = windowStart();
        List<RecallNotice> notices;
        try {
            notices = client.fetchSince(from);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            status = Status.FEED_FAILED;
            LOGGER.log(Level.WARNING, "CPSC import was interrupted", interrupted);
            return;
        } catch (IOException | RuntimeException failure) {
            status = Status.FEED_FAILED;
            LOGGER.log(Level.WARNING, "Could not fetch recent CPSC recalls", failure);
            return;
        }

        try {
            int queued = store.save(notices, from);
            status = Status.COMPLETE;
            LOGGER.info(() -> "CPSC " + trigger + " import checked " + notices.size()
                    + " notices from " + from + " and queued " + queued + " checklist updates");
        } catch (RuntimeException failure) {
            status = Status.DATABASE_FAILED;
            LOGGER.log(Level.SEVERE, "Could not save the CPSC import", failure);
        }
    }

    private void importArchive(LocalDate until) {
        try {
            Map<Integer, LocalDate> checkpoints = store.archiveCheckpoints();
            int imported = 0;
            int ranges = 0;
            for (int year = until.minusDays(1).getYear(); year >= FIRST_ARCHIVE_YEAR; year--) {
                LocalDate start = LocalDate.of(year, 1, 1);
                LocalDate nextYear = start.plusYears(1);
                LocalDate end = nextYear.isBefore(until) ? nextYear : until;
                LocalDate from = checkpoints.getOrDefault(year, start);
                if (!from.isBefore(end)) {
                    continue;
                }

                List<RecallNotice> notices = client.fetchArchive(from, end);
                store.saveArchive(year, end, notices);
                imported += notices.size();
                ranges++;
                LOGGER.info("CPSC archive stored " + notices.size() + " notices from " + from + " through " + end.minusDays(1));
            }
            if (ranges > 0) {
                LOGGER.info("CPSC archive completed " + ranges + " ranges and checked " + imported + " notices");
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            LOGGER.log(Level.WARNING, "CPSC archive import was interrupted", interrupted);
        } catch (IOException | RuntimeException failure) {
            LOGGER.log(Level.WARNING, "CPSC archive import stopped. The next import will resume from the saved ranges", failure);
        }
    }
}
