package com.gstbilling.ui;

import com.gstbilling.dao.ClientDao;
import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.TaxSlabDao;
import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.InvoiceItem;
import com.gstbilling.model.TaxSlab;
import com.gstbilling.service.GstCalculator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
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
 * Interactive GST Invoice Builder supporting dynamic line items,
 * automatic CGST+SGST vs. IGST tax determination, and transactional JDBC persistence.
 */
public class CreateInvoicePanel extends JPanel {
    private final ClientDao clientDao = new ClientDao();
    private final TaxSlabDao taxSlabDao = new TaxSlabDao();
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final CompanyProfileDao companyDao = new CompanyProfileDao();
    private final Runnable onInvoiceCreated;

    private final JComboBox<Client> clientCombo = new JComboBox<>();
    private final JTextField invoiceNoField = new JTextField();
    private final JTextField invoiceDateField = new JTextField(LocalDate.now().toString());
    private final JTextField dueDateField = new JTextField(LocalDate.now().plusDays(15).toString());
    private final JLabel supplyTypeLbl = new JLabel("INTRA_STATE (CGST + SGST)");
    private final JTextField notesField = new JTextField();

    private final JTextField descField = new JTextField();
    private final JComboBox<TaxSlab> slabCombo = new JComboBox<>();
    private final JTextField hsnField = new JTextField();
    private final JTextField qtyField = new JTextField("1");
    private final JTextField unitField = new JTextField("Service");
    private final JTextField priceField = new JTextField("0");
    private final JTextField discountField = new JTextField("0");

    private final DefaultTableModel itemsModel;
    private final JTable itemsTable;
    private final List<InvoiceItem> draftItems = new ArrayList<>();

    private final JLabel subtotalLbl = new JLabel("Rs. 0.00");
    private final JLabel cgstLbl = new JLabel("Rs. 0.00");
    private final JLabel sgstLbl = new JLabel("Rs. 0.00");
    private final JLabel igstLbl = new JLabel("Rs. 0.00");
    private final JLabel grandTotalLbl = new JLabel("Rs. 0.00");

    private CompanyProfile companyProfile;

