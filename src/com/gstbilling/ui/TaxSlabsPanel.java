package com.gstbilling.ui;

import com.gstbilling.dao.TaxSlabDao;
import com.gstbilling.model.TaxSlab;

import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

/**
 * Full CRUD management panel for the {@code tax_slabs} table.
 */
public class TaxSlabsPanel extends JPanel {
    private final TaxSlabDao taxSlabDao = new TaxSlabDao();
    private final Runnable onDataChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;

    private final JTextField slabNameField = new JTextField();
    private final JTextField gstRateField = new JTextField();
    private final JLabel splitPreviewLabel = new JLabel("CGST: 0.0% | SGST: 0.0% | IGST: 0.0%");
    private final JTextField hsnField = new JTextField();
    private final JTextField categoryField = new JTextField();
    private final JTextField descField = new JTextField();
    private final JCheckBox activeCheck = new JCheckBox("Active for Billing", true);

    private List<TaxSlab> loadedSlabs = new ArrayList<>();
    private Integer selectedSlabId = null;

    public TaxSlabsPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("GST Tax Slabs Management (Table: tax_slabs)");
        title.setFont(Theme.FONT_TITLE);
        add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);

        JPanel formCard = Theme.cardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        JLabel formTitle = new JLabel("Tax Slab Configuration");
        formTitle.setFont(Theme.FONT_SUBTITLE);
        formCard.add(formTitle, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(7, 2, 8, 10));
        fields.setOpaque(false);
        fields.add(new JLabel("Slab Name *:"));
        fields.add(slabNameField);
        fields.add(new JLabel("GST Rate (%) *:"));
        fields.add(gstRateField);
        fields.add(new JLabel("Auto Split:"));
        splitPreviewLabel.setFont(Theme.FONT_BOLD);
        splitPreviewLabel.setForeground(Theme.PRIMARY);
        fields.add(splitPreviewLabel);
        fields.add(new JLabel("Default HSN/SAC *:"));
        fields.add(hsnField);
        fields.add(new JLabel("Category *:"));
        fields.add(categoryField);
        fields.add(new JLabel("Description:"));
        fields.add(descField);
        fields.add(new JLabel("Status:"));
        activeCheck.setOpaque(false);
        fields.add(activeCheck);
        formCard.add(fields, BorderLayout.CENTER);

        gstRateField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateSplitPreview(); }
            public void removeUpdate(DocumentEvent e) { updateSplitPreview(); }
            public void changedUpdate(DocumentEvent e) { updateSplitPreview(); }
        });

        JPanel btns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        btns.setOpaque(false);
        JButton saveBtn = Theme.primaryButton("Add / Update");
        JButton clearBtn = Theme.secondaryButton("New / Clear");
        JButton deleteBtn = Theme.dangerButton("Delete");
        saveBtn.addActionListener(e -> saveSlab());
        clearBtn.addActionListener(e -> clearForm());
        deleteBtn.addActionListener(e -> deleteSelected());
        btns.add(saveBtn);
        btns.add(clearBtn);
        btns.add(deleteBtn);
        formCard.add(btns, BorderLayout.SOUTH);

        body.add(formCard, BorderLayout.WEST);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        tableModel = new DefaultTableModel(
                new String[]{"ID", "Slab Name", "GST %", "CGST %", "SGST %", "IGST %", "HSN/SAC", "Category", "Active"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(45);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                populateFromSelection();
            }
        });
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        body.add(tableCard, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
        loadSlabs();
    }

    private void updateSplitPreview() {
        try {
            double rate = Double.parseDouble(gstRateField.getText().trim());
            splitPreviewLabel.setText(String.format("CGST: %.2f%% | SGST: %.2f%% | IGST: %.2f%%",
                    rate / 2.0, rate / 2.0, rate));
        } catch (NumberFormatException ex) {
            splitPreviewLabel.setText("CGST: - | SGST: - | IGST: -");
        }
    }

    public void loadSlabs() {
        try {
            loadedSlabs = taxSlabDao.findAll(false);
            tableModel.setRowCount(0);
            for (TaxSlab s : loadedSlabs) {
                tableModel.addRow(new Object[]{
                        s.getSlabId(),
                        s.getSlabName(),
                        String.format("%.2f%%", s.getGstRate()),
                        String.format("%.2f%%", s.getCgstRate()),
                        String.format("%.2f%%", s.getSgstRate()),
                        String.format("%.2f%%", s.getIgstRate()),
                        s.getHsnSacCode(),
                        s.getCategory(),
                        s.isActive() ? "Yes" : "No"
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading tax slabs: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void populateFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedSlabs.size()) {
            return;
        }
        TaxSlab s = loadedSlabs.get(row);
        selectedSlabId = s.getSlabId();
        slabNameField.setText(s.getSlabName());
        gstRateField.setText(String.valueOf(s.getGstRate()));
        hsnField.setText(s.getHsnSacCode());
        categoryField.setText(s.getCategory());
        descField.setText(s.getDescription() != null ? s.getDescription() : "");
        activeCheck.setSelected(s.isActive());
    }

    private void saveSlab() {
        String name = slabNameField.getText().trim();
        String hsn = hsnField.getText().trim();
        String cat = categoryField.getText().trim();
        double rate;
        try {
            rate = Double.parseDouble(gstRateField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid numeric GST Rate (%).",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (name.isEmpty() || hsn.isEmpty() || cat.isEmpty() || rate < 0 || rate > 100) {
            JOptionPane.showMessageDialog(this, "Slab Name, valid GST Rate (0-100), HSN/SAC, and Category are required.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        TaxSlab s = new TaxSlab();
        s.setSlabName(name);
        s.setGstRate(rate);
        s.setHsnSacCode(hsn);
        s.setCategory(cat);
        s.setDescription(descField.getText().trim());
        s.setActive(activeCheck.isSelected());

        try {
            if (selectedSlabId == null) {
                taxSlabDao.insert(s);
                JOptionPane.showMessageDialog(this, "Tax slab created.");
            } else {
                s.setSlabId(selectedSlabId);
                taxSlabDao.update(s);
                JOptionPane.showMessageDialog(this, "Tax slab updated.");
            }
            clearForm();
            loadSlabs();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving tax slab: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        if (selectedSlabId == null) {
            JOptionPane.showMessageDialog(this, "Select a tax slab to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete selected tax slab? (Slabs already used on invoices cannot be deleted)",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            taxSlabDao.delete(selectedSlabId);
            clearForm();
            loadSlabs();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Tax slab deleted.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Cannot delete tax slab: " + ex.getMessage(),
                    "Constraint / Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        selectedSlabId = null;
        table.clearSelection();
        slabNameField.setText("");
        gstRateField.setText("");
        hsnField.setText("");
        categoryField.setText("");
        descField.setText("");
        activeCheck.setSelected(true);
    }
}
