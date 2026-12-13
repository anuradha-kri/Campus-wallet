package com.campuswallet.service;

import com.campuswallet.model.Transaction;
import com.campuswallet.model.TransactionType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CsvExporterTest {

    @TempDir
    Path tempDir;

    @Test
    void exportTransactionsWritesHeaderAndEscapesSpecialCharacters() throws IOException {
        Path csvFile = tempDir.resolve("export.csv");
        List<Transaction> transactions = List.of(
                new Transaction(1L, LocalDate.of(2026, 12, 10), TransactionType.EXPENSE, "Books", "Java \"17\", Guide", new BigDecimal("49.95")),
                new Transaction(2L, LocalDate.of(2026, 12, 11), TransactionType.INCOME, "Part-time Wages", "Campus library shift", new BigDecimal("120.00"))
        );

        CsvExporter.exportTransactions(transactions, csvFile);

        List<String> lines = Files.readAllLines(csvFile);
        assertEquals(3, lines.size());
        assertEquals("ID,Date,Type,Category,Description,Amount", lines.get(0));
        assertEquals("1,2026-12-10,expense,Books,\"Java \"\"17\"\", Guide\",49.95", lines.get(1));
        assertEquals("2,2026-12-11,income,Part-time Wages,Campus library shift,120.00", lines.get(2));
    }
}