    public CreateInvoicePanel(Runnable onInvoiceCreated) {
        this.onInvoiceCreated = onInvoiceCreated;
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel title = new JLabel("Create New GST Tax Invoice");
        title.setFont(Theme.FONT_TITLE);
        add(title, BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setOpaque(false);

        // Top Card: Invoice Header
        JPanel headerCard = Theme.cardPanel();
        headerCard.setLayout(new GridLayout(3, 4, 10, 8));
        headerCard.add(new JLabel("Select Client *:"));
        headerCard.add(clientCombo);
        headerCard.add(new JLabel("Invoice Number *:"));
        headerCard.add(invoiceNoField);
        headerCard.add(new JLabel("Invoice Date (YYYY-MM-DD):"));
        headerCard.add(invoiceDateField);
        headerCard.add(new JLabel("Due Date (YYYY-MM-DD):"));
        headerCard.add(dueDateField);
        headerCard.add(new JLabel("GST Supply Rule:"));
        supplyTypeLbl.setFont(Theme.FONT_BOLD);
        supplyTypeLbl.setForeground(Theme.PRIMARY);
        headerCard.add(supplyTypeLbl);
        headerCard.add(new JLabel("Remarks / Notes:"));
        headerCard.add(notesField);
        main.add(headerCard, BorderLayout.NORTH);

        // Center: Add Line Item + Line Items Table
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);

        JPanel addLineCard = Theme.cardPanel();
        addLineCard.setLayout(new BorderLayout(8, 8));
        JLabel lineHdr = new JLabel("Add Invoice Line Item (Select GST Tax Slab)");
        lineHdr.setFont(Theme.FONT_SUBTITLE);
        addLineCard.add(lineHdr, BorderLayout.NORTH);

        JPanel lineGrid = new JPanel(new GridLayout(2, 7, 8, 6));
        lineGrid.setOpaque(false);
        lineGrid.add(new JLabel("Description *"));
        lineGrid.add(new JLabel("Tax Slab *"));
        lineGrid.add(new JLabel("HSN/SAC"));
        lineGrid.add(new JLabel("Qty *"));
        lineGrid.add(new JLabel("Unit"));
        lineGrid.add(new JLabel("Unit Price *"));
        lineGrid.add(new JLabel("Discount (Rs.)"));
        lineGrid.add(descField);
        lineGrid.add(slabCombo);
        lineGrid.add(hsnField);
        lineGrid.add(qtyField);
        lineGrid.add(unitField);
        lineGrid.add(priceField);
        lineGrid.add(discountField);
        addLineCard.add(lineGrid, BorderLayout.CENTER);

        JPanel lineBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        lineBtns.setOpaque(false);
        JButton addItemBtn = Theme.primaryButton("+ Add Line Item");
        JButton removeItemBtn = Theme.dangerButton("Remove Selected Item");
        addItemBtn.addActionListener(e -> addLineItem());
        removeItemBtn.addActionListener(e -> removeSelectedItem());
        lineBtns.add(removeItemBtn);
        lineBtns.add(addItemBtn);
        addLineCard.add(lineBtns, BorderLayout.SOUTH);

        centerPanel.add(addLineCard, BorderLayout.NORTH);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout());
        itemsModel = new DefaultTableModel(
                new String[]{"Description", "HSN/SAC", "Qty", "Rate", "Disc", "Taxable", "GST %", "CGST", "SGST", "IGST", "Line Total"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemsTable = new JTable(itemsModel);
        Theme.styleTable(itemsTable);
        tableCard.add(new JScrollPane(itemsTable), BorderLayout.CENTER);
        centerPanel.add(tableCard, BorderLayout.CENTER);

        main.add(centerPanel, BorderLayout.CENTER);

        // Bottom: Totals + Save Invoice
        JPanel bottomCard = Theme.cardPanel();
        bottomCard.setLayout(new BorderLayout(10, 0));

        JPanel totalsGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        totalsGrid.setOpaque(false);
        totalsGrid.add(makeMetric("Taxable Total", subtotalLbl));
        totalsGrid.add(makeMetric("CGST", cgstLbl));
        totalsGrid.add(makeMetric("SGST", sgstLbl));
        totalsGrid.add(makeMetric("IGST", igstLbl));
        totalsGrid.add(makeMetric("Grand Total", grandTotalLbl));
        bottomCard.add(totalsGrid, BorderLayout.CENTER);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actionBtns.setOpaque(false);
        JButton resetBtn = Theme.secondaryButton("Reset Draft");
        JButton saveBtn = Theme.successButton("Save & Preview Invoice");
        resetBtn.addActionListener(e -> resetDraft());
        saveBtn.addActionListener(e -> saveInvoice());
        actionBtns.add(resetBtn);
        actionBtns.add(saveBtn);
        bottomCard.add(actionBtns, BorderLayout.EAST);

        main.add(bottomCard, BorderLayout.SOUTH);
        add(main, BorderLayout.CENTER);

        clientCombo.addActionListener(e -> recalculateDraft());
        slabCombo.addActionListener(e -> {
            TaxSlab s = (TaxSlab) slabCombo.getSelectedItem();
            if (s != null) {
                hsnField.setText(s.getHsnSacCode());
            }
        });

        refreshLookups();
    }

    private JPanel makeMetric(String label, JLabel value) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 11));
        l.setForeground(Theme.TEXT_MUTED);
        value.setFont(Theme.FONT_SUBTITLE);
        value.setForeground(Theme.TEXT_DARK);
        p.add(l);
        p.add(value);
        return p;
    }

    public void refreshLookups() {
        try {
            companyProfile = companyDao.getProfile();
            invoiceNoField.setText(invoiceDao.generateNextInvoiceNumber());

            Client prevClient = (Client) clientCombo.getSelectedItem();
            clientCombo.removeAllItems();
            for (Client c : clientDao.findAll(null)) {
                clientCombo.addItem(c);
                if (prevClient != null && prevClient.getClientId() == c.getClientId()) {
                    clientCombo.setSelectedItem(c);
                }
            }

            slabCombo.removeAllItems();
            for (TaxSlab s : taxSlabDao.findAll(true)) {
                slabCombo.addItem(s);
            }
            TaxSlab first = (TaxSlab) slabCombo.getSelectedItem();
            if (first != null) {
                hsnField.setText(first.getHsnSacCode());
            }
            recalculateDraft();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading invoice lookups: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean isCurrentSupplyIntraState() {
        Client c = (Client) clientCombo.getSelectedItem();
        String sellerState = companyProfile != null ? companyProfile.getStateCode() : "27";
        String clientState = c != null ? c.getStateCode() : sellerState;
        return GstCalculator.isIntraState(sellerState, clientState);
    }

    private void addLineItem() {
        String desc = descField.getText().trim();
        TaxSlab slab = (TaxSlab) slabCombo.getSelectedItem();
        if (desc.isEmpty() || slab == null) {
            JOptionPane.showMessageDialog(this, "Enter item description and select a tax slab.");
            return;
        }
        double qty, price, discount;
        try {
            qty = Double.parseDouble(qtyField.getText().trim());
            price = Double.parseDouble(priceField.getText().trim());
            discount = Double.parseDouble(discountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity, Unit Price, and Discount must be valid numbers.");
            return;
        }
        if (qty <= 0 || price < 0 || discount < 0) {
            JOptionPane.showMessageDialog(this, "Quantity must be > 0, and Price/Discount must be >= 0.");
            return;
        }

        InvoiceItem item = new InvoiceItem();
        item.setItemDescription(desc);
        item.setHsnSacCode(hsnField.getText().trim().isEmpty() ? slab.getHsnSacCode() : hsnField.getText().trim());
        item.setQuantity(qty);
        item.setUnit(unitField.getText().trim().isEmpty() ? "Nos" : unitField.getText().trim());
        item.setUnitPrice(price);
        item.setDiscountAmount(discount);
        item.setSlabId(slab.getSlabId());
        item.setGstRate(slab.getGstRate());

        GstCalculator.computeLineItem(item, slab, isCurrentSupplyIntraState());
        draftItems.add(item);

        descField.setText("");
        qtyField.setText("1");
        priceField.setText("0");
        discountField.setText("0");
        recalculateDraft();
    }

    private void removeSelectedItem() {
        int row = itemsTable.getSelectedRow();
        if (row >= 0 && row < draftItems.size()) {
            draftItems.remove(row);
            recalculateDraft();
        }
    }

    private void recalculateDraft() {
        boolean intra = isCurrentSupplyIntraState();
        Client c = (Client) clientCombo.getSelectedItem();
        String pos = c != null ? (c.getStateCode() + "-" + c.getStateName()) : "";
        supplyTypeLbl.setText(intra
                ? "INTRA_STATE (CGST + SGST) | " + pos
                : "INTER_STATE (IGST) | " + pos);

        // Recompute each item in case client state changed after items were added
        List<TaxSlab> allSlabs = new ArrayList<>();
        for (int i = 0; i < slabCombo.getItemCount(); i++) {
            allSlabs.add(slabCombo.getItemAt(i));
        }

        Invoice temp = new Invoice();
        for (InvoiceItem item : draftItems) {
            TaxSlab matched = null;
            for (TaxSlab s : allSlabs) {
                if (s.getSlabId() == item.getSlabId()) {
                    matched = s;
                    break;
                }
            }
            if (matched != null) {
                GstCalculator.computeLineItem(item, matched, intra);
            }
            temp.getItems().add(item);
        }
        GstCalculator.computeInvoiceTotals(temp, intra);

        itemsModel.setRowCount(0);
        for (InvoiceItem item : draftItems) {
            itemsModel.addRow(new Object[]{
                    item.getItemDescription(),
                    item.getHsnSacCode(),
                    String.format("%.2f %s", item.getQuantity(), item.getUnit()),
                    String.format("%,.2f", item.getUnitPrice()),
                    String.format("%,.2f", item.getDiscountAmount()),
                    String.format("%,.2f", item.getTaxableValue()),
                    String.format("%.1f%%", item.getGstRate()),
                    String.format("%,.2f", item.getCgstAmount()),
                    String.format("%,.2f", item.getSgstAmount()),
                    String.format("%,.2f", item.getIgstAmount()),
                    String.format("%,.2f", item.getLineTotal())
            });
        }

        subtotalLbl.setText(GstCalculator.formatCurrency(temp.getTaxableAmount()));
        cgstLbl.setText(GstCalculator.formatCurrency(temp.getTotalCgst()));
        sgstLbl.setText(GstCalculator.formatCurrency(temp.getTotalSgst()));
        igstLbl.setText(GstCalculator.formatCurrency(temp.getTotalIgst()));
        grandTotalLbl.setText(GstCalculator.formatCurrency(temp.getGrandTotal()));
    }

    private void saveInvoice() {
        Client client = (Client) clientCombo.getSelectedItem();
        if (client == null) {
            JOptionPane.showMessageDialog(this, "Please create/select a client first.");
            return;
        }
        if (draftItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one line item before saving the invoice.");
            return;
        }
        String invNo = invoiceNoField.getText().trim();
        String invDate = invoiceDateField.getText().trim();
        String dueDate = dueDateField.getText().trim();
        if (invNo.isEmpty() || invDate.isEmpty() || dueDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Invoice Number, Invoice Date, and Due Date are required.");
            return;
        }

        boolean intra = isCurrentSupplyIntraState();
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(invNo);
        invoice.setClientId(client.getClientId());
        invoice.setInvoiceDate(invDate);
        invoice.setDueDate(dueDate);
        invoice.setPlaceOfSupply(client.getStateCode() + "-" + client.getStateName());
        invoice.setNotes(notesField.getText().trim());
        invoice.setPaidAmount(0.0);
        invoice.setPaymentStatus("UNPAID");
        invoice.getItems().addAll(draftItems);
        GstCalculator.computeInvoiceTotals(invoice, intra);

        try {
            int newId = invoiceDao.createInvoice(invoice);
            Invoice saved = invoiceDao.findByIdWithItems(newId);
            JOptionPane.showMessageDialog(this, "Invoice " + invNo + " saved successfully!");
            resetDraft();
            if (onInvoiceCreated != null) {
                onInvoiceCreated.run();
            }
            if (saved != null && companyProfile != null) {
                new InvoicePreviewDialog(SwingUtilities.getWindowAncestor(this), companyProfile, client, saved)
                        .setVisible(true);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving invoice: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetDraft() {
        draftItems.clear();
        notesField.setText("");
        invoiceDateField.setText(LocalDate.now().toString());
        dueDateField.setText(LocalDate.now().plusDays(15).toString());
        refreshLookups();
    }
}
