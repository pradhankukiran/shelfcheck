package org.shelfcheck;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public record RecallNotice(long id, LocalDate recallDate, LocalDate publishedDate,
                           String title, String description, String products, String companies, String category, String hazard,
                           String remedy, String sourceUrl, String imageUrl) {
    private static final DateTimeFormatter DISPLAY_DATE = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);

    public String displayDate() {
        return recallDate.format(DISPLAY_DATE);
    }
}
