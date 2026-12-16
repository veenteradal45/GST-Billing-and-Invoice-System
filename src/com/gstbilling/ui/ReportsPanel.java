package com.gstbilling.ui;

import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.model.GstReportSummary;

import javax.swing.JButton;
import javax.swing.JFileChooser;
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
import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * GST Compliance & Financial Summary Reports (Tax Slab-wise and Client-wise GSTR-1 style).
 */
public class ReportsPanel extends JPanel {
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final DefaultTableModel slabModel;
    private final DefaultTableModel clientModel;

    public ReportsPanel() {
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("GST Summary & GSTR-1 Style Reports");
        title.setFont(Theme.FONT_TITLE);
        top.add(title, BorderLayout.WEST);

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btns.setOpaque(false);
        JButton exportBtn = Theme.successButton("Export Slab Report (CSV)");
        JButton refreshBtn = Theme.secondaryButton("Refresh Reports");
        exportBtn.addActionListener(e -> exportCsv());
        refreshBtn.addActionListener(e -> loadReports());
        btns.add(exportBtn);
        btns.add(refreshBtn);
        top.add(btns, BorderLayout.EAST);
        add(top, BorderLayout.NORTH);

        JPanel split = new JPanel(new GridLayout(2, 1, 0, 14));
        split.setOpaque(false);

        JPanel slabCard = Theme.cardPanel();
        slabCard.setLayout(new BorderLayout(0, 8));
        JLabel slabLbl = new JLabel("1. Tax Slab-Wise GST Liability Summary (from tax_slabs & invoice_items)");
        slabLbl.setFont(Theme.FONT_SUBTITLE);
        slabCard.add(slabLbl, BorderLayout.NORTH);

        slabModel = new DefaultTableModel(
                new String[]{"Tax Slab", "GST %", "Line Items", "Taxable Value", "CGST", "SGST", "IGST", "Total Tax", "Gross Billed"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable slabTable = new JTable(slabModel);
        Theme.styleTable(slabTable);
        for (int col = 1; col <= 8; col++) {
            slabTable.getColumnModel().getColumn(col).setCellRenderer(Theme.rightAlignRenderer());
        }
        slabCard.add(new JScrollPane(slabTable), BorderLayout.CENTER);
        split.add(slabCard);

        JPanel clientCard = Theme.cardPanel();
        clientCard.setLayout(new BorderLayout(0, 8));
        JLabel clientLbl = new JLabel("2. Client-Wise GST Revenue Summary (from clients & invoices)");
        clientLbl.setFont(Theme.FONT_SUBTITLE);
        clientCard.add(clientLbl, BorderLayout.NORTH);

        clientModel = new DefaultTableModel(
                new String[]{"Client (State Code)", "Invoices", "Taxable Value", "CGST", "SGST", "IGST", "Total Tax", "Total Billed"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        JTable clientTable = new JTable(clientModel);
        Theme.styleTable(clientTable);
        for (int col = 1; col <= 7; col++) {
            clientTable.getColumnModel().getColumn(col).setCellRenderer(Theme.rightAlignRenderer());
        }
        clientCard.add(new JScrollPane(clientTable), BorderLayout.CENTER);
        split.add(clientCard);

        add(split, BorderLayout.CENTER);
        loadReports();
    }

    public void loadReports() {
        try {
            slabModel.setRowCount(0);
            List<GstReportSummary> slabs = invoiceDao.getTaxSlabSummaryReport();
            for (GstReportSummary s : slabs) {
                slabModel.addRow(new Object[]{
                        s.getLabel(),
                        String.format("%.1f%%", s.getRate()),
                        s.getCount(),
                        String.format("%,.2f", s.getTaxableValue()),
                        String.format("%,.2f", s.getCgst()),
                        String.format("%,.2f", s.getSgst()),
                        String.format("%,.2f", s.getIgst()),
                        String.format("%,.2f", s.getTotalTax()),
                        String.format("%,.2f", s.getTotalAmount())
                });
            }

            clientModel.setRowCount(0);
            List<GstReportSummary> clients = invoiceDao.getClientGstSummaryReport();
            for (GstReportSummary c : clients) {
                clientModel.addRow(new Object[]{
                        c.getLabel(),
                        c.getCount(),
                        String.format("%,.2f", c.getTaxableValue()),
                        String.format("%,.2f", c.getCgst()),
                        String.format("%,.2f", c.getSgst()),
                        String.format("%,.2f", c.getIgst()),
                        String.format("%,.2f", c.getTotalTax()),
                        String.format("%,.2f", c.getTotalAmount())
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading GST reports: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("gst_slab_summary.csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try (FileWriter fw = new FileWriter(chooser.getSelectedFile(), StandardCharsets.UTF_8)) {
            for (int c = 0; c < slabModel.getColumnCount(); c++) {
                fw.write(slabModel.getColumnName(c));
                if (c < slabModel.getColumnCount() - 1) fw.write(",");
            }
            fw.write("\n");
            for (int r = 0; r < slabModel.getRowCount(); r++) {
                for (int c = 0; c < slabModel.getColumnCount(); c++) {
                    String val = String.valueOf(slabModel.getValueAt(r, c)).replace(",", "");
                    fw.write(val);
                    if (c < slabModel.getColumnCount() - 1) fw.write(",");
                }
                fw.write("\n");
            }
            JOptionPane.showMessageDialog(this, "CSV report exported successfully.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage());
        }
    }
}
