package com.campuswallet.service;

import com.campuswallet.model.Transaction;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Exports transactions to RFC-4180 compliant CSV files.
 */
public final class CsvExporter {
    private CsvExporter() {
    }

    public static void exportTransactions(List<Transaction> transactions, Path outputFile) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(outputFile, StandardCharsets.UTF_8)) {
            writer.write("ID,Date,Type,Category,Description,Amount");
            writer.newLine();
            for (Transaction tx : transactions) {
                writer.write(String.join(",",
                        String.valueOf(tx.getId()),
                        escapeCsv(tx.getDate().toString()),
                        escapeCsv(tx.getType().getDbValue()),
                        escapeCsv(tx.getCategory()),
                        escapeCsv(tx.getDescription()),
                        tx.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString()
                ));
                writer.newLine();
            }
        }
    }

    static String escapeCsv(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.contains(",")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r");
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }
}
