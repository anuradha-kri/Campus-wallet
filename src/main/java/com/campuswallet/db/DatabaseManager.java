package com.campuswallet.db;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages SQLite JDBC connections and initializes the local database schema.
 */
public class DatabaseManager {
    public static final String DEFAULT_DB_FILE = "student_finance.db";

    private final String jdbcUrl;

    public DatabaseManager() {
        this(Path.of(DEFAULT_DB_FILE));
    }

    public DatabaseManager(Path databasePath) {
        this.jdbcUrl = "jdbc:sqlite:" + databasePath.toString();
    }

    public Connection getConnection() throws SQLException {
        return DriverManager.getConnection(jdbcUrl);
    }

    /**
     * Creates required tables and indexes if they do not already exist.
     */
    public void initializeSchema() throws SQLException {
        String createTransactionsTable = """
                CREATE TABLE IF NOT EXISTS transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    date TEXT NOT NULL CHECK (date GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]-[0-9][0-9]'),
                    type TEXT NOT NULL CHECK (type IN ('income', 'expense')),
                    category TEXT NOT NULL CHECK (length(trim(category)) > 0),
                    description TEXT,
                    amount REAL NOT NULL CHECK (amount > 0)
                )
                """;

        String createBudgetsTable = """
                CREATE TABLE IF NOT EXISTS budgets (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    month TEXT NOT NULL CHECK (month GLOB '[0-9][0-9][0-9][0-9]-[0-9][0-9]'),
                    category TEXT NOT NULL COLLATE NOCASE CHECK (length(trim(category)) > 0),
                    limit_amount REAL NOT NULL CHECK (limit_amount > 0),
                    UNIQUE (month, category)
                )
                """;

        String createDateIndex = """
                CREATE INDEX IF NOT EXISTS idx_transactions_date
                ON transactions (date)
                """;

        String createTypeIndex = """
                CREATE INDEX IF NOT EXISTS idx_transactions_type
                ON transactions (type)
                """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute(createTransactionsTable);
            stmt.execute(createBudgetsTable);
            stmt.execute(createDateIndex);
            stmt.execute(createTypeIndex);
        }
    }
}
