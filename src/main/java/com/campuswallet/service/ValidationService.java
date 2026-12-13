package com.campuswallet.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;

/**
 * Validates user input for dates, months, categories, and positive monetary amounts.
 */
public final class ValidationService {
    private static final DateTimeFormatter STRICT_DATE_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);
    private static final DateTimeFormatter STRICT_MONTH_FORMAT =
            DateTimeFormatter.ofPattern("uuuu-MM").withResolverStyle(ResolverStyle.STRICT);

    private ValidationService() {
    }

    public static LocalDate parseDate(String rawDate) {
        if (rawDate == null || rawDate.trim().isEmpty()) {
            throw new IllegalArgumentException("Date is required in YYYY-MM-DD format.");
        }
        String trimmed = rawDate.trim();
        if (!trimmed.matches("^\\d{4}-\\d{2}-\\d{2}$")) {
            throw new IllegalArgumentException("Date must follow YYYY-MM-DD format (e.g., 2026-12-12).");
        }
        try {
            return LocalDate.parse(trimmed, STRICT_DATE_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid calendar date: " + trimmed);
        }
    }

    public static YearMonth parseMonth(String rawMonth) {
        if (rawMonth == null || rawMonth.trim().isEmpty()) {
            throw new IllegalArgumentException("Month is required in YYYY-MM format.");
        }
        String trimmed = rawMonth.trim();
        if (!trimmed.matches("^\\d{4}-\\d{2}$")) {
            throw new IllegalArgumentException("Month must follow YYYY-MM format (e.g., 2026-12).");
        }
        try {
            return YearMonth.parse(trimmed, STRICT_MONTH_FORMAT);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Invalid month: " + trimmed);
        }
    }

    public static BigDecimal parsePositiveAmount(String rawAmount, String fieldName) {
        if (rawAmount == null || rawAmount.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " is required.");
        }
        String trimmed = rawAmount.trim();
        BigDecimal value;
        try {
            value = new BigDecimal(trimmed);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + " must be a valid positive number.");
        }
        if (value.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException(fieldName + " must be greater than 0.");
        }
        if (value.scale() > 2) {
            throw new IllegalArgumentException(fieldName + " can have at most 2 decimal places.");
        }
        return value.setScale(2, RoundingMode.HALF_UP);
    }

    public static String requireNonBlank(String rawValue, String fieldName) {
        if (rawValue == null || rawValue.trim().isEmpty()) {
            throw new IllegalArgumentException(fieldName + " cannot be empty.");
        }
        return rawValue.trim();
    }
}
