package com.gstbilling.ui;

import com.gstbilling.dao.ClientDao;
import com.gstbilling.model.Client;
import com.gstbilling.service.GstCalculator;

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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Full CRUD management panel for the {@code clients} table.
 */
public class ClientsPanel extends JPanel {
    private final ClientDao clientDao = new ClientDao();
    private final Runnable onDataChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JTextField searchField = new JTextField(20);

    private final JTextField nameField = new JTextField();
    private final JTextField businessField = new JTextField();
    private final JTextField gstinField = new JTextField();
    private final JTextField panField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField addressField = new JTextField();
    private final JTextField cityField = new JTextField();
    private final JComboBox<String> stateCombo = new JComboBox<>();
    private final JComboBox<String> typeCombo = new JComboBox<>(new String[]{"B2B", "B2C"});

    private List<Client> loadedClients = new ArrayList<>();
    private Integer selectedClientId = null;

    public ClientsPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        for (Map.Entry<String, String> entry : GstCalculator.getIndianStates().entrySet()) {
            stateCombo.addItem(entry.getKey() + " - " + entry.getValue());
        }
        selectStateByCode("27");

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Clients Management (Table: clients)");
        title.setFont(Theme.FONT_TITLE);
        header.add(title, BorderLayout.WEST);

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        searchBar.setOpaque(false);
        searchBar.add(new JLabel("Search:"));
        searchBar.add(searchField);
        JButton searchBtn = Theme.secondaryButton("Find");
        JButton resetSearchBtn = Theme.secondaryButton("Show All");
        searchBtn.addActionListener(e -> loadClients());
        resetSearchBtn.addActionListener(e -> {
            searchField.setText("");
            loadClients();
        });
        searchBar.add(searchBtn);
        searchBar.add(resetSearchBtn);
        header.add(searchBar, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);

        JPanel formCard = Theme.cardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        JLabel formTitle = new JLabel("Client Details");
        formTitle.setFont(Theme.FONT_SUBTITLE);
        formCard.add(formTitle, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(10, 2, 8, 8));
        fields.setOpaque(false);
        fields.add(new JLabel("Contact Name *:"));
        fields.add(nameField);
        fields.add(new JLabel("Business / Firm Name:"));
        fields.add(businessField);
        fields.add(new JLabel("Client Type *:"));
        fields.add(typeCombo);
        fields.add(new JLabel("GSTIN (15-char for B2B):"));
        fields.add(gstinField);
        fields.add(new JLabel("PAN:"));
        fields.add(panField);
        fields.add(new JLabel("Phone *:"));
        fields.add(phoneField);
        fields.add(new JLabel("Email:"));
        fields.add(emailField);
        fields.add(new JLabel("Address *:"));
        fields.add(addressField);
        fields.add(new JLabel("City:"));
        fields.add(cityField);
        fields.add(new JLabel("State (Place of Supply) *:"));
        fields.add(stateCombo);
        formCard.add(fields, BorderLayout.CENTER);

        JPanel formBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        formBtns.setOpaque(false);
        JButton saveBtn = Theme.primaryButton("Add / Update");
        JButton clearBtn = Theme.secondaryButton("New / Clear");
        JButton deleteBtn = Theme.dangerButton("Delete");
        saveBtn.addActionListener(e -> saveClient());
        clearBtn.addActionListener(e -> clearForm());
        deleteBtn.addActionListener(e -> deleteSelected());
        formBtns.add(saveBtn);
        formBtns.add(clearBtn);
        formBtns.add(deleteBtn);
        formCard.add(formBtns, BorderLayout.SOUTH);

