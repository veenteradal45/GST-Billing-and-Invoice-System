package com.gstbilling.ui;

import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.PaymentDao;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.Payment;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Banking & Finance Payment Ledger panel for recording and auditing settlements.
 */
public class PaymentsPanel extends JPanel {
    private final PaymentDao paymentDao = new PaymentDao();
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final Runnable onDataChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> pendingInvoiceCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JTextField amountField = new JTextField();
    private final JComboBox<String> modeCombo =
            new JComboBox<>(new String[]{"NEFT", "RTGS", "IMPS", "UPI", "CHEQUE", "CARD", "CASH"});
    private final JTextField refField = new JTextField();
    private final JTextField remarksField = new JTextField();

    private List<Payment> loadedPayments = new ArrayList<>();
    private List<Invoice> openInvoices = new ArrayList<>();

    public PaymentsPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Banking & Finance Payment Ledger (Table: payments)");
        title.setFont(Theme.FONT_TITLE);
        add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);

        JPanel formCard = Theme.cardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        JLabel formTitle = new JLabel("Record Invoice Settlement");
        formTitle.setFont(Theme.FONT_SUBTITLE);
        formCard.add(formTitle, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(6, 2, 8, 10));
        fields.setOpaque(false);
        fields.add(new JLabel("Open Invoice *:"));
        fields.add(pendingInvoiceCombo);
        fields.add(new JLabel("Payment Date *:"));
        fields.add(dateField);
        fields.add(new JLabel("Amount (Rs.) *:"));
        fields.add(amountField);
        fields.add(new JLabel("Payment Mode *:"));
        fields.add(modeCombo);
        fields.add(new JLabel("UTR / Cheque / Ref No:"));
        fields.add(refField);
        fields.add(new JLabel("Remarks:"));
        fields.add(remarksField);
        formCard.add(fields, BorderLayout.CENTER);

        pendingInvoiceCombo.addActionListener(e -> {
            int idx = pendingInvoiceCombo.getSelectedIndex();
            if (idx >= 0 && idx < openInvoices.size()) {
                amountField.setText(String.format("%.2f", openInvoices.get(idx).getBalanceDue()));
            }
        });

        JPanel formBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        formBtns.setOpaque(false);
        JButton recordBtn = Theme.successButton("Record Payment");
        JButton deleteBtn = Theme.dangerButton("Delete Selected Receipt");
        recordBtn.addActionListener(e -> savePayment());
        deleteBtn.addActionListener(e -> deleteSelected());
        formBtns.add(recordBtn);
        formBtns.add(deleteBtn);
        formCard.add(formBtns, BorderLayout.SOUTH);

        body.add(formCard, BorderLayout.WEST);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        tableModel = new DefaultTableModel(
                new String[]{"Payment ID", "Invoice #", "Client", "Date", "Mode", "Reference No", "Amount (Rs.)", "Remarks"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.rightAlignRenderer());
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        body.add(tableCard, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
        loadPayments();
    }

    public void loadPayments() {
        try {
            loadedPayments = paymentDao.findAll();
            tableModel.setRowCount(0);
            for (Payment p : loadedPayments) {
                tableModel.addRow(new Object[]{
                        p.getPaymentId(),
                        p.getInvoiceNumber(),
                        p.getClientName(),
                        p.getPaymentDate(),
                        p.getPaymentMode(),
                        p.getReferenceNo() != null ? p.getReferenceNo() : "-",
                        String.format("%,.2f", p.getAmount()),
                        p.getRemarks() != null ? p.getRemarks() : ""
                });
            }

            openInvoices.clear();
            pendingInvoiceCombo.removeAllItems();
            for (Invoice inv : invoiceDao.findAll(null, "ALL")) {
                if (!"PAID".equalsIgnoreCase(inv.getPaymentStatus())
                        && !"CANCELLED".equalsIgnoreCase(inv.getPaymentStatus())
                        && inv.getBalanceDue() > 0) {
                    openInvoices.add(inv);
                    pendingInvoiceCombo.addItem(String.format("%s - %s (Bal: Rs. %,.2f)",
                            inv.getInvoiceNumber(), inv.getClientDisplayName(), inv.getBalanceDue()));
                }
            }
            if (openInvoices.isEmpty()) {
                amountField.setText("");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading payments: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void savePayment() {
        int idx = pendingInvoiceCombo.getSelectedIndex();
        if (idx < 0 || idx >= openInvoices.size()) {
            JOptionPane.showMessageDialog(this, "No open unpaid/partial invoice selected.");
            return;
        }
        Invoice target = openInvoices.get(idx);
        double amt;
        try {
            amt = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid numeric payment amount.");
            return;
        }
        if (amt <= 0 || amt > target.getBalanceDue() + 0.01) {
            JOptionPane.showMessageDialog(this, "Amount must be > 0 and <= Balance Due.");
            return;
        }

        Payment p = new Payment();
        p.setInvoiceId(target.getInvoiceId());
        p.setPaymentDate(dateField.getText().trim());
        p.setAmount(amt);
        p.setPaymentMode((String) modeCombo.getSelectedItem());
        p.setReferenceNo(refField.getText().trim());
        p.setRemarks(remarksField.getText().trim());

        try {
            paymentDao.recordPayment(p);
            refField.setText("");
            remarksField.setText("");
            loadPayments();
            if (onDataChanged != null) onDataChanged.run();
            JOptionPane.showMessageDialog(this, "Payment recorded successfully.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to record payment: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedPayments.size()) {
            JOptionPane.showMessageDialog(this, "Select a payment row to delete.");
            return;
        }
        Payment p = loadedPayments.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete payment #" + p.getPaymentId() + " for " + p.getInvoiceNumber() + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            paymentDao.deletePayment(p.getPaymentId(), p.getInvoiceId());
            loadPayments();
            if (onDataChanged != null) onDataChanged.run();
            JOptionPane.showMessageDialog(this, "Payment deleted and invoice balance recalculated.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error deleting payment: " + ex.getMessage());
        }
    }
}
