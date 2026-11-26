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
import java.sql.Statement;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Stateless
public class RecallStore {
    public record Dashboard(List<RecallNotice> notices, OffsetDateTime lastSuccess) {
    }

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS recall_notice (
                recall_id bigint PRIMARY KEY,
                recall_date date NOT NULL,
                published_date date NOT NULL,
                title text NOT NULL,
                description text NOT NULL,
                products text NOT NULL,
                hazard text NOT NULL,
                remedy text NOT NULL,
                source_url text NOT NULL,
                image_url text NOT NULL
            )
            """;
    private static final String CREATE_IMPORT_TABLE = """
            CREATE TABLE IF NOT EXISTS recall_import (
                source text PRIMARY KEY,
                last_success timestamptz NOT NULL
            )
            """;
    private static final String SAVE_NOTICE = """
            INSERT INTO recall_notice (recall_id, recall_date, published_date, title,
                description, products, hazard, remedy, source_url, image_url)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT (recall_id) DO UPDATE SET
                recall_date = EXCLUDED.recall_date,
                published_date = EXCLUDED.published_date,
                title = EXCLUDED.title,
                description = EXCLUDED.description,
                products = EXCLUDED.products,
                hazard = EXCLUDED.hazard,
                remedy = EXCLUDED.remedy,
                source_url = EXCLUDED.source_url,
                image_url = EXCLUDED.image_url
            WHERE EXCLUDED.published_date >= recall_notice.published_date
            """;
    private static final String SAVE_IMPORT = """
            INSERT INTO recall_import (source, last_success)
            VALUES ('CPSC', clock_timestamp())
            ON CONFLICT (source) DO UPDATE SET
                last_success = GREATEST(recall_import.last_success, EXCLUDED.last_success)
            """;
    private static final String LAST_IMPORT = "SELECT last_success FROM recall_import WHERE source = 'CPSC'";
    private static final String NOTICE_FIELDS = """
            SELECT recall_id, recall_date, published_date, title, description, products,
                hazard, remedy, source_url, image_url
            """;
    private static final String RECENT_NOTICES = NOTICE_FIELDS + """
            FROM recall_notice
            WHERE recall_date >= ?
            ORDER BY recall_date DESC, recall_id DESC
            """;
    @Resource(lookup = "java:/jdbc/Shelfcheck")
    private DataSource dataSource;

    public void initialize() {
        try (Connection connection = dataSource.getConnection(); Statement statement = connection.createStatement()) {
            statement.executeUpdate(CREATE_TABLE);
            statement.executeUpdate(CREATE_IMPORT_TABLE);
        } catch (SQLException failure) {
            throw new EJBException("Could not initialize the recall database", failure);
        }
    }

    public void save(List<RecallNotice> notices) {
        try (Connection connection = dataSource.getConnection();
             PreparedStatement statement = connection.prepareStatement(SAVE_NOTICE);
             Statement importState = connection.createStatement()) {
            for (RecallNotice notice : notices) {
                bindNotice(statement, notice);
                statement.addBatch();
            }
            statement.executeBatch();
            importState.executeUpdate(SAVE_IMPORT);
        } catch (SQLException failure) {
            throw new EJBException("Could not save CPSC recall notices", failure);
        }
    }

    @TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
    public Dashboard recentSince(LocalDate since) {
        try (Connection connection = dataSource.getConnection();
             Statement importState = connection.createStatement();
             PreparedStatement statement = connection.prepareStatement(RECENT_NOTICES)) {
            OffsetDateTime lastSuccess;
            try (ResultSet lastImport = importState.executeQuery(LAST_IMPORT)) {
                lastSuccess = lastImport.next() ? lastImport.getObject(1, OffsetDateTime.class) : null;
            }
            statement.setObject(1, since);
            try (ResultSet rows = statement.executeQuery()) {
                return new Dashboard(readNotices(rows), lastSuccess);
            }
        } catch (SQLException failure) {
            throw new EJBException("Could not read saved recalls", failure);
        }
    }

    private static void bindNotice(PreparedStatement statement, RecallNotice notice) throws SQLException {
        statement.setLong(1, notice.id());
        statement.setObject(2, notice.recallDate());
        statement.setObject(3, notice.publishedDate());
        statement.setString(4, notice.title());
        statement.setString(5, notice.description());
        statement.setString(6, notice.products());
        statement.setString(7, notice.hazard());
        statement.setString(8, notice.remedy());
        statement.setString(9, notice.sourceUrl());
        statement.setString(10, notice.imageUrl());
    }

    private static List<RecallNotice> readNotices(ResultSet rows) throws SQLException {
        List<RecallNotice> notices = new ArrayList<>();
        while (rows.next()) {
            notices.add(new RecallNotice(rows.getLong("recall_id"), rows.getObject("recall_date", LocalDate.class),
                    rows.getObject("published_date", LocalDate.class), rows.getString("title"),
                    rows.getString("description"), rows.getString("products"),
                    rows.getString("hazard"), rows.getString("remedy"),
                    rows.getString("source_url"), rows.getString("image_url")));
        }
        return notices;
    }
}
