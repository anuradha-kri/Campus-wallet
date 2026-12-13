package com.campuswallet.ui;

import com.campuswallet.dao.BudgetDao;
import com.campuswallet.dao.TransactionDao;
import com.campuswallet.model.BudgetStatus;
import com.campuswallet.service.ValidationService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.math.BigDecimal;
import java.sql.SQLException;
import java.time.YearMonth;
import java.util.List;

/**
 * Panel for setting monthly category budgets and tracking spending progress.
 */
public class BudgetsPanel extends JPanel {
    private final BudgetDao budgetDao;
    private final TransactionDao transactionDao;
    private final Runnable onDataChanged;

    private final JTextField formMonthField = new JTextField(8);
    private final JComboBox<String> categoryCombo = new JComboBox<>(UiTheme.EXPENSE_CATEGORIES);
    private final JTextField limitField = new JTextField(10);

    private final JComboBox<String> viewMonthCombo = new JComboBox<>();
    private final DefaultTableModel tableModel;
    private final JTable table;
    private boolean updatingMonthCombo = false;

    public BudgetsPanel(BudgetDao budgetDao, TransactionDao transactionDao, Runnable onDataChanged) {
        this.budgetDao = budgetDao;
        this.transactionDao = transactionDao;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_WINDOW);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tableModel = new DefaultTableModel(
                new Object[]{"Category", "Monthly Limit", "Spent", "Remaining", "Progress"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 1, 2, 3 -> BigDecimal.class;
                    case 4 -> Double.class;
                    default -> String.class;
                };
            }
        };

        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(new TableRowSorter<>(tableModel));
        configureRenderers();

        formMonthField.setText(YearMonth.now().toString());
        add(buildFormCard(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        refreshData();
    }

    private JPanel buildFormCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JLabel title = new JLabel("Set or Update Category Budget");
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        formMonthField.setFont(UiTheme.FONT_BODY);
        categoryCombo.setFont(UiTheme.FONT_BODY);
        categoryCombo.setEditable(true);
        limitField.setFont(UiTheme.FONT_BODY);

        gbc.gridy = 0;
        gbc.gridx = 0;
        gbc.weightx = 0.2;
        form.add(createFieldLabel("Month (YYYY-MM)"), gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.4;
        form.add(createFieldLabel("Category"), gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.25;
        form.add(createFieldLabel("Monthly Limit"), gbc);

        gbc.gridy = 1;
        gbc.gridx = 0;
        gbc.weightx = 0.2;
        form.add(formMonthField, gbc);
        gbc.gridx = 1;
        gbc.weightx = 0.4;
        form.add(categoryCombo, gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.25;
        form.add(limitField, gbc);

        JButton saveButton = UiTheme.createPrimaryButton("Save Budget");
        saveButton.addActionListener(e -> handleSaveBudget());
        gbc.gridx = 3;
        gbc.weightx = 0.15;
        gbc.fill = GridBagConstraints.NONE;
        gbc.anchor = GridBagConstraints.EAST;
        form.add(saveButton, gbc);

        card.add(form, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        left.setOpaque(false);
        JLabel title = new JLabel("Budget Progress");
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT_PRIMARY);
        left.add(title);

        left.add(new JLabel("   Month:"));
        viewMonthCombo.setFont(UiTheme.FONT_BODY);
        viewMonthCombo.setEditable(true);
        viewMonthCombo.addActionListener(e -> {
            if (!updatingMonthCombo) {
                loadSelectedMonthBudgets();
            }
        });
        left.add(viewMonthCombo);

        JButton loadBtn = UiTheme.createSecondaryButton("View");
        loadBtn.addActionListener(e -> loadSelectedMonthBudgets());
        left.add(loadBtn);

        JButton deleteBtn = UiTheme.createDangerButton("Remove Selected");
        deleteBtn.addActionListener(e -> handleDeleteSelected());

        toolbar.add(left, BorderLayout.WEST);
        toolbar.add(deleteBtn, BorderLayout.EAST);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private void configureRenderers() {
        DefaultTableCellRenderer currencyRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                if (value instanceof BigDecimal amount) {
                    setText(UiTheme.formatCurrency(amount));
                    if (!isSelected && column == 3) {
                        setFont(UiTheme.FONT_BOLD);
                        setForeground(amount.compareTo(BigDecimal.ZERO) < 0
                                ? UiTheme.ACCENT_EXPENSE
                                : UiTheme.ACCENT_INCOME);
                    } else if (!isSelected) {
                        setForeground(UiTheme.TEXT_PRIMARY);
                    }
                }
                return this;
            }
        };
        table.getColumnModel().getColumn(1).setCellRenderer(currencyRenderer);
        table.getColumnModel().getColumn(2).setCellRenderer(currencyRenderer);
        table.getColumnModel().getColumn(3).setCellRenderer(currencyRenderer);

        TableCellRenderer progressRenderer = (tbl, value, isSelected, hasFocus, row, column) -> {
            double percent = value instanceof Double d ? d : 0.0;
            JProgressBar bar = new JProgressBar(0, 100);
            bar.setValue((int) Math.min(100, Math.round(percent)));
            bar.setStringPainted(true);
            bar.setString(String.format("%.1f%%", percent));
            bar.setFont(UiTheme.FONT_BODY);
            if (percent > 100.0) {
                bar.setForeground(UiTheme.ACCENT_EXPENSE);
                bar.setString(String.format("%.1f%% (Over)", percent));
            } else if (percent >= 80.0) {
                bar.setForeground(UiTheme.ACCENT_WARNING);
            } else {
                bar.setForeground(UiTheme.ACCENT_INCOME);
            }
            return bar;
        };
        table.getColumnModel().getColumn(4).setCellRenderer(progressRenderer);
    }

    private void handleSaveBudget() {
        try {
            YearMonth month = ValidationService.parseMonth(formMonthField.getText());
            Object editorItem = categoryCombo.getEditor().getItem();
            String rawCategory = editorItem != null ? editorItem.toString() : String.valueOf(categoryCombo.getSelectedItem());
            String category = ValidationService.requireNonBlank(rawCategory, "Category");
            BigDecimal limit = ValidationService.parsePositiveAmount(limitField.getText(), "Monthly limit");

            budgetDao.upsert(month, category, limit);
            limitField.setText("");

            updatingMonthCombo = true;
            viewMonthCombo.setSelectedItem(month.toString());
            updatingMonthCombo = false;

            onDataChanged.run();
        } catch (IllegalArgumentException ex) {
            UiTheme.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            UiTheme.showError(this, "Database error while saving budget: " + ex.getMessage());
        }
    }

    private void handleDeleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiTheme.showInfo(this, "No Selection", "Please select a budget row to remove.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        String category = String.valueOf(tableModel.getValueAt(modelRow, 0));
        YearMonth month;
        try {
            month = getSelectedViewMonth();
        } catch (IllegalArgumentException ex) {
            UiTheme.showError(this, ex.getMessage());
            return;
        }

        int choice = JOptionPane.showConfirmDialog(
                this,
                String.format("Remove the %s budget for %s?", category, month),
                "Confirm Remove Budget",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            budgetDao.delete(month, category);
            onDataChanged.run();
        } catch (SQLException ex) {
            UiTheme.showError(this, "Database error while removing budget: " + ex.getMessage());
        }
    }

    private YearMonth getSelectedViewMonth() {
        Object item = viewMonthCombo.isEditable()
                ? viewMonthCombo.getEditor().getItem()
                : viewMonthCombo.getSelectedItem();
        String raw = item == null ? YearMonth.now().toString() : item.toString();
        return ValidationService.parseMonth(raw);
    }

    private void loadSelectedMonthBudgets() {
        try {
            YearMonth month = getSelectedViewMonth();
            List<BudgetStatus> statuses = budgetDao.getBudgetStatuses(month);
            tableModel.setRowCount(0);
            for (BudgetStatus status : statuses) {
                tableModel.addRow(new Object[]{
                        status.getCategory(),
                        status.getLimitAmount(),
                        status.getSpentAmount(),
                        status.getRemainingAmount(),
                        status.getUsagePercent()
                });
            }
        } catch (IllegalArgumentException ex) {
            UiTheme.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to load budgets: " + ex.getMessage());
        }
    }

    public final void refreshData() {
        try {
            Object currentSelection = viewMonthCombo.isEditable()
                    ? viewMonthCombo.getEditor().getItem()
                    : viewMonthCombo.getSelectedItem();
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
            viewMonthCombo.setModel(model);
            viewMonthCombo.setSelectedItem(selectedText);
            updatingMonthCombo = false;

            loadSelectedMonthBudgets();
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to refresh budget months: " + ex.getMessage());
        }
    }

    private static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_BOLD);
        label.setForeground(Color.DARK_GRAY);
        return label;
    }
}
