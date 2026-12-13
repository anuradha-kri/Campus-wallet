package com.campuswallet.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;

/**
 * Aggregated monthly financial overview.
 */
public class MonthlySummary {
    private final YearMonth month;
    private final BigDecimal totalIncome;
    private final BigDecimal totalExpenses;
    private final BigDecimal netBalance;
    private final List<CategorySummary> categoryExpenses;

    public MonthlySummary(
            YearMonth month,
            BigDecimal totalIncome,
            BigDecimal totalExpenses,
            List<CategorySummary> categoryExpenses) {
        this.month = month;
        this.totalIncome = totalIncome == null ? BigDecimal.ZERO : totalIncome;
        this.totalExpenses = totalExpenses == null ? BigDecimal.ZERO : totalExpenses;
        this.netBalance = this.totalIncome.subtract(this.totalExpenses);
        this.categoryExpenses = categoryExpenses == null ? List.of() : List.copyOf(categoryExpenses);
    }

    public YearMonth getMonth() {
        return month;
    }

    public BigDecimal getTotalIncome() {
        return totalIncome;
    }

    public BigDecimal getTotalExpenses() {
        return totalExpenses;
    }

    public BigDecimal getNetBalance() {
        return netBalance;
    }

    public List<CategorySummary> getCategoryExpenses() {
        return categoryExpenses;
    }
}
