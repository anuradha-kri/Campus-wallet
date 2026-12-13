package com.campuswallet.model;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Represents a single income or expense transaction.
 */
public class Transaction {
    private long id;
    private LocalDate date;
    private TransactionType type;
    private String category;
    private String description;
    private BigDecimal amount;

    public Transaction(long id, LocalDate date, TransactionType type, String category, String description, BigDecimal amount) {
        this.id = id;
        this.date = Objects.requireNonNull(date, "date must not be null");
        this.type = Objects.requireNonNull(type, "type must not be null");
        this.category = Objects.requireNonNull(category, "category must not be null");
        this.description = description == null ? "" : description;
        this.amount = Objects.requireNonNull(amount, "amount must not be null");
    }

    public Transaction(LocalDate date, TransactionType type, String category, String description, BigDecimal amount) {
        this(0L, date, type, category, description, amount);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public TransactionType getType() {
        return type;
    }

    public String getCategory() {
        return category;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getAmount() {
        return amount;
    }
}
