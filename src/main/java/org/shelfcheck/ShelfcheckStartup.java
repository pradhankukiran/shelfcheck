package org.shelfcheck;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;

@Singleton
@Startup
public class ShelfcheckStartup {
    @EJB
    private RecallImporter importer;

    @PostConstruct
    private void startImport() {
        importer.importRecent("startup");
    }

    @Schedule(hour = "6", minute = "45", second = "0", timezone = RecallImporter.CPSC_TIME_ZONE, persistent = true)
    private void scheduledImport() {
        importer.importRecent("scheduled");
    }
}
