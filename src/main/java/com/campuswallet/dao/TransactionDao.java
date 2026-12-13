package com.campuswallet.dao;

import com.campuswallet.db.DatabaseManager;
import com.campuswallet.model.CategorySummary;
import com.campuswallet.model.MonthlySummary;
import com.campuswallet.model.Transaction;
import com.campuswallet.model.TransactionType;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Data access object for income and expense transactions.
 */
public class TransactionDao {
    private final DatabaseManager databaseManager;

    public TransactionDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    public Transaction insert(Transaction transaction) throws SQLException {
        String sql = """
                INSERT INTO transactions (date, type, category, description, amount)
                VALUES (?, ?, ?, ?, ?)
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, transaction.getDate().toString());
            ps.setString(2, transaction.getType().getDbValue());
            ps.setString(3, transaction.getCategory().trim());
            ps.setString(4, transaction.getDescription().trim());
            ps.setDouble(5, toTwoDecimals(transaction.getAmount()).doubleValue());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    transaction.setId(keys.getLong(1));
                }
            }
            return transaction;
        }
    }

    public List<Transaction> findAll(TransactionType typeFilter) throws SQLException {
        StringBuilder sql = new StringBuilder("""
                SELECT id, date, type, category, description, amount
                FROM transactions
                """);
        if (typeFilter != null) {
            sql.append(" WHERE type = ?");
        }
        sql.append(" ORDER BY date DESC, id DESC");

        List<Transaction> results = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            if (typeFilter != null) {
                ps.setString(1, typeFilter.getDbValue());
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        }
        return results;
    }

    public List<Transaction> findByMonth(YearMonth month) throws SQLException {
        String sql = """
                SELECT id, date, type, category, description, amount
                FROM transactions
                WHERE substr(date, 1, 7) = ?
                ORDER BY date DESC, id DESC
                """;
        List<Transaction> results = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(mapRow(rs));
                }
            }
        }
        return results;
    }

    public boolean deleteById(long id) throws SQLException {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    public MonthlySummary getMonthlySummary(YearMonth month) throws SQLException {
        String totalsSql = """
                SELECT
                    COALESCE(SUM(CASE WHEN type = 'income' THEN amount ELSE 0 END), 0.0) AS total_income,
                    COALESCE(SUM(CASE WHEN type = 'expense' THEN amount ELSE 0 END), 0.0) AS total_expense
                FROM transactions
                WHERE substr(date, 1, 7) = ?
                """;

        BigDecimal totalIncome = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal totalExpenses = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(totalsSql)) {
            ps.setString(1, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    totalIncome = toTwoDecimals(rs.getDouble("total_income"));
                    totalExpenses = toTwoDecimals(rs.getDouble("total_expense"));
                }
            }
        }

        List<CategorySummary> categoryExpenses = getExpensesByCategory(month);
        return new MonthlySummary(month, totalIncome, totalExpenses, categoryExpenses);
    }

    public List<CategorySummary> getExpensesByCategory(YearMonth month) throws SQLException {
        String sql = """
                SELECT category, COUNT(*) AS tx_count, COALESCE(SUM(amount), 0.0) AS total_spent
                FROM transactions
                WHERE substr(date, 1, 7) = ? AND type = 'expense'
                GROUP BY LOWER(category)
                ORDER BY total_spent DESC, category ASC
                """;
        List<CategorySummary> results = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new CategorySummary(
                            rs.getString("category"),
                            rs.getInt("tx_count"),
                            toTwoDecimals(rs.getDouble("total_spent"))
                    ));
                }
            }
        }
        return results;
    }

    /**
     * Returns distinct months found in transactions and budgets, always including the current month,
     * sorted from newest to oldest.
     */
    public List<YearMonth> getAvailableMonths() throws SQLException {
        String sql = """
                SELECT DISTINCT month_val FROM (
                    SELECT substr(date, 1, 7) AS month_val FROM transactions
                    UNION
                    SELECT month AS month_val FROM budgets
                )
                ORDER BY month_val DESC
                """;
        Set<YearMonth> months = new LinkedHashSet<>();
        months.add(YearMonth.now());
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                String value = rs.getString("month_val");
                if (value != null && !value.isBlank()) {
                    months.add(YearMonth.parse(value));
                }
            }
        }
        return months.stream()
                .sorted((a, b) -> b.compareTo(a))
                .toList();
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getLong("id"),
                LocalDate.parse(rs.getString("date")),
                TransactionType.fromDbValue(rs.getString("type")),
                rs.getString("category"),
                rs.getString("description"),
                toTwoDecimals(rs.getDouble("amount"))
        );
    }

    private static BigDecimal toTwoDecimals(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal toTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
