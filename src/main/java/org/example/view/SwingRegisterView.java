package org.example.view;

import org.example.controller.Register;
import org.example.model.Item;
import org.example.model.PriceBook;

import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.TableCellRenderer;
import javax.swing.table.TableCellEditor;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EventObject;
import java.util.List;
import java.util.Map;

public class SwingRegisterView extends JFrame {
    private final Register register;
    private final PriceBook priceBook = new PriceBook();

    private final JTable table;
    private final BasketTableModel tableModel;
    private final JLabel totalLabel;
    private final JTextField amountPaidField;
    private final JTextField itemCodeField; // item code input above the table
    private final JLabel changeLabel;       // Change is always shown; defaults to $0.00

    private static long lastEventTime = 0;
    private static StringBuilder buffer = new StringBuilder();
    private static final int SCAN_THRESHOLD = 30; // ms between chars (tweak this)
    private static final int MIN_BARCODE_LENGTH = 2;

    public SwingRegisterView() {
        // Create the register controller
        register = new Register();
        register.start();

        // Initialize the table and related components
        this.tableModel = new BasketTableModel();
        this.table = new JTable(tableModel);

        // Top input panel: "Item code" + text field
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 8));
        top.add(new JLabel("Item code"));
        itemCodeField = new JTextField(20);
        top.add(itemCodeField);

        // Install global listener for the Item Code TextField that can detect whether input is scanned or manually entered
        Toolkit.getDefaultToolkit().addAWTEventListener(event -> {
            if (event instanceof KeyEvent keyEvent
                    && keyEvent.getID() == KeyEvent.KEY_TYPED) {

                long now = System.currentTimeMillis();
                long diff = now - lastEventTime;
                lastEventTime = now;

                // Append char
                buffer.append(keyEvent.getKeyChar());

                // If Enter is pressed → decide if scan or manual
                if (keyEvent.getKeyChar() == '\n' || keyEvent.getKeyChar() == '\r') {
                    String input = buffer.toString().trim();
                    buffer.setLength(0);

                    if (!input.isEmpty()) {
                        if (diff < SCAN_THRESHOLD && input.length() >= MIN_BARCODE_LENGTH) {
                            register.addItemToBasket(input, "SCANNED");
                        } else {
                            register.addItemToBasket(input, "MANUAL");
                        }
                        itemCodeField.setText("");
                        refresh();
                    }
                }
            }
        }, AWTEvent.KEY_EVENT_MASK);

        // Button for submitting a manually added item code
        JButton addItemButton = new JButton("Add Item");
        addItemButton.addActionListener(e -> addByCode(itemCodeField.getText(), "MANUAL"));
        top.add(addItemButton);

        // Set preferred column widths
        table.setRowHeight(28);
        table.getColumnModel().getColumn(0).setPreferredWidth(80);   // Item No.
        table.getColumnModel().getColumn(1).setPreferredWidth(300);  // Description
        table.getColumnModel().getColumn(2).setPreferredWidth(90);   // Quantity
        table.getColumnModel().getColumn(3).setPreferredWidth(90);   // Price
        table.getColumnModel().getColumn(4).setPreferredWidth(110);  // Line Total
        table.getColumnModel().getColumn(5).setPreferredWidth(90);   // Void button

        // Install a button renderer/editor for the "Void" column
        table.getColumnModel().getColumn(5).setCellRenderer(new ButtonRenderer());
        table.getColumnModel().getColumn(5).setCellEditor(new ButtonEditor(new JCheckBox(), this::voidRow));

        JScrollPane scrollPane = new JScrollPane(table);

        // Bottom panel: separate lines for Total, Amount Paid, and Change
        JPanel bottom = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.gridx = 0; gbc.gridy = 0; gbc.anchor = GridBagConstraints.LINE_START;

        totalLabel = new JLabel("Total: $0.00");
        totalLabel.setFont(totalLabel.getFont().deriveFont(Font.BOLD, 16f));
        bottom.add(totalLabel, gbc);

        gbc.gridy++;
        JLabel paidLabel = new JLabel("Amount Paid:");
        bottom.add(paidLabel, gbc);

        gbc.gridx = 1;
        amountPaidField = new JTextField(12);
        bottom.add(amountPaidField, gbc);

        // Add "Finalize" button next to Amount Paid field
        gbc.gridx = 2;
        JButton finalizePaidBtn = new JButton("Finalize");
        finalizePaidBtn.addActionListener(e -> finalizePayment());
        bottom.add(finalizePaidBtn, gbc);

        gbc.gridx = 0; gbc.gridy++;
        gbc.gridwidth = 3;
        changeLabel = new JLabel("Change: $0.00");
        changeLabel.setFont(changeLabel.getFont().deriveFont(Font.BOLD));
        bottom.add(changeLabel, gbc);
        gbc.gridwidth = 1;

        // Frame layout
        setLayout(new BorderLayout(8, 8));
        add(top, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        setSize(900, 550);
        setLocationRelativeTo(null);

        // Initial refresh
        refresh();
        SwingUtilities.invokeLater(() -> setVisible(true));
    }

    private void finalizePayment() {
        String amountPaidFieldText = amountPaidField.getText().trim();
        if (amountPaidFieldText.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter Amount Paid before finalizing.",
                    "Missing Amount", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            BigDecimal paid = new BigDecimal(amountPaidFieldText);
            BigDecimal total = register.getRunningTotal();

            // Check if paid amount is valid
            if (paid.compareTo(total) == -1) {
                JOptionPane.showMessageDialog(this, "Amount Paid is less than Total.",
                        "Invalid Amount", JOptionPane.WARNING_MESSAGE);
                register.printError("Invalid Amount (not enough money paid).");
                return;
            }
            BigDecimal change = paid.subtract(total);
            changeLabel.setText("Change: $" + change);
            register.finalizeTransaction(paid, change);
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Please enter a valid amount (e.g., 12.34).",
                    "Invalid Amount", JOptionPane.WARNING_MESSAGE);
            register.printError("Invalid Amount (invalid number format).");
            changeLabel.setText("Change: $0.00");
        }

    }

    private void addByCode(String code, String inputType) {
        String barcode = code == null ? "" : code.trim();
        if (barcode.isEmpty()) return;
        Item item =  register.addItemToBasket(barcode, inputType);
        if (item == null) {
            JOptionPane.showMessageDialog(this, "Unknown barcode: " + barcode,
                    "Not Found", JOptionPane.WARNING_MESSAGE);
            itemCodeField.selectAll();
            itemCodeField.requestFocusInWindow();
            return;
        }
        itemCodeField.setText("");
        refresh();
    }

    private void voidRow(int modelRow) {
        // modelRow refers to table model index
        BasketRow row = tableModel.rows.get(modelRow);
        String barcode = row.barcode;
        register.removeOneFromBasket(barcode);
        refresh();
    }

    private void refresh() {
        tableModel.rebuildRows();
        totalLabel.setText("Total: $" + register.getRunningTotal());
        // Do NOT auto-update change here; user must click Finalize to recalc change.
    }

    // Row data used by table model
    private class BasketRow {
        int itemNo;         // 1..n
        String barcode;     // key
        String description;
        int quantity;
        BigDecimal price;   // unit price
        BigDecimal total;   // line total = price * quantity
    }

    private class BasketTableModel extends AbstractTableModel {
        final String[] cols = {"Item No.", "Item Description", "Quantity", "Price", "Total", "Void"};
        List<BasketRow> rows = new ArrayList<>();

        void rebuildRows() {
            // Use LinkedHashMap to preserve iteration order created here
            Map<String, Integer> q = register.getBasketQuantities();
            List<BasketRow> newRows = new ArrayList<>();
            int idx = 1;
            for (Map.Entry<String, Integer> e : q.entrySet()) {
                Item item = priceBook.findByBarcode(e.getKey());
                if (item == null) continue;
                BasketRow r = new BasketRow();
                r.itemNo = idx++;
                r.barcode = item.getBarcode();
                r.description = item.getDescription();
                r.quantity = e.getValue();
                r.price = item.getPrice();
                r.total = item.getPrice().multiply(BigDecimal.valueOf(r.quantity));
                newRows.add(r);
            }
            this.rows = newRows;
            fireTableDataChanged();
        }

        @Override public int getRowCount() { return rows.size(); }
        @Override public int getColumnCount() { return cols.length; }
        @Override public String getColumnName(int column) { return cols[column]; }
        @Override public boolean isCellEditable(int rowIndex, int columnIndex) {
            // Only the "Void" button column is editable (to trigger editor)
            return columnIndex == 5;
        }

        @Override
        public Object getValueAt(int rowIndex, int columnIndex) {
            BasketRow r = rows.get(rowIndex);
            switch (columnIndex) {
                case 0: return r.itemNo;
                case 1: return r.description;
                case 2: return r.quantity;
                case 3: return "$" + r.price;
                case 4: return "$" + r.total;
                case 5: return "Void";
                default: return "";
            }
        }
    }

    // Renderer to display a button in a table cell
    private static class ButtonRenderer extends JButton implements TableCellRenderer {
        ButtonRenderer() {
            setOpaque(true);
        }
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value,
                                                       boolean isSelected, boolean hasFocus, int row, int column) {
            setText(value == null ? "Void" : value.toString());
            return this;
        }
    }

    // Editor to handle button clicks in a table cell
    private static class ButtonEditor extends AbstractCellEditor implements TableCellEditor {
        private final JButton button = new JButton();
        private final JCheckBox checkBox; // not used, but kept to match signature/construction
        private final java.util.function.IntConsumer onClick; // row consumer
        private JTable table;

        ButtonEditor(JCheckBox checkBox, java.util.function.IntConsumer onClick) {
            this.checkBox = checkBox;
            this.onClick = onClick;
            button.addActionListener(e -> {
                if (table != null) {
                    int row = table.convertRowIndexToModel(table.getEditingRow());
                    onClick.accept(row);
                }
                fireEditingStopped();
            });
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value, boolean isSelected, int row, int column) {
            this.table = table;
            button.setText(value == null ? "Void" : value.toString());
            return button;
        }

        @Override
        public Object getCellEditorValue() {
            return button.getText();
        }

        @Override
        public boolean isCellEditable(EventObject e) {
            return true;
        }
    }
}