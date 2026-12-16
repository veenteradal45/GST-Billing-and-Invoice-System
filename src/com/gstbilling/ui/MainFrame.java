package com.gstbilling.ui;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Main Swing Desktop Application Frame with left sidebar navigation
 * and CardLayout content views.
 */
public class MainFrame extends JFrame {
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel contentPanel = new JPanel(cardLayout);
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();

    private final DashboardPanel dashboardPanel;
    private final ClientsPanel clientsPanel;
    private final TaxSlabsPanel taxSlabsPanel;
    private final CreateInvoicePanel createInvoicePanel;
    private final InvoicesPanel invoicesPanel;
    private final PaymentsPanel paymentsPanel;
    private final ReportsPanel reportsPanel;

    public MainFrame() {
        super("GST Billing & Invoice System (Java Swing + JDBC + SQLite)");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 780);
        setMinimumSize(new Dimension(1080, 680));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        Runnable refreshAll = this::refreshAllPanels;

        dashboardPanel = new DashboardPanel(this::navigateTo);
        clientsPanel = new ClientsPanel(refreshAll);
        taxSlabsPanel = new TaxSlabsPanel(refreshAll);
        createInvoicePanel = new CreateInvoicePanel(refreshAll);
        invoicesPanel = new InvoicesPanel(refreshAll);
        paymentsPanel = new PaymentsPanel(refreshAll);
        reportsPanel = new ReportsPanel();

        contentPanel.add(dashboardPanel, "DASHBOARD");
        contentPanel.add(createInvoicePanel, "NEW_INVOICE");
        contentPanel.add(invoicesPanel, "INVOICES");
        contentPanel.add(clientsPanel, "CLIENTS");
        contentPanel.add(taxSlabsPanel, "TAX_SLABS");
        contentPanel.add(paymentsPanel, "PAYMENTS");
        contentPanel.add(reportsPanel, "REPORTS");

        add(buildSidebar(), BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        navigateTo("DASHBOARD");
    }

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBorder(new EmptyBorder(18, 12, 18, 12));

        JPanel brand = new JPanel(new GridLayout(2, 1, 0, 2));
        brand.setOpaque(false);
        brand.setBorder(new EmptyBorder(0, 6, 18, 6));
        JLabel appTitle = new JLabel("GST Billing Pro");
        appTitle.setFont(new Font("Segoe UI", Font.BOLD, 19));
        appTitle.setForeground(Color.WHITE);
        JLabel subTitle = new JLabel("Banking & Finance | JDBC");
        subTitle.setFont(new Font("Segoe UI", Font.PLAIN, 12));
        subTitle.setForeground(new Color(167, 243, 208));
        brand.add(appTitle);
        brand.add(subTitle);
        sidebar.add(brand, BorderLayout.NORTH);

        JPanel navList = new JPanel(new GridLayout(8, 1, 0, 6));
        navList.setOpaque(false);
        addNavButton(navList, "DASHBOARD", "Dashboard");
        addNavButton(navList, "NEW_INVOICE", "+ New GST Invoice");
        addNavButton(navList, "INVOICES", "Invoices Register");
        addNavButton(navList, "CLIENTS", "Clients (clients)");
        addNavButton(navList, "TAX_SLABS", "Tax Slabs (tax_slabs)");
        addNavButton(navList, "PAYMENTS", "Payments Ledger");
        addNavButton(navList, "REPORTS", "GST Reports");

        JButton settingsBtn = createNavStyleButton("Company / GSTIN Setup");
        settingsBtn.addActionListener(e ->
                new SettingsDialog(this, this::refreshAllPanels).setVisible(true));
        navList.add(settingsBtn);

        JPanel navWrapper = new JPanel(new BorderLayout());
        navWrapper.setOpaque(false);
        navWrapper.add(navList, BorderLayout.NORTH);
        sidebar.add(navWrapper, BorderLayout.CENTER);

        JLabel footer = new JLabel("SQLite DB: data/gst_billing.db");
        footer.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        footer.setForeground(new Color(167, 243, 208));
        footer.setBorder(new EmptyBorder(8, 6, 0, 6));
        sidebar.add(footer, BorderLayout.SOUTH);

        return sidebar;
    }

    private void addNavButton(JPanel container, String key, String label) {
        JButton btn = createNavStyleButton(label);
        btn.addActionListener(e -> navigateTo(key));
        navButtons.put(key, btn);
        container.add(btn);
    }

    private JButton createNavStyleButton(String label) {
        JButton btn = new JButton(label);
        btn.setUI(new BasicButtonUI());
        btn.setFont(Theme.FONT_BOLD);
        btn.setForeground(Theme.SIDEBAR_TEXT);
        btn.setBackground(Theme.SIDEBAR_BG);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(new EmptyBorder(10, 14, 10, 14));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public void navigateTo(String key) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            entry.getValue().setBackground(active ? Theme.SIDEBAR_ACTIVE : Theme.SIDEBAR_BG);
        }
        if ("DASHBOARD".equals(key)) {
            dashboardPanel.refreshData();
        } else if ("NEW_INVOICE".equals(key)) {
            createInvoicePanel.refreshLookups();
        } else if ("INVOICES".equals(key)) {
            invoicesPanel.loadInvoices();
        } else if ("CLIENTS".equals(key)) {
            clientsPanel.loadClients();
        } else if ("TAX_SLABS".equals(key)) {
            taxSlabsPanel.loadSlabs();
        } else if ("PAYMENTS".equals(key)) {
            paymentsPanel.loadPayments();
        } else if ("REPORTS".equals(key)) {
            reportsPanel.loadReports();
        }
        cardLayout.show(contentPanel, key);
    }

    private void refreshAllPanels() {
        dashboardPanel.refreshData();
        clientsPanel.loadClients();
        taxSlabsPanel.loadSlabs();
        createInvoicePanel.refreshLookups();
        invoicesPanel.loadInvoices();
        paymentsPanel.loadPayments();
        reportsPanel.loadReports();
    }
}
