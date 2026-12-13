package com.campuswallet.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;

/**
 * Combines a category budget with actual monthly spending to report progress.
 */
public class BudgetStatus {
    private final YearMonth month;
    private final String category;
    private final BigDecimal limitAmount;
    private final BigDecimal spentAmount;
    private final BigDecimal remainingAmount;

    public BudgetStatus(YearMonth month, String category, BigDecimal limitAmount, BigDecimal spentAmount) {
        this.month = month;
        this.category = category;
        this.limitAmount = limitAmount;
        this.spentAmount = spentAmount == null ? BigDecimal.ZERO : spentAmount;
        this.remainingAmount = limitAmount.subtract(this.spentAmount);
    }

    public YearMonth getMonth() {
        return month;
    }

    public String getCategory() {
        return category;
    }

    public BigDecimal getLimitAmount() {
        return limitAmount;
    }

    public BigDecimal getSpentAmount() {
        return spentAmount;
    }

    public BigDecimal getRemainingAmount() {
        return remainingAmount;
    }

    /**
     * Returns spent percentage relative to the budget limit (can exceed 100 when over budget).
     */
    public double getUsagePercent() {
        if (limitAmount.compareTo(BigDecimal.ZERO) <= 0) {
            return 0.0;
        }
        return spentAmount.multiply(BigDecimal.valueOf(100))
                .divide(limitAmount, 2, RoundingMode.HALF_UP)
                .doubleValue();
    }

    public boolean isOverBudget() {
        return remainingAmount.compareTo(BigDecimal.ZERO) < 0;
    }
}
