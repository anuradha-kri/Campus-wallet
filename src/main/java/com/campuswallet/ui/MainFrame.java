package com.campuswallet.ui;

import com.campuswallet.dao.BudgetDao;
import com.campuswallet.dao.TransactionDao;
import com.campuswallet.db.DatabaseManager;
import com.campuswallet.model.MonthlySummary;
import com.campuswallet.model.Transaction;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Main application window for Campus Wallet.
 */
public class MainFrame extends JFrame {
    private static final DateTimeFormatter MONTH_DISPLAY_FORMAT = DateTimeFormatter.ofPattern("MMMM yyyy");

    private final TransactionDao transactionDao;
    private final BudgetDao budgetDao;

    private final JLabel currentIncomeLabel = new JLabel();
    private final JLabel currentExpenseLabel = new JLabel();
    private final JLabel currentBalanceLabel = new JLabel();

    private final TransactionsPanel transactionsPanel;
    private final BudgetsPanel budgetsPanel;
    private final MonthlyReportPanel monthlyReportPanel;

    public MainFrame(DatabaseManager databaseManager) {
        this.transactionDao = new TransactionDao(databaseManager);
        this.budgetDao = new BudgetDao(databaseManager);

        setTitle("Campus Wallet — Student Personal Finance Manager");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(940, 680));
        setSize(1040, 740);
        setLocationRelativeTo(null);

        setJMenuBar(buildMenuBar());

        JPanel root = new JPanel(new BorderLayout(0, 0));
        root.setBackground(UiTheme.BG_WINDOW);

        root.add(buildTopDashboard(), BorderLayout.NORTH);

        transactionsPanel = new TransactionsPanel(transactionDao, this::refreshAll);
        budgetsPanel = new BudgetsPanel(budgetDao, transactionDao, this::refreshAll);
        monthlyReportPanel = new MonthlyReportPanel(transactionDao);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(UiTheme.FONT_BOLD);
        tabs.addTab("Transactions", transactionsPanel);
        tabs.addTab("Category Budgets", budgetsPanel);
        tabs.addTab("Monthly Reports", monthlyReportPanel);
        root.add(tabs, BorderLayout.CENTER);

        root.add(buildStatusBar(), BorderLayout.SOUTH);

        setContentPane(root);
        refreshCurrentMonthSummary();
    }

    private JMenuBar buildMenuBar() {
        JMenuBar menuBar = new JMenuBar();

        JMenu fileMenu = new JMenu("File");
        JMenuItem exportAllItem = new JMenuItem("Export All Transactions to CSV...");
        exportAllItem.addActionListener(e -> exportAllTransactions());
        JMenuItem exitItem = new JMenuItem("Exit");
        exitItem.addActionListener(e -> dispose());
        fileMenu.add(exportAllItem);
        fileMenu.addSeparator();
        fileMenu.add(exitItem);

        JMenu helpMenu = new JMenu("Help");
        JMenuItem aboutItem = new JMenuItem("About Campus Wallet");
        aboutItem.addActionListener(e -> showAboutDialog());
        helpMenu.add(aboutItem);

        menuBar.add(fileMenu);
        menuBar.add(helpMenu);
        return menuBar;
    }

    private JPanel buildTopDashboard() {
        JPanel container = new JPanel(new BorderLayout(0, 12));
        container.setBackground(UiTheme.BG_WINDOW);
        container.setBorder(BorderFactory.createEmptyBorder(14, 14, 6, 14));

        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);

        JLabel title = new JLabel("Campus Wallet");
        title.setFont(UiTheme.FONT_TITLE);
        title.setForeground(UiTheme.TEXT_PRIMARY);

        YearMonth currentMonth = YearMonth.now();
        JLabel subtitle = new JLabel(currentMonth.format(MONTH_DISPLAY_FORMAT) + " Summary (" + currentMonth + ")");
        subtitle.setFont(UiTheme.FONT_SUBTITLE);
        subtitle.setForeground(UiTheme.TEXT_MUTED);

        titleRow.add(title, BorderLayout.WEST);
        titleRow.add(subtitle, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(1, 3, 12, 0));
        cards.setOpaque(false);
        cards.add(createSummaryCard("Current Month Income", currentIncomeLabel, UiTheme.BG_INCOME, UiTheme.ACCENT_INCOME));
        cards.add(createSummaryCard("Current Month Expenses", currentExpenseLabel, UiTheme.BG_EXPENSE, UiTheme.ACCENT_EXPENSE));
        cards.add(createSummaryCard("Net Balance (Income - Expenses)", currentBalanceLabel, UiTheme.BG_CARD, UiTheme.ACCENT_PRIMARY));

        container.add(titleRow, BorderLayout.NORTH);
        container.add(cards, BorderLayout.CENTER);
        return container;
    }

    private JPanel createSummaryCard(String labelText, JLabel valueLabel, Color bgColor, Color valueColor) {
        JPanel card = UiTheme.createCardPanel();
        card.setBackground(bgColor);
        card.setLayout(new BorderLayout(0, 6));

        JLabel label = new JLabel(labelText);
        label.setFont(UiTheme.FONT_SUBTITLE);
        label.setForeground(UiTheme.TEXT_MUTED);

        valueLabel.setFont(UiTheme.FONT_KPI_VALUE);
        valueLabel.setForeground(valueColor);
        valueLabel.setText(UiTheme.formatCurrency(BigDecimal.ZERO));

        card.add(label, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildStatusBar() {
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setBackground(UiTheme.BG_CARD);
        statusBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, UiTheme.BORDER_SUBTLE),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));

        String dbLocation = Path.of(DatabaseManager.DEFAULT_DB_FILE).toAbsolutePath().toString();
        JLabel dbLabel = new JLabel("Local SQLite Database: " + dbLocation);
        dbLabel.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 12));
        dbLabel.setForeground(UiTheme.TEXT_MUTED);
        statusBar.add(dbLabel, BorderLayout.WEST);
        return statusBar;
    }

    private void refreshAll() {
        refreshCurrentMonthSummary();
        transactionsPanel.refreshData();
        budgetsPanel.refreshData();
        monthlyReportPanel.refreshData();
    }

    private void refreshCurrentMonthSummary() {
        try {
            MonthlySummary summary = transactionDao.getMonthlySummary(YearMonth.now());
            currentIncomeLabel.setText(UiTheme.formatCurrency(summary.getTotalIncome()));
            currentExpenseLabel.setText(UiTheme.formatCurrency(summary.getTotalExpenses()));
            currentBalanceLabel.setText(UiTheme.formatCurrency(summary.getNetBalance()));
            currentBalanceLabel.setForeground(summary.getNetBalance().compareTo(BigDecimal.ZERO) < 0
                    ? UiTheme.ACCENT_EXPENSE
                    : UiTheme.ACCENT_INCOME);
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to refresh current month summary: " + ex.getMessage());
        }
    }

    private void exportAllTransactions() {
        try {
            List<Transaction> all = transactionDao.findAll(null);
            UiTheme.exportTransactionsWithChooser(
                    this,
                    all,
                    "campus_wallet_all_" + LocalDate.now() + ".csv"
            );
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to load transactions for export: " + ex.getMessage());
        }
    }

    private void showAboutDialog() {
        String dbPath = Path.of(DatabaseManager.DEFAULT_DB_FILE).toAbsolutePath().toString();
        UiTheme.showInfo(
                this,
                "About Campus Wallet",
                """
                Campus Wallet — Student Personal Finance Manager
                Offline-first single-user personal finance tracker.

                Database file:
                %s

                Keep this file private if it contains personal financial records.
                """.formatted(dbPath)
        );
    }
}