        body.add(formCard, BorderLayout.WEST);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        tableModel = new DefaultTableModel(
                new String[]{"ID", "Contact", "Business Name", "Type", "GSTIN", "Phone", "State"}, 0) {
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
                populateFormFromSelection();
            }
        });
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        body.add(tableCard, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
        loadClients();
    }

    public void loadClients() {
        try {
            loadedClients = clientDao.findAll(searchField.getText());
            tableModel.setRowCount(0);
            for (Client c : loadedClients) {
                tableModel.addRow(new Object[]{
                        c.getClientId(),
                        c.getClientName(),
                        c.getBusinessName() != null ? c.getBusinessName() : "-",
                        c.getClientType(),
                        c.getGstin() != null ? c.getGstin() : "Unregistered",
                        c.getPhone(),
                        c.getStateCode() + " - " + c.getStateName()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading clients: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void populateFormFromSelection() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedClients.size()) {
            return;
        }
        Client c = loadedClients.get(row);
        selectedClientId = c.getClientId();
        nameField.setText(c.getClientName());
        businessField.setText(c.getBusinessName() != null ? c.getBusinessName() : "");
        gstinField.setText(c.getGstin() != null ? c.getGstin() : "");
        panField.setText(c.getPan() != null ? c.getPan() : "");
        phoneField.setText(c.getPhone());
        emailField.setText(c.getEmail() != null ? c.getEmail() : "");
        addressField.setText(c.getAddress());
        cityField.setText(c.getCity() != null ? c.getCity() : "");
        typeCombo.setSelectedItem(c.getClientType());
        selectStateByCode(c.getStateCode());
    }

    private void saveClient() {
        String name = nameField.getText().trim();
        String phone = phoneField.getText().trim();
        String addr = addressField.getText().trim();
        String gstin = gstinField.getText().trim().toUpperCase();
        String clientType = (String) typeCombo.getSelectedItem();

        if (name.isEmpty() || phone.isEmpty() || addr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Contact Name, Phone, and Address are required.",
                    "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!gstin.isEmpty()) {
            if (!GstCalculator.isValidGstin(gstin)) {
                JOptionPane.showMessageDialog(this, "Invalid GSTIN format (e.g., 27AAACS4567K1Z2).",
                        "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            selectStateByCode(gstin.substring(0, 2));
        } else if ("B2B".equals(clientType)) {
            int confirm = JOptionPane.showConfirmDialog(this,
                    "B2B client has no GSTIN. Save anyway?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }

        String selectedState = (String) stateCombo.getSelectedItem();
        String[] stateParts = selectedState.split(" - ", 2);

        Client c = new Client();
        c.setClientName(name);
        c.setBusinessName(businessField.getText().trim());
        c.setGstin(gstin.isEmpty() ? null : gstin);
        c.setPan(panField.getText().trim().toUpperCase());
        c.setPhone(phone);
        c.setEmail(emailField.getText().trim());
        c.setAddress(addr);
        c.setCity(cityField.getText().trim());
        c.setStateCode(stateParts[0].trim());
        c.setStateName(stateParts[1].trim());
        c.setClientType(clientType);

        try {
            if (selectedClientId == null) {
                clientDao.insert(c);
                JOptionPane.showMessageDialog(this, "Client added successfully.");
            } else {
                c.setClientId(selectedClientId);
                clientDao.update(c);
                JOptionPane.showMessageDialog(this, "Client updated successfully.");
            }
            clearForm();
            loadClients();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not save client: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        if (selectedClientId == null) {
            JOptionPane.showMessageDialog(this, "Select a client row to delete.");
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete selected client? (Clients with existing invoices cannot be deleted)",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        try {
            clientDao.delete(selectedClientId);
            clearForm();
            loadClients();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Client deleted.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Cannot delete client: " + ex.getMessage(),
                    "Constraint / Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void clearForm() {
        selectedClientId = null;
        table.clearSelection();
        nameField.setText("");
        businessField.setText("");
        gstinField.setText("");
        panField.setText("");
        phoneField.setText("");
        emailField.setText("");
        addressField.setText("");
        cityField.setText("");
        typeCombo.setSelectedIndex(0);
        selectStateByCode("27");
    }

    private void selectStateByCode(String code) {
        if (code == null) return;
        for (int i = 0; i < stateCombo.getItemCount(); i++) {
            if (stateCombo.getItemAt(i).startsWith(code + " -")) {
                stateCombo.setSelectedIndex(i);
                return;
            }
        }
    }
}
