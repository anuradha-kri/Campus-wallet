package com.campuswallet.dao;

import com.campuswallet.db.DatabaseManager;
import com.campuswallet.model.Budget;
import com.campuswallet.model.BudgetStatus;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

/**
 * Data access object for monthly category budgets.
 */
public class BudgetDao {
    private final DatabaseManager databaseManager;

    public BudgetDao(DatabaseManager databaseManager) {
        this.databaseManager = databaseManager;
    }

    /**
     * Inserts a new budget or updates the limit if one already exists for the month and category.
     */
    public void upsert(YearMonth month, String category, BigDecimal limitAmount) throws SQLException {
        String sql = """
                INSERT INTO budgets (month, category, limit_amount)
                VALUES (?, ?, ?)
                ON CONFLICT(month, category) DO UPDATE SET
                    category = excluded.category,
                    limit_amount = excluded.limit_amount
                """;
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month.toString());
            ps.setString(2, category.trim());
            ps.setDouble(3, toTwoDecimals(limitAmount).doubleValue());
            ps.executeUpdate();
        }
    }

    public List<Budget> findByMonth(YearMonth month) throws SQLException {
        String sql = """
                SELECT id, month, category, limit_amount
                FROM budgets
                WHERE month = ?
                ORDER BY category ASC
                """;
        List<Budget> results = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    results.add(new Budget(
                            rs.getLong("id"),
                            YearMonth.parse(rs.getString("month")),
                            rs.getString("category"),
                            toTwoDecimals(rs.getDouble("limit_amount"))
                    ));
                }
            }
        }
        return results;
    }

    public boolean delete(YearMonth month, String category) throws SQLException {
        String sql = "DELETE FROM budgets WHERE month = ? AND LOWER(category) = LOWER(?)";
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month.toString());
            ps.setString(2, category.trim());
            return ps.executeUpdate() > 0;
        }
    }

    /**
     * Returns each budget for the given month paired with actual expenses spent in that category.
     */
    public List<BudgetStatus> getBudgetStatuses(YearMonth month) throws SQLException {
        String sql = """
                SELECT
                    b.month,
                    b.category,
                    b.limit_amount,
                    COALESCE(SUM(t.amount), 0.0) AS spent_amount
                FROM budgets b
                LEFT JOIN transactions t
                    ON substr(t.date, 1, 7) = b.month
                    AND t.type = 'expense'
                    AND LOWER(t.category) = LOWER(b.category)
                WHERE b.month = ?
                GROUP BY b.id, b.month, b.category, b.limit_amount
                ORDER BY b.category ASC
                """;
        List<BudgetStatus> statuses = new ArrayList<>();
        try (Connection conn = databaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, month.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    statuses.add(new BudgetStatus(
                            YearMonth.parse(rs.getString("month")),
                            rs.getString("category"),
                            toTwoDecimals(rs.getDouble("limit_amount")),
                            toTwoDecimals(rs.getDouble("spent_amount"))
                    ));
                }
            }
        }
        return statuses;
    }

    private static BigDecimal toTwoDecimals(BigDecimal value) {
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal toTwoDecimals(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
