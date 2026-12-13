package com.campuswallet.ui;

import com.campuswallet.model.Transaction;
import com.campuswallet.service.CsvExporter;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.border.Border;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Font;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.NumberFormat;
import java.util.List;

/**
 * Shared styling, typography, formatting, and UI helpers for Campus Wallet.
 */
public final class UiTheme {
    public static final Color BG_WINDOW = new Color(245, 247, 250);
    public static final Color BG_CARD = Color.WHITE;
    public static final Color BORDER_SUBTLE = new Color(220, 227, 236);

    public static final Color TEXT_PRIMARY = new Color(30, 41, 59);
    public static final Color TEXT_MUTED = new Color(100, 116, 139);

    public static final Color ACCENT_PRIMARY = new Color(37, 99, 235);
    public static final Color ACCENT_INCOME = new Color(21, 128, 61);
    public static final Color BG_INCOME = new Color(236, 253, 245);
    public static final Color ACCENT_EXPENSE = new Color(185, 28, 28);
    public static final Color BG_EXPENSE = new Color(254, 242, 242);
    public static final Color ACCENT_WARNING = new Color(180, 83, 9);

    public static final Font FONT_TITLE = new Font("SansSerif", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_SECTION = new Font("SansSerif", Font.BOLD, 14);
    public static final Font FONT_KPI_VALUE = new Font("SansSerif", Font.BOLD, 22);
    public static final Font FONT_BODY = new Font("SansSerif", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("SansSerif", Font.BOLD, 13);

    public static final String[] INCOME_CATEGORIES = {
            "Allowance", "Scholarship", "Part-time Wages", "Refund", "Other"
    };

    public static final String[] EXPENSE_CATEGORIES = {
            "Food", "Transport", "Books", "Rent", "Entertainment", "Utilities", "Other"
    };

    private UiTheme() {
    }

    public static String formatCurrency(BigDecimal amount) {
        NumberFormat formatter = NumberFormat.getCurrencyInstance();
        return formatter.format(amount == null ? BigDecimal.ZERO : amount);
    }

    public static Border createCardBorder() {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER_SUBTLE, 1),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
        );
    }

    public static JPanel createCardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(BG_CARD);
        panel.setBorder(createCardBorder());
        return panel;
    }

    public static JButton createPrimaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(FONT_BOLD);
        button.setBackground(ACCENT_PRIMARY);
        button.setForeground(Color.WHITE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton createSecondaryButton(String text) {
        JButton button = new JButton(text);
        button.setFont(FONT_BODY);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JButton createDangerButton(String text) {
        JButton button = new JButton(text);
        button.setFont(FONT_BOLD);
        button.setForeground(ACCENT_EXPENSE);
        button.setFocusPainted(false);
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(28);
        table.setShowGrid(true);
        table.setGridColor(new Color(235, 240, 245));
        table.setFillsViewportHeight(true);
        table.getTableHeader().setFont(FONT_BOLD);
        table.getTableHeader().setReorderingAllowed(false);
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Validation / Error", JOptionPane.ERROR_MESSAGE);
    }

    public static void showInfo(Component parent, String title, String message) {
        JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
    }

    /**
     * Prompts for a CSV destination path and exports the supplied transactions.
     *
     * @return true if the export completed, false if canceled or empty
     */
    public static boolean exportTransactionsWithChooser(
            Component parent,
            List<Transaction> transactions,
            String suggestedFileName) {
        if (transactions.isEmpty()) {
            showInfo(parent, "Nothing to Export", "There are no transactions matching the current selection to export.");
            return false;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export Transactions to CSV");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV Files (*.csv)", "csv"));
        chooser.setSelectedFile(new File(suggestedFileName));

        if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
            return false;
        }

        Path path = chooser.getSelectedFile().toPath();
        if (!path.getFileName().toString().toLowerCase().endsWith(".csv")) {
            path = path.resolveSibling(path.getFileName().toString() + ".csv");
        }

        if (Files.exists(path)) {
            int overwrite = JOptionPane.showConfirmDialog(
                    parent,
                    "File \"" + path.getFileName() + "\" already exists. Overwrite it?",
                    "Confirm Overwrite",
                    JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE
            );
            if (overwrite != JOptionPane.YES_OPTION) {
                return false;
            }
        }

        try {
            CsvExporter.exportTransactions(transactions, path);
            showInfo(parent, "Export Successful",
                    "Exported " + transactions.size() + " transaction(s) to:\n" + path.toAbsolutePath());
            return true;
        } catch (IOException ex) {
            showError(parent, "Failed to export CSV: " + ex.getMessage());
            return false;
        }
    }
}
