package com.gstbilling.ui;

import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.Invoice;
import com.gstbilling.service.GstCalculator;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Consumer;

/**
 * Overview dashboard showing financial KPIs, seller GSTIN info, and recent invoices.
 */
public class DashboardPanel extends JPanel {
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final CompanyProfileDao companyDao = new CompanyProfileDao();
    private final Consumer<String> navigator;

    private final JLabel totalBilledLbl = new JLabel("Rs. 0.00");
    private final JLabel totalGstLbl = new JLabel("Rs. 0.00");
    private final JLabel paidLbl = new JLabel("Rs. 0.00");
    private final JLabel pendingLbl = new JLabel("Rs. 0.00");
    private final JLabel sellerBannerLbl = new JLabel("Loading seller profile...");
    private final DefaultTableModel recentModel;

    public DashboardPanel(Consumer<String> navigator) {
        this.navigator = navigator;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setOpaque(false);
        JLabel title = new JLabel("Banking & Finance GST Overview");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_DARK);
        sellerBannerLbl.setFont(Theme.FONT_BODY);
        sellerBannerLbl.setForeground(Theme.TEXT_MUTED);
        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 2));
        titleStack.setOpaque(false);
        titleStack.add(title);
        titleStack.add(sellerBannerLbl);

        JPanel quickBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        quickBtns.setOpaque(false);
        JButton newInvBtn = Theme.primaryButton("+ New GST Invoice");
        JButton addClientBtn = Theme.secondaryButton("Manage Clients");
        JButton refreshBtn = Theme.secondaryButton("Refresh");
        newInvBtn.addActionListener(e -> navigator.accept("NEW_INVOICE"));
        addClientBtn.addActionListener(e -> navigator.accept("CLIENTS"));
        refreshBtn.addActionListener(e -> refreshData());
        quickBtns.add(addClientBtn);
        quickBtns.add(newInvBtn);
        quickBtns.add(refreshBtn);

        topBar.add(titleStack, BorderLayout.WEST);
        topBar.add(quickBtns, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);

        JPanel kpiGrid = new JPanel(new GridLayout(1, 4, 12, 0));
        kpiGrid.setOpaque(false);
        kpiGrid.add(Theme.kpiCard("TOTAL BILLED VALUE", totalBilledLbl, Theme.PRIMARY));
        kpiGrid.add(Theme.kpiCard("TOTAL GST COLLECTED", totalGstLbl, Theme.WARNING));
        kpiGrid.add(Theme.kpiCard("AMOUNT RECEIVED", paidLbl, Theme.SUCCESS));
        kpiGrid.add(Theme.kpiCard("PENDING RECEIVABLES", pendingLbl, Theme.DANGER));
        center.add(kpiGrid, BorderLayout.NORTH);

        JPanel recentCard = Theme.cardPanel();
        recentCard.setLayout(new BorderLayout(0, 10));
        JLabel recentTitle = new JLabel("Recent GST Invoices");
        recentTitle.setFont(Theme.FONT_SUBTITLE);
        recentCard.add(recentTitle, BorderLayout.NORTH);

        recentModel = new DefaultTableModel(
                new String[]{"Invoice #", "Client", "Date", "Supply Type", "Taxable", "GST", "Grand Total", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable table = new JTable(recentModel);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(4).setCellRenderer(Theme.rightAlignRenderer());
        table.getColumnModel().getColumn(5).setCellRenderer(Theme.rightAlignRenderer());
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.rightAlignRenderer());
        recentCard.add(new JScrollPane(table), BorderLayout.CENTER);

        center.add(recentCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        refreshData();
    }

    public void refreshData() {
        try {
            CompanyProfile p = companyDao.getProfile();
            if (p != null) {
                sellerBannerLbl.setText(String.format("Supplier: %s | GSTIN: %s | Origin State: %s (%s)",
                        p.getCompanyName(), p.getGstin(), p.getStateName(), p.getStateCode()));
            }
            double[] m = invoiceDao.getDashboardMetrics();
            totalBilledLbl.setText(GstCalculator.formatCurrency(m[1]));
            totalGstLbl.setText(GstCalculator.formatCurrency(m[2]));
            paidLbl.setText(GstCalculator.formatCurrency(m[3]));
            pendingLbl.setText(GstCalculator.formatCurrency(m[4]));

            recentModel.setRowCount(0);
            List<Invoice> invoices = invoiceDao.findAll(null, "ALL");
            int limit = Math.min(10, invoices.size());
            for (int i = 0; i < limit; i++) {
                Invoice inv = invoices.get(i);
                recentModel.addRow(new Object[]{
                        inv.getInvoiceNumber(),
                        inv.getClientDisplayName(),
                        inv.getInvoiceDate(),
                        inv.getSupplyType(),
                        String.format("%,.2f", inv.getTaxableAmount()),
                        String.format("%,.2f", inv.getTotalTax()),
                        String.format("%,.2f", inv.getGrandTotal()),
                        inv.getPaymentStatus()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error refreshing dashboard: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}
