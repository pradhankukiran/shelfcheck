package org.shelfcheck;

import jakarta.annotation.Resource;
import jakarta.ejb.EJBException;
import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Stateless
public class ChecklistStore {
    public record Item(long id, String category, String title, String products, String sourceUrl) {
    }

    private static final String UPDATE_ITEM = """
            INSERT INTO weekly_recall (recall_id, recall_date, category, title, products, source_url)
            SELECT recall_id, recall_date, category, title, products, source_url
            FROM recall_notice
            WHERE recall_id = ?
            FOR SHARE
            ON CONFLICT (recall_id) DO UPDATE SET
                recall_date = EXCLUDED.recall_date,
                category = EXCLUDED.category,
                title = EXCLUDED.title,
                products = EXCLUDED.products,
                source_url = EXCLUDED.source_url
            WHERE (weekly_recall.recall_date, weekly_recall.category, weekly_recall.title,
                   weekly_recall.products, weekly_recall.source_url) IS DISTINCT FROM
                  (EXCLUDED.recall_date, EXCLUDED.category, EXCLUDED.title, EXCLUDED.products, EXCLUDED.source_url)
            """;
    private static final String WEEKLY_ITEMS = """
            SELECT recall_id, category, title, products, source_url
            FROM weekly_recall
            WHERE recall_date BETWEEN ? AND ?
            ORDER BY lower(category), category, recall_date DESC, recall_id DESC
            """;

    @Resource(lookup = "java:/jdbc/ShelfcheckXA")
    private DataSource dataSource;

    @TransactionAttribute(TransactionAttributeType.MANDATORY)
    public boolean update(long id) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(UPDATE_ITEM)) {
            statement.setLong(1, id);
            return statement.executeUpdate() != 0;
        } catch (SQLException failure) {
            throw new EJBException("Could not update checklist for recall " + id, failure);
        }
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public List<Item> itemsBetween(LocalDate start, LocalDate end) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(WEEKLY_ITEMS)) {
            statement.setObject(1, start);
            statement.setObject(2, end);
            try (ResultSet rows = statement.executeQuery()) {
                List<Item> items = new ArrayList<>();
                while (rows.next()) {
                    items.add(new Item(rows.getLong("recall_id"), rows.getString("category"),
                            rows.getString("title"), rows.getString("products"), rows.getString("source_url")));
                }
                return items;
            }
        } catch (SQLException failure) {
            throw new EJBException("Could not load the weekly checklist", failure);
        }
    }
}
