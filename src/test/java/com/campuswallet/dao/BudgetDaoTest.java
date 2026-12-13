package com.campuswallet.dao;

import com.campuswallet.db.DatabaseManager;
import com.campuswallet.model.BudgetStatus;
import com.campuswallet.model.Transaction;
import com.campuswallet.model.TransactionType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BudgetDaoTest {

    @TempDir
    Path tempDir;

    private TransactionDao transactionDao;
    private BudgetDao budgetDao;

    @BeforeEach
    void setUp() throws SQLException {
        DatabaseManager dbManager = new DatabaseManager(tempDir.resolve("test_budgets.db"));
        dbManager.initializeSchema();
        transactionDao = new TransactionDao(dbManager);
        budgetDao = new BudgetDao(dbManager);
    }

    @Test
    void upsertUpdatesExistingMonthCategoryBudget() throws SQLException {
        YearMonth dec = YearMonth.of(2026, 12);
        budgetDao.upsert(dec, "Food", new BigDecimal("200.00"));
        budgetDao.upsert(dec, "food", new BigDecimal("250.00"));

        var budgets = budgetDao.findByMonth(dec);
        assertEquals(1, budgets.size());
        assertEquals(new BigDecimal("250.00"), budgets.get(0).getLimitAmount());
    }

    @Test
    void budgetStatusCalculatesSpentAndRemaining() throws SQLException {
        YearMonth dec = YearMonth.of(2026, 12);
        budgetDao.upsert(dec, "Food", new BigDecimal("150.00"));
        budgetDao.upsert(dec, "Transport", new BigDecimal("40.00"));

        transactionDao.insert(new Transaction(LocalDate.of(2026, 12, 3), TransactionType.EXPENSE, "Food", "Dinner", new BigDecimal("30.00")));
        transactionDao.insert(new Transaction(LocalDate.of(2026, 12, 4), TransactionType.EXPENSE, "food", "Snacks", new BigDecimal("20.00")));
        transactionDao.insert(new Transaction(LocalDate.of(2026, 12, 5), TransactionType.EXPENSE, "Transport", "Bus pass", new BigDecimal("55.00")));
        // Income in same category name should not reduce remaining expense budget
        transactionDao.insert(new Transaction(LocalDate.of(2026, 12, 6), TransactionType.INCOME, "Food", "Rebate", new BigDecimal("10.00")));

        List<BudgetStatus> statuses = budgetDao.getBudgetStatuses(dec);
        assertEquals(2, statuses.size());

        BudgetStatus food = statuses.get(0);
        assertEquals("Food", food.getCategory());
        assertEquals(new BigDecimal("50.00"), food.getSpentAmount());
        assertEquals(new BigDecimal("100.00"), food.getRemainingAmount());
        assertFalse(food.isOverBudget());

        BudgetStatus transport = statuses.get(1);
        assertEquals("Transport", transport.getCategory());
        assertEquals(new BigDecimal("55.00"), transport.getSpentAmount());
        assertEquals(new BigDecimal("-15.00"), transport.getRemainingAmount());
        assertTrue(transport.isOverBudget());
    }
}
