package com.gstbilling.ui;

import com.gstbilling.dao.ClientDao;
import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.PaymentDao;
import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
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
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Invoices register supporting search, status filtering, Tax Invoice preview/print,
 * payment recording, status cancellation, and deletion.
 */
public class InvoicesPanel extends JPanel {
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final ClientDao clientDao = new ClientDao();
    private final CompanyProfileDao companyDao = new CompanyProfileDao();
    private final PaymentDao paymentDao = new PaymentDao();
    private final Runnable onDataChanged;

    private final JTextField searchField = new JTextField(16);
    private final JComboBox<String> statusFilterCombo =
            new JComboBox<>(new String[]{"ALL", "UNPAID", "PARTIAL", "PAID", "CANCELLED"});
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Invoice> loadedInvoices = new ArrayList<>();

    public InvoicesPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Invoices Register (Table: invoices)");
        title.setFont(Theme.FONT_TITLE);
        header.add(title, BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Search:"));
        filters.add(searchField);
        filters.add(new JLabel("Status:"));
        filters.add(statusFilterCombo);
        JButton filterBtn = Theme.secondaryButton("Apply");
        filterBtn.addActionListener(e -> loadInvoices());
        filters.add(filterBtn);
        header.add(filters, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableModel = new DefaultTableModel(
                new String[]{"ID", "Invoice #", "Client", "Date", "Due Date", "Supply", "Taxable", "CGST", "SGST", "IGST", "Grand Total", "Paid", "Balance", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(42);
        for (int col = 6; col <= 12; col++) {
            table.getColumnModel().getColumn(col).setCellRenderer(Theme.rightAlignRenderer());
        }
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton previewBtn = Theme.primaryButton("View / Print Tax Invoice");
        JButton payBtn = Theme.successButton("Record Payment");
        JButton cancelBtn = Theme.secondaryButton("Mark Cancelled");
        JButton deleteBtn = Theme.dangerButton("Delete Invoice");

        previewBtn.addActionListener(e -> previewSelected());
        payBtn.addActionListener(e -> recordPaymentForSelected());
        cancelBtn.addActionListener(e -> cancelSelected());
        deleteBtn.addActionListener(e -> deleteSelected());

        actions.add(previewBtn);
        actions.add(payBtn);
        actions.add(cancelBtn);
        actions.add(deleteBtn);
        tableCard.add(actions, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);
        loadInvoices();
    }

    public void loadInvoices() {
        try {
            loadedInvoices = invoiceDao.findAll(searchField.getText(), (String) statusFilterCombo.getSelectedItem());
            tableModel.setRowCount(0);
            for (Invoice inv : loadedInvoices) {
                tableModel.addRow(new Object[]{
                        inv.getInvoiceId(),
                        inv.getInvoiceNumber(),
                        inv.getClientDisplayName(),
                        inv.getInvoiceDate(),
                        inv.getDueDate(),
                        inv.getSupplyType(),
                        String.format("%,.2f", inv.getTaxableAmount()),
                        String.format("%,.2f", inv.getTotalCgst()),
                        String.format("%,.2f", inv.getTotalSgst()),
                        String.format("%,.2f", inv.getTotalIgst()),
                        String.format("%,.2f", inv.getGrandTotal()),
                        String.format("%,.2f", inv.getPaidAmount()),
                        String.format("%,.2f", inv.getBalanceDue()),
                        inv.getPaymentStatus()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading invoices: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Invoice getSelectedInvoice() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedInvoices.size()) {
            JOptionPane.showMessageDialog(this, "Please select an invoice row first.");
            return null;
        }
        return loadedInvoices.get(row);
    }

    private void previewSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        try {
            Invoice full = invoiceDao.findByIdWithItems(sel.getInvoiceId());
            Client client = clientDao.findById(sel.getClientId());
            CompanyProfile company = companyDao.getProfile();
            new InvoicePreviewDialog(SwingUtilities.getWindowAncestor(this), company, client, full).setVisible(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to open invoice preview: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void recordPaymentForSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        if ("CANCELLED".equalsIgnoreCase(sel.getPaymentStatus())) {
            JOptionPane.showMessageDialog(this, "Cannot record payment for a cancelled invoice.");
            return;
        }
        double balance = sel.getBalanceDue();
        if (balance <= 0.0) {
            JOptionPane.showMessageDialog(this, "This invoice is already fully PAID.");
            return;
        }

        JTextField dateField = new JTextField(LocalDate.now().toString());
        JTextField amountField = new JTextField(String.format("%.2f", balance));
        JComboBox<String> modeCombo = new JComboBox<>(new String[]{"NEFT", "RTGS", "IMPS", "UPI", "CHEQUE", "CARD", "CASH"});
        JTextField refField = new JTextField();
        JTextField remarksField = new JTextField("Settlement for " + sel.getInvoiceNumber());

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("Payment Date (YYYY-MM-DD):"));
        form.add(dateField);
        form.add(new JLabel("Amount (Balance Rs. " + String.format("%,.2f", balance) + "):"));
        form.add(amountField);
        form.add(new JLabel("Payment Mode:"));
        form.add(modeCombo);
        form.add(new JLabel("UTR / Reference No:"));
        form.add(refField);
        form.add(new JLabel("Remarks:"));
        form.add(remarksField);

        int res = JOptionPane.showConfirmDialog(this, form,
                "Record Payment - " + sel.getInvoiceNumber(), JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        double amt;
        try {
            amt = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid payment amount.");
            return;
        }
        if (amt <= 0 || amt > balance + 0.01) {
            JOptionPane.showMessageDialog(this, "Amount must be > 0 and <= Balance Due.");
            return;
        }

        Payment p = new Payment();
        p.setInvoiceId(sel.getInvoiceId());
        p.setPaymentDate(dateField.getText().trim());
        p.setAmount(amt);
        p.setPaymentMode((String) modeCombo.getSelectedItem());
        p.setReferenceNo(refField.getText().trim());
        p.setRemarks(remarksField.getText().trim());

        try {
            paymentDao.recordPayment(p);
            loadInvoices();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Payment recorded and invoice status updated.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to record payment: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Mark invoice " + sel.getInvoiceNumber() + " as CANCELLED?",
                "Confirm Cancel", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            invoiceDao.updateStatus(sel.getInvoiceId(), "CANCELLED");
            loadInvoices();
            if (onDataChanged != null) onDataChanged.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cancelling invoice: " + ex.getMessage());
        }
    }

    private void deleteSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Permanently delete invoice " + sel.getInvoiceNumber() + " and its line items/payments?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            invoiceDao.deleteInvoice(sel.getInvoiceId());
            loadInvoices();
            if (onDataChanged != null) onDataChanged.run();
            JOptionPane.showMessageDialog(this, "Invoice deleted.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error deleting invoice: " + ex.getMessage());
        }
    }
}
