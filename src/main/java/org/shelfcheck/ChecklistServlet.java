package org.shelfcheck;

import jakarta.ejb.EJB;
import jakarta.ejb.EJBException;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/checklist")
public class ChecklistServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(ChecklistServlet.class.getName());
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);

    @EJB
    private ChecklistStore checklist;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        LocalDate today = LocalDate.now(RecallImporter.CPSC_ZONE);
        LocalDate from = today.minusDays(6);
        Map<String, List<ChecklistStore.Item>> groups = new LinkedHashMap<>();
        int count = 0;
        try {
            List<ChecklistStore.Item> items = checklist.itemsBetween(from, today);
            for (ChecklistStore.Item item : items) {
                groups.computeIfAbsent(item.category(), category -> new ArrayList<>()).add(item);
            }
            count = items.size();
        } catch (EJBException failure) {
            LOGGER.log(Level.WARNING, "Could not load the weekly checklist", failure);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("unavailable", true);
        }

        response.setHeader("Cache-Control", "no-cache");
        request.setAttribute("groups", groups);
        request.setAttribute("noticeCount", count);
        request.setAttribute("fromDate", DATE.format(from));
        request.setAttribute("throughDate", DATE.format(today));
        request.getRequestDispatcher("/WEB-INF/checklist.jsp").forward(request, response);
    }
}
