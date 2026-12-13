package com.campuswallet.ui;

import com.campuswallet.dao.TransactionDao;
import com.campuswallet.model.CategorySummary;
import com.campuswallet.model.MonthlySummary;
import com.campuswallet.model.Transaction;
import com.campuswallet.service.ValidationService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;

/**
 * Panel displaying monthly totals and category-wise expense breakdowns.
 */
public class MonthlyReportPanel extends JPanel {
    private final TransactionDao transactionDao;

    private final JComboBox<String> monthCombo = new JComboBox<>();
    private final JLabel incomeValueLabel = new JLabel();
    private final JLabel expenseValueLabel = new JLabel();
    private final JLabel netValueLabel = new JLabel();

    private final DefaultTableModel tableModel;
    private final JTable table;
    private boolean updatingMonthCombo = false;

    public MonthlyReportPanel(TransactionDao transactionDao) {
        this.transactionDao = transactionDao;

        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_WINDOW);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tableModel = new DefaultTableModel(
                new Object[]{"Category", "Transactions", "Total Spent", "% of Monthly Expenses"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 1 -> Integer.class;
                    case 2 -> BigDecimal.class;
                    case 3 -> Double.class;
                    default -> String.class;
                };
            }
        };

        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.setRowSorter(new TableRowSorter<>(tableModel));
        configureRenderers();

        add(buildHeaderCard(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildHeaderCard() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 12));
        wrapper.setOpaque(false);

        // Controls bar
        JPanel controlsCard = UiTheme.createCardPanel();
        controlsCard.setLayout(new BorderLayout());

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel title = new JLabel("Monthly Spending Report");
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT_PRIMARY);
        left.add(title);

        left.add(new JLabel("   Month (YYYY-MM):"));
        monthCombo.setFont(UiTheme.FONT_BODY);
        monthCombo.setEditable(true);
        monthCombo.addActionListener(e -> {
            if (!updatingMonthCombo) {
                loadSelectedMonthReport();
            }
        });
        left.add(monthCombo);

        JButton loadButton = UiTheme.createPrimaryButton("Load Report");
        loadButton.addActionListener(e -> loadSelectedMonthReport());
        left.add(loadButton);

        JButton exportMonthBtn = UiTheme.createSecondaryButton("Export Month CSV");
        exportMonthBtn.addActionListener(e -> handleExportSelectedMonth());

        controlsCard.add(left, BorderLayout.WEST);
        controlsCard.add(exportMonthBtn, BorderLayout.EAST);

        // Summary KPI cards for selected month
        JPanel kpiGrid = new JPanel(new GridLayout(1, 3, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(createStatCard("Total Income", incomeValueLabel, UiTheme.ACCENT_INCOME));
        kpiGrid.add(createStatCard("Total Expenses", expenseValueLabel, UiTheme.ACCENT_EXPENSE));
        kpiGrid.add(createStatCard("Net Amount", netValueLabel, UiTheme.ACCENT_PRIMARY));

        wrapper.add(controlsCard, BorderLayout.NORTH);
        wrapper.add(kpiGrid, BorderLayout.CENTER);
        return wrapper;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 8));

        JLabel label = new JLabel("Expenses by Category");
        label.setFont(UiTheme.FONT_SECTION);
        label.setForeground(UiTheme.TEXT_PRIMARY);
        card.add(label, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private JPanel createStatCard(String title, JLabel valueLabel, Color accentColor) {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 6));

        JLabel titleLabel = new JLabel(title);
        titleLabel.setFont(UiTheme.FONT_SUBTITLE);
        titleLabel.setForeground(UiTheme.TEXT_MUTED);

        valueLabel.setFont(UiTheme.FONT_KPI_VALUE);
        valueLabel.setForeground(accentColor);
        valueLabel.setText(UiTheme.formatCurrency(BigDecimal.ZERO));

        card.add(titleLabel, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private void configureRenderers() {
        DefaultTableCellRenderer countRenderer = new DefaultTableCellRenderer();
        countRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(1).setCellRenderer(countRenderer);

        DefaultTableCellRenderer currencyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setFont(UiTheme.FONT_BOLD);
                if (value instanceof BigDecimal amount) {
                    setText(UiTheme.formatCurrency(amount));
                }
                return this;
            }
        };
        table.getColumnModel().getColumn(2).setCellRenderer(currencyRenderer);

        DefaultTableCellRenderer percentRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (value instanceof Double d) {
                    setText(String.format("%.1f%%", d));
                }
                return this;
            }
        };
        table.getColumnModel().getColumn(3).setCellRenderer(percentRenderer);
    }

    private YearMonth getSelectedMonth() {
        Object item = monthCombo.isEditable()
                ? monthCombo.getEditor().getItem()
                : monthCombo.getSelectedItem();
        String raw = item == null ? YearMonth.now().toString() : item.toString();
        return ValidationService.parseMonth(raw);
    }

    private void loadSelectedMonthReport() {
        try {
            YearMonth month = getSelectedMonth();
            MonthlySummary summary = transactionDao.getMonthlySummary(month);

            incomeValueLabel.setText(UiTheme.formatCurrency(summary.getTotalIncome()));
            expenseValueLabel.setText(UiTheme.formatCurrency(summary.getTotalExpenses()));
            netValueLabel.setText(UiTheme.formatCurrency(summary.getNetBalance()));
            netValueLabel.setForeground(summary.getNetBalance().compareTo(BigDecimal.ZERO) < 0
                    ? UiTheme.ACCENT_EXPENSE
                    : UiTheme.ACCENT_INCOME);

            tableModel.setRowCount(0);
            BigDecimal totalExpenses = summary.getTotalExpenses();
            for (CategorySummary category : summary.getCategoryExpenses()) {
                double share = 0.0;
                if (totalExpenses.compareTo(BigDecimal.ZERO) > 0) {
                    share = category.getTotalSpent()
                            .multiply(BigDecimal.valueOf(100))
                            .divide(totalExpenses, 2, RoundingMode.HALF_UP)
                            .doubleValue();
                }
                tableModel.addRow(new Object[]{
                        category.getCategory(),
                        category.getTransactionCount(),
                        category.getTotalSpent(),
                        share
                });
            }
        } catch (IllegalArgumentException ex) {
            UiTheme.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to load monthly report: " + ex.getMessage());
        }
    }

    private void handleExportSelectedMonth() {
        try {
            YearMonth month = getSelectedMonth();
            List<Transaction> monthTransactions = transactionDao.findByMonth(month);
            UiTheme.exportTransactionsWithChooser(
                    this,
                    monthTransactions,
                    "campus_wallet_" + month + ".csv"
            );
        } catch (IllegalArgumentException ex) {
            UiTheme.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to load month transactions for export: " + ex.getMessage());
        }
    }

    public final void refreshData() {
        try {
            Object currentSelection = monthCombo.isEditable()
                    ? monthCombo.getEditor().getItem()
                    : monthCombo.getSelectedItem();
            String selectedText = currentSelection == null || currentSelection.toString().isBlank()
                    ? YearMonth.now().toString()
                    : currentSelection.toString().trim();

            List<YearMonth> months = transactionDao.getAvailableMonths();
            DefaultComboBoxModel<String> model = new DefaultComboBoxModel<>();
            for (YearMonth m : months) {
                model.addElement(m.toString());
            }
            if (model.getIndexOf(selectedText) < 0) {
                model.insertElementAt(selectedText, 0);
            }

            updatingMonthCombo = true;
            monthCombo.setModel(model);
            monthCombo.setSelectedItem(selectedText);
            updatingMonthCombo = false;

            loadSelectedMonthReport();
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to refresh report months: " + ex.getMessage());
        }
    }
}
