package com.campuswallet.service;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ValidationServiceTest {

    @Test
    void parseDateAcceptsValidIsoDate() {
        assertEquals(LocalDate.of(2026, 12, 12), ValidationService.parseDate(" 2026-12-12 "));
    }

    @Test
    void parseDateRejectsInvalidFormatsAndDates() {
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parseDate("12-12-2026"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parseDate("2026-02-30"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parseDate(""));
    }

    @Test
    void parseMonthAcceptsValidYearMonth() {
        assertEquals(YearMonth.of(2026, 12), ValidationService.parseMonth("2026-12"));
    }

    @Test
    void parseMonthRejectsInvalidMonth() {
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parseMonth("2026-13"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parseMonth("2026/12"));
    }

    @Test
    void parsePositiveAmountAcceptsPositiveNumbers() {
        assertEquals(new BigDecimal("42.50"), ValidationService.parsePositiveAmount("42.5", "Amount"));
        assertEquals(new BigDecimal("100.00"), ValidationService.parsePositiveAmount("100", "Amount"));
    }

    @Test
    void parsePositiveAmountRejectsZeroNegativeAndInvalidValues() {
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parsePositiveAmount("0", "Amount"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parsePositiveAmount("-5.00", "Amount"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parsePositiveAmount("abc", "Amount"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.parsePositiveAmount("10.123", "Amount"));
    }

    @Test
    void requireNonBlankTrimsOrThrows() {
        assertEquals("Food", ValidationService.requireNonBlank("  Food  ", "Category"));
        assertThrows(IllegalArgumentException.class, () -> ValidationService.requireNonBlank("   ", "Category"));
    }
}
