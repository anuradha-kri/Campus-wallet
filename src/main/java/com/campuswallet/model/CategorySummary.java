package com.campuswallet.model;

import java.math.BigDecimal;

/**
 * Expense aggregation for a single category within a month.
 */
public class CategorySummary {
    private final String category;
    private final int transactionCount;
    private final BigDecimal totalSpent;

    public CategorySummary(String category, int transactionCount, BigDecimal totalSpent) {
        this.category = category;
        this.transactionCount = transactionCount;
        this.totalSpent = totalSpent == null ? BigDecimal.ZERO : totalSpent;
    }

    public String getCategory() {
        return category;
    }

    public int getTransactionCount() {
        return transactionCount;
    }

    public BigDecimal getTotalSpent() {
        return totalSpent;
    }
}
