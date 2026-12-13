package com.campuswallet.model;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.Objects;

/**
 * Represents a monthly spending limit for a single expense category.
 */
public class Budget {
    private long id;
    private YearMonth month;
    private String category;
    private BigDecimal limitAmount;

    public Budget(long id, YearMonth month, String category, BigDecimal limitAmount) {
        this.id = id;
        this.month = Objects.requireNonNull(month, "month must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.limitAmount = Objects.requireNonNull(limitAmount, "limitAmount must not be null");
    }

    public Budget(YearMonth month, String category, BigDecimal limitAmount) {
        this(0L, month, category, limitAmount);
    }

    public long getId() {
        return id;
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
}
