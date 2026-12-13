package com.campuswallet.model;

import java.util.Locale;

/**
 * Supported transaction types stored in the local SQLite database.
 */
public enum TransactionType {
    INCOME("income", "Income"),
    EXPENSE("expense", "Expense");

    private final String dbValue;
    private final String displayName;

    TransactionType(String dbValue, String displayName) {
        this.dbValue = dbValue;
        this.displayName = displayName;
    }

    public String getDbValue() {
        return dbValue;
    }

    public String getDisplayName() {
        return displayName;
    }

    public static TransactionType fromDbValue(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Transaction type cannot be null.");
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        for (TransactionType type : values()) {
            if (type.dbValue.equals(normalized)) {
                return type;
            }
        }
        throw new IllegalArgumentException("Unsupported transaction type: " + value);
    }

    @Override
    public String toString() {
        return displayName;
    }
}
