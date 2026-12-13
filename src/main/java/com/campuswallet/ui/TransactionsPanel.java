package com.campuswallet.ui;

import com.campuswallet.dao.TransactionDao;
import com.campuswallet.model.Transaction;
import com.campuswallet.model.TransactionType;
import com.campuswallet.service.ValidationService;

import javax.swing.BorderFactory;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Panel for adding, filtering, sorting, deleting, and exporting transactions.
 */
public class TransactionsPanel extends JPanel {
    private static final String FILTER_ALL = "All";
    private static final String FILTER_INCOME = "Income";
    private static final String FILTER_EXPENSE = "Expense";

    private final TransactionDao transactionDao;
    private final Runnable onDataChanged;

    private final JTextField dateField = new JTextField(10);
    private final JComboBox<TransactionType> typeCombo = new JComboBox<>(TransactionType.values());
    private final JComboBox<String> categoryCombo = new JComboBox<>();
    private final JTextField descriptionField = new JTextField(18);
    private final JTextField amountField = new JTextField(10);

    private final JComboBox<String> filterCombo = new JComboBox<>(
            new String[]{FILTER_ALL, FILTER_INCOME, FILTER_EXPENSE}
    );

    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Transaction> currentTransactions = new ArrayList<>();

    public TransactionsPanel(TransactionDao transactionDao, Runnable onDataChanged) {
        this.transactionDao = transactionDao;
        this.onDataChanged = onDataChanged;

        setLayout(new BorderLayout(0, 12));
        setBackground(UiTheme.BG_WINDOW);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));

        tableModel = new DefaultTableModel(
                new Object[]{"ID", "Date", "Type", "Category", "Description", "Amount"}, 0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int columnIndex) {
                return switch (columnIndex) {
                    case 0 -> Long.class;
                    case 1 -> LocalDate.class;
                    case 5 -> BigDecimal.class;
                    default -> String.class;
                };
            }
        };

        table = new JTable(tableModel);
        UiTheme.styleTable(table);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowSorter(new TableRowSorter<>(tableModel));
        configureColumnRenderers();

        add(buildEntryFormCard(), BorderLayout.NORTH);
        add(buildTableCard(), BorderLayout.CENTER);

        resetForm();
        refreshData();
    }

    private JPanel buildEntryFormCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JLabel title = new JLabel("Add Transaction");
        title.setFont(UiTheme.FONT_SECTION);
        title.setForeground(UiTheme.TEXT_PRIMARY);
        card.add(title, BorderLayout.NORTH);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 6, 4, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        dateField.setFont(UiTheme.FONT_BODY);
        typeCombo.setFont(UiTheme.FONT_BODY);
        categoryCombo.setFont(UiTheme.FONT_BODY);
        categoryCombo.setEditable(true);
        descriptionField.setFont(UiTheme.FONT_BODY);
        amountField.setFont(UiTheme.FONT_BODY);

        typeCombo.setSelectedItem(TransactionType.EXPENSE);
        updateCategorySuggestions();
        typeCombo.addActionListener(e -> updateCategorySuggestions());

        // Row 0: Labels
        gbc.gridy = 0;
        gbc.weightx = 0.15;
        gbc.gridx = 0;
        form.add(createFieldLabel("Date (YYYY-MM-DD)"), gbc);
        gbc.gridx = 1;
        form.add(createFieldLabel("Type"), gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.2;
        form.add(createFieldLabel("Category"), gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.35;
        form.add(createFieldLabel("Description"), gbc);
        gbc.gridx = 4;
        gbc.weightx = 0.15;
        form.add(createFieldLabel("Amount"), gbc);

        // Row 1: Inputs
        gbc.gridy = 1;
        gbc.weightx = 0.15;
        gbc.gridx = 0;
        form.add(dateField, gbc);
        gbc.gridx = 1;
        form.add(typeCombo, gbc);
        gbc.gridx = 2;
        gbc.weightx = 0.2;
        form.add(categoryCombo, gbc);
        gbc.gridx = 3;
        gbc.weightx = 0.35;
        form.add(descriptionField, gbc);
        gbc.gridx = 4;
        gbc.weightx = 0.15;
        form.add(amountField, gbc);

        // Buttons row
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton clearButton = UiTheme.createSecondaryButton("Clear");
        clearButton.addActionListener(e -> resetForm());

        JButton addButton = UiTheme.createPrimaryButton("Add Transaction");
        addButton.addActionListener(e -> handleAddTransaction());

        actions.add(clearButton);
        actions.add(addButton);

        card.add(form, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildTableCard() {
        JPanel card = UiTheme.createCardPanel();
        card.setLayout(new BorderLayout(0, 10));

        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);

        JPanel leftControls = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        leftControls.setOpaque(false);
        JLabel tableTitle = new JLabel("Transactions");
        tableTitle.setFont(UiTheme.FONT_SECTION);
        tableTitle.setForeground(UiTheme.TEXT_PRIMARY);
        leftControls.add(tableTitle);

        leftControls.add(new JLabel("   Filter:"));
        filterCombo.setFont(UiTheme.FONT_BODY);
        filterCombo.addActionListener(e -> refreshData());
        leftControls.add(filterCombo);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        rightControls.setOpaque(false);

        JButton exportButton = UiTheme.createSecondaryButton("Export CSV");
        exportButton.addActionListener(e -> exportCurrentView());

        JButton deleteButton = UiTheme.createDangerButton("Delete Selected");
        deleteButton.addActionListener(e -> handleDeleteSelected());

        rightControls.add(exportButton);
        rightControls.add(deleteButton);

        toolbar.add(leftControls, BorderLayout.WEST);
        toolbar.add(rightControls, BorderLayout.EAST);

        card.add(toolbar, BorderLayout.NORTH);
        card.add(new JScrollPane(table), BorderLayout.CENTER);
        return card;
    }

    private void configureColumnRenderers() {
        table.getColumnModel().getColumn(0).setPreferredWidth(55);
        table.getColumnModel().getColumn(0).setMaxWidth(80);
        table.getColumnModel().getColumn(1).setPreferredWidth(105);
        table.getColumnModel().getColumn(2).setPreferredWidth(90);
        table.getColumnModel().getColumn(3).setPreferredWidth(130);
        table.getColumnModel().getColumn(4).setPreferredWidth(260);
        table.getColumnModel().getColumn(5).setPreferredWidth(115);

        DefaultTableCellRenderer idRenderer = new DefaultTableCellRenderer();
        idRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        table.getColumnModel().getColumn(0).setCellRenderer(idRenderer);

        DefaultTableCellRenderer typeRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.CENTER);
                setFont(UiTheme.FONT_BOLD);
                if (!isSelected && value != null) {
                    boolean isIncome = TransactionType.INCOME.getDisplayName().equals(value.toString());
                    setForeground(isIncome ? UiTheme.ACCENT_INCOME : UiTheme.ACCENT_EXPENSE);
                }
                return this;
            }
        };
        table.getColumnModel().getColumn(2).setCellRenderer(typeRenderer);

        DefaultTableCellRenderer amountRenderer = new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(
                    JTable tbl, Object value, boolean isSelected, boolean hasFocus, int row, int column) {
                super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                setHorizontalAlignment(SwingConstants.RIGHT);
                setFont(UiTheme.FONT_BOLD);
                if (value instanceof BigDecimal amount) {
                    setText(UiTheme.formatCurrency(amount));
                }
                if (!isSelected) {
                    int modelRow = tbl.convertRowIndexToModel(row);
                    Object typeValue = tableModel.getValueAt(modelRow, 2);
                    boolean isIncome = TransactionType.INCOME.getDisplayName().equals(String.valueOf(typeValue));
                    setForeground(isIncome ? UiTheme.ACCENT_INCOME : UiTheme.ACCENT_EXPENSE);
                }
                return this;
            }
        };
        table.getColumnModel().getColumn(5).setCellRenderer(amountRenderer);
    }

    private void updateCategorySuggestions() {
        TransactionType selectedType = (TransactionType) typeCombo.getSelectedItem();
        String[] suggestions = selectedType == TransactionType.INCOME
                ? UiTheme.INCOME_CATEGORIES
                : UiTheme.EXPENSE_CATEGORIES;
        categoryCombo.setModel(new DefaultComboBoxModel<>(suggestions));
        categoryCombo.setSelectedIndex(0);
    }

    private void resetForm() {
        dateField.setText(LocalDate.now().toString());
        typeCombo.setSelectedItem(TransactionType.EXPENSE);
        updateCategorySuggestions();
        descriptionField.setText("");
        amountField.setText("");
    }

    private void handleAddTransaction() {
        try {
            LocalDate date = ValidationService.parseDate(dateField.getText());
            TransactionType type = (TransactionType) typeCombo.getSelectedItem();
            Object editorItem = categoryCombo.getEditor().getItem();
            String rawCategory = editorItem != null ? editorItem.toString() : String.valueOf(categoryCombo.getSelectedItem());
            String category = ValidationService.requireNonBlank(rawCategory, "Category");
            String description = descriptionField.getText() == null ? "" : descriptionField.getText().trim();
            BigDecimal amount = ValidationService.parsePositiveAmount(amountField.getText(), "Amount");

            Transaction tx = new Transaction(date, type, category, description, amount);
            transactionDao.insert(tx);

            descriptionField.setText("");
            amountField.setText("");
            onDataChanged.run();
        } catch (IllegalArgumentException ex) {
            UiTheme.showError(this, ex.getMessage());
        } catch (SQLException ex) {
            UiTheme.showError(this, "Database error while saving transaction: " + ex.getMessage());
        }
    }

    private void handleDeleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            UiTheme.showInfo(this, "No Selection", "Please select a transaction row to delete.");
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        long id = (Long) tableModel.getValueAt(modelRow, 0);
        LocalDate date = (LocalDate) tableModel.getValueAt(modelRow, 1);
        String type = String.valueOf(tableModel.getValueAt(modelRow, 2));
        String category = String.valueOf(tableModel.getValueAt(modelRow, 3));
        BigDecimal amount = (BigDecimal) tableModel.getValueAt(modelRow, 5);

        int choice = JOptionPane.showConfirmDialog(
                this,
                String.format("Delete this transaction?%n%nID: %d%nDate: %s%nType: %s%nCategory: %s%nAmount: %s",
                        id, date, type, category, UiTheme.formatCurrency(amount)),
                "Confirm Delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            transactionDao.deleteById(id);
            onDataChanged.run();
        } catch (SQLException ex) {
            UiTheme.showError(this, "Database error while deleting transaction: " + ex.getMessage());
        }
    }

    public void exportCurrentView() {
        String suffix = switch (String.valueOf(filterCombo.getSelectedItem())) {
            case FILTER_INCOME -> "income";
            case FILTER_EXPENSE -> "expenses";
            default -> "all";
        };
        String defaultName = "campus_wallet_" + suffix + "_" + LocalDate.now() + ".csv";
        UiTheme.exportTransactionsWithChooser(this, currentTransactions, defaultName);
    }

    public final void refreshData() {
        TransactionType filter = switch (String.valueOf(filterCombo.getSelectedItem())) {
            case FILTER_INCOME -> TransactionType.INCOME;
            case FILTER_EXPENSE -> TransactionType.EXPENSE;
            default -> null;
        };

        try {
            currentTransactions = transactionDao.findAll(filter);
            tableModel.setRowCount(0);
            for (Transaction tx : currentTransactions) {
                tableModel.addRow(new Object[]{
                        tx.getId(),
                        tx.getDate(),
                        tx.getType().getDisplayName(),
                        tx.getCategory(),
                        tx.getDescription(),
                        tx.getAmount()
                });
            }
        } catch (SQLException ex) {
            UiTheme.showError(this, "Failed to load transactions: " + ex.getMessage());
        }
    }

    private static JLabel createFieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(UiTheme.FONT_BOLD);
        label.setForeground(Color.DARK_GRAY);
        return label;
    }
}
