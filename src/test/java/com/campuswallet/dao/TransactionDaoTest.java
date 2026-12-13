package com.campuswallet.dao;

import com.campuswallet.db.DatabaseManager;
import com.campuswallet.model.CategorySummary;
import com.campuswallet.model.MonthlySummary;
import com.campuswallet.model.Transaction;
import com.campuswallet.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionDaoTest {

    @TempDir
    Path tempDir;

    private DatabaseManager dbManager;
    private TransactionDao dao;

    @BeforeEach
    void setUp() throws SQLException {
        dbManager = new DatabaseManager(tempDir.resolve("test_finance.db"));
        dbManager.initializeSchema();
        dao = new TransactionDao(dbManager);
    }

    @Test
    void insertFilterAndDeleteTransactions() throws SQLException {
        Transaction allowance = dao.insert(new Transaction(
                LocalDate.of(2026, 12, 1), TransactionType.INCOME, "Allowance", "Monthly stipend", new BigDecimal("500.00")
        ));
        Transaction lunch = dao.insert(new Transaction(
                LocalDate.of(2026, 12, 2), TransactionType.EXPENSE, "Food", "Campus cafe", new BigDecimal("12.50")
        ));

        assertTrue(allowance.getId() > 0);
        assertTrue(lunch.getId() > allowance.getId());

        assertEquals(2, dao.findAll(null).size());
        assertEquals(1, dao.findAll(TransactionType.INCOME).size());
        assertEquals(1, dao.findAll(TransactionType.EXPENSE).size());

        assertTrue(dao.deleteById(lunch.getId()));
        assertFalse(dao.deleteById(lunch.getId()));
        assertEquals(1, dao.findAll(null).size());
    }

    @Test
    void monthlySummaryComputesTotalsAndCategoryExpenses() throws SQLException {
        dao.insert(new Transaction(LocalDate.of(2026, 12, 1), TransactionType.INCOME, "Scholarship", "Grant", new BigDecimal("1000.00")));
        dao.insert(new Transaction(LocalDate.of(2026, 12, 5), TransactionType.EXPENSE, "Food", "Groceries", new BigDecimal("85.25")));
        dao.insert(new Transaction(LocalDate.of(2026, 12, 8), TransactionType.EXPENSE, "Food", "Coffee", new BigDecimal("4.75")));
        dao.insert(new Transaction(LocalDate.of(2026, 12, 9), TransactionType.EXPENSE, "Books", "Lab manual", new BigDecimal("45.00")));
        dao.insert(new Transaction(LocalDate.of(2026, 11, 20), TransactionType.EXPENSE, "Rent", "November rent", new BigDecimal("400.00")));

        MonthlySummary summary = dao.getMonthlySummary(YearMonth.of(2026, 12));
        assertEquals(new BigDecimal("1000.00"), summary.getTotalIncome());
        assertEquals(new BigDecimal("135.00"), summary.getTotalExpenses());
        assertEquals(new BigDecimal("865.00"), summary.getNetBalance());

        List<CategorySummary> categories = summary.getCategoryExpenses();
        assertEquals(2, categories.size());
        assertEquals("Food", categories.get(0).getCategory());
        assertEquals(2, categories.get(0).getTransactionCount());
        assertEquals(new BigDecimal("90.00"), categories.get(0).getTotalSpent());
        assertEquals("Books", categories.get(1).getCategory());
        assertEquals(new BigDecimal("45.00"), categories.get(1).getTotalSpent());
    }

    @Test
    void databaseEnforcesValidTypeAndPositiveAmount() throws SQLException {
        try (Connection conn = dbManager.getConnection();
             Statement stmt = conn.createStatement()) {
            assertThrows(SQLException.class, () -> stmt.execute(
                    "INSERT INTO transactions (date, type, category, description, amount) VALUES ('2026-12-01', 'transfer', 'Food', 'Invalid type', 10.0)"
            ));
            assertThrows(SQLException.class, () -> stmt.execute(
                    "INSERT INTO transactions (date, type, category, description, amount) VALUES ('2026-12-01', 'expense', 'Food', 'Zero amount', 0)"
            ));
        }
    }
}
