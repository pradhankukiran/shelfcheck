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
import java.util.Locale;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

@WebServlet("/search")
public class SearchServlet extends HttpServlet {
    private static final Logger LOGGER = Logger.getLogger(SearchServlet.class.getName());
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, uuuu", Locale.US);
    private static final int MAX_QUERY_LENGTH = 120;

    @EJB
    private RecallStore store;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
        String query = Objects.toString(request.getParameter("q"), "").strip();
        int page = pageNumber(request.getParameter("page"));
        response.setHeader("Cache-Control", "no-cache");
        request.setAttribute("query", query);
        request.setAttribute("resultPage", page);
        request.setAttribute("searchResults", true);

        if (query.length() > MAX_QUERY_LENGTH) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            request.setAttribute("searchError", "Enter a search of 120 characters or fewer.");
        } else {
            try {
                RecallStore.SearchResult results = store.search(query, page);
                request.setAttribute("notices", results.notices());
                request.setAttribute("noticeCount", results.notices().size());
                request.setAttribute("hasNext", results.hasNext());
                if (results.earliest() != null) {
                    request.setAttribute("earliestRecall", DATE.format(results.earliest()));
                }
            } catch (EJBException failure) {
                LOGGER.log(Level.WARNING, "Could not search the recall archive", failure);
                response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                request.setAttribute("searchError", "Search is temporarily unavailable.");
            }
        }

        request.getRequestDispatcher("/WEB-INF/search.jsp").forward(request, response);
    }

    private static int pageNumber(String value) {
        try {
            return Math.max(1, Integer.parseInt(value));
        } catch (NumberFormatException invalidPage) {
            return 1;
        }
    }
}
