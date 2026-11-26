package org.shelfcheck;

import jakarta.annotation.PostConstruct;
import jakarta.ejb.EJB;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;

@Singleton
@Startup
public class ShelfcheckStartup {
    @EJB
    private RecallImporter importer;

    @PostConstruct
    private void startImport() {
        importer.importRecent();
    }
}
