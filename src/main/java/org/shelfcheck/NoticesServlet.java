package org.shelfcheck;

import jakarta.ejb.EJB;
import jakarta.ejb.EJBException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("")
public class NoticesServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(NoticesServlet.class.getName());
    private static final DateTimeFormatter IMPORT_DATE = DateTimeFormatter
            .ofPattern("MMM d, uuuu 'at' h:mm a z", Locale.US).withZone(RecallImporter.CPSC_ZONE);

    @EJB
    private RecallImporter importer;

    @EJB
    private RecallStore store;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        RecallImporter.Status status = importer.status();
        RecallStore.Dashboard dashboard = new RecallStore.Dashboard(List.of(), null);
        if (status != RecallImporter.Status.PREPARING) {
            try {
                dashboard = store.recentSince(importer.windowStart());
            } catch (EJBException failure) {
                LOGGER.log(Level.WARNING, "Could not load notices for the dashboard", failure);
                status = RecallImporter.Status.DATABASE_FAILED;
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            }
        }

        response.setHeader("Cache-Control", "no-cache");
        if (status == RecallImporter.Status.PREPARING || status == RecallImporter.Status.IMPORTING) {
            response.setHeader("Refresh", "5");
        }
        request.setAttribute("notices", dashboard.notices());
        request.setAttribute("noticeCount", dashboard.notices().size());
        request.setAttribute("status", status.name());
        if (dashboard.lastSuccess() != null) {
            request.setAttribute("lastImportTime", dashboard.lastSuccess().toInstant().toString());
            request.setAttribute("lastImportLabel", IMPORT_DATE.format(dashboard.lastSuccess()));
        }
        request.getRequestDispatcher("/WEB-INF/notices.jsp").forward(request, response);
    }
}
