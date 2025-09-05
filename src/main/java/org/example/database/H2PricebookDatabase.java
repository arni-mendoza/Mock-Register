package org.example.database;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;

/**
 * Initializes an H2 in-memory database and loads a PRICEBOOK table
 * from the classpath resource: /data/pricebook.tsv
 *
 * Usage:
 *   H2PricebookDatabase.initialize();
 *   // Optionally retrieve connections later using the same URL.
 */
public final class H2PricebookDatabase {

    private static final String JDBC_URL = "jdbc:h2:mem:registerdb;DB_CLOSE_DELAY=-1";
    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS PRICEBOOK (" +
            "  BARCODE VARCHAR(64) PRIMARY KEY," +
            "  DESCRIPTION VARCHAR(255) NOT NULL," +
            "  PRICE DECIMAL(10,2) NOT NULL" +
            ")";
    private static final String MERGE_SQL =
            "MERGE INTO PRICEBOOK (BARCODE, DESCRIPTION, PRICE) KEY(BARCODE) VALUES (?, ?, ?)";

    private H2PricebookDatabase() {
    }

    /**
     * Initializes the in-memory DB and loads PRICEBOOK from TSV.
     * Safe to call multiple times; rows are upserted by BARCODE.
     */
    public static void initialize() {
        try (Connection conn = DriverManager.getConnection(JDBC_URL)) {
            conn.setAutoCommit(false);
            try (Statement st = conn.createStatement()) {
                st.execute(CREATE_TABLE_SQL);
            }

            // Load TSV from classpath
            try (InputStream in = H2PricebookDatabase.class.getResourceAsStream("/data/pricebook.tsv")) {
                if (in == null) {
                    // Nothing to load; commit the table creation and return
                    conn.commit();
                    return;
                }
                try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                     PreparedStatement ps = conn.prepareStatement(MERGE_SQL)) {

                    String line;
                    int batch = 0;
                    final int BATCH_SIZE = 1000;

                    while ((line = br.readLine()) != null) {
                        line = line.trim();
                        if (line.isEmpty() || line.startsWith("#")) {
                            continue;
                        }
                        String[] parts = line.split("\\t", 3);
                        if (parts.length < 3) {
                            continue; // malformed line
                        }
                        String barcode = parts[0].trim();
                        String description = parts[1].trim();
                        String priceStr = parts[2].trim();

                        if (barcode.isEmpty() || description.isEmpty() || priceStr.isEmpty()) {
                            continue;
                        }

                        BigDecimal price;
                        try {
                            price = new BigDecimal(priceStr);
                        } catch (NumberFormatException ex) {
                            // Skip non-numeric price lines
                            continue;
                        }

                        ps.setString(1, barcode);
                        ps.setString(2, description);
                        ps.setBigDecimal(3, price);
                        ps.addBatch();
                        batch++;

                        if (batch % BATCH_SIZE == 0) {
                            ps.executeBatch();
                        }
                    }

                    if (batch % BATCH_SIZE != 0) {
                        ps.executeBatch();
                    }
                }
            }

            conn.commit();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize H2 PRICEBOOK from TSV", e);
        }
    }

    /**
     * Returns a new connection to the same in-memory DB.
     * Data persists for the life of the JVM because DB_CLOSE_DELAY=-1 is set.
     */
    public static Connection getConnection() {
        try {
            return DriverManager.getConnection(JDBC_URL);
        } catch (Exception e) {
            throw new RuntimeException("Failed to obtain H2 connection", e);
        }
    }
}
