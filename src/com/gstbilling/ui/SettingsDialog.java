package com.gstbilling.ui;

import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.service.GstCalculator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.Map;

/**
 * Dialog for configuring Seller Company Profile, GSTIN, State Code, and Bank Details.
 */
public class SettingsDialog extends JDialog {

    private final CompanyProfileDao dao = new CompanyProfileDao();
    private final Runnable onSaved;

    public SettingsDialog(Window owner, Runnable onSaved) {
        super(owner, "Company & GSTIN Profile Settings", ModalityType.APPLICATION_MODAL);
        this.onSaved = onSaved;
        setSize(520, 500);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(10, 10));

        JPanel form = new JPanel(new GridLayout(11, 2, 8, 8));
        form.setBorder(new EmptyBorder(14, 16, 10, 16));

        JTextField nameField = new JTextField();
        JTextField gstinField = new JTextField();
        JTextField panField = new JTextField();
        JComboBox<String> stateCombo = new JComboBox<>();
        for (Map.Entry<String, String> entry : GstCalculator.getIndianStates().entrySet()) {
            stateCombo.addItem(entry.getKey() + " - " + entry.getValue());
        }
        JTextField addressField = new JTextField();
        JTextField phoneField = new JTextField();
        JTextField emailField = new JTextField();
        JTextField bankField = new JTextField();
        JTextField acctField = new JTextField();
        JTextField ifscField = new JTextField();

        form.add(new JLabel("Company Name *:"));
        form.add(nameField);
        form.add(new JLabel("Company GSTIN *:"));
        form.add(gstinField);
        form.add(new JLabel("PAN:"));
        form.add(panField);
        form.add(new JLabel("Origin State (for CGST/SGST vs IGST) *:"));
        form.add(stateCombo);
        form.add(new JLabel("Registered Address *:"));
        form.add(addressField);
        form.add(new JLabel("Phone:"));
        form.add(phoneField);
        form.add(new JLabel("Email:"));
        form.add(emailField);
        form.add(new JLabel("Bank Name:"));
        form.add(bankField);
        form.add(new JLabel("Account Number:"));
        form.add(acctField);
        form.add(new JLabel("IFSC Code:"));
        form.add(ifscField);

        try {
            CompanyProfile p = dao.getProfile();
            if (p != null) {
                nameField.setText(p.getCompanyName());
                gstinField.setText(p.getGstin());
                panField.setText(p.getPan());
                String target = p.getStateCode() + " - " + p.getStateName();
                for (int i = 0; i < stateCombo.getItemCount(); i++) {
                    if (stateCombo.getItemAt(i).startsWith(p.getStateCode() + " -")) {
                        stateCombo.setSelectedIndex(i);
                        break;
                    }
                }
                if (stateCombo.getSelectedIndex() < 0 && target != null) {
                    stateCombo.setSelectedIndex(0);
                }
                addressField.setText(p.getAddress());
                phoneField.setText(p.getPhone());
                emailField.setText(p.getEmail());
                bankField.setText(p.getBankName());
                acctField.setText(p.getAccountNo());
                ifscField.setText(p.getIfscCode());
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading profile: " + ex.getMessage());
        }

        add(form, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        JButton saveBtn = Theme.primaryButton("Save Profile");
        JButton cancelBtn = Theme.secondaryButton("Cancel");

        saveBtn.addActionListener(e -> {
            String name = nameField.getText().trim();
            String gstin = gstinField.getText().trim().toUpperCase();
            String addr = addressField.getText().trim();
            if (name.isEmpty() || gstin.isEmpty() || addr.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Company Name, GSTIN, and Address are required.",
                        "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!GstCalculator.isValidGstin(gstin)) {
                JOptionPane.showMessageDialog(this, "Invalid GSTIN format (expected 15-char Indian GSTIN, e.g., 27AABCA1234F1Z5).",
                        "Validation", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String selectedState = (String) stateCombo.getSelectedItem();
            String[] parts = selectedState.split(" - ", 2);

            CompanyProfile p = new CompanyProfile();
            p.setCompanyName(name);
            p.setGstin(gstin);
            p.setPan(panField.getText().trim().toUpperCase());
            p.setStateCode(parts[0].trim());
            p.setStateName(parts[1].trim());
            p.setAddress(addr);
            p.setPhone(phoneField.getText().trim());
            p.setEmail(emailField.getText().trim());
            p.setBankName(bankField.getText().trim());
            p.setAccountNo(acctField.getText().trim());
            p.setIfscCode(ifscField.getText().trim().toUpperCase());

            try {
                dao.updateProfile(p);
                if (this.onSaved != null) {
                    this.onSaved.run();
                }
                JOptionPane.showMessageDialog(this, "Company profile updated.");
                dispose();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Failed to update profile: " + ex.getMessage(),
                        "Database Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        cancelBtn.addActionListener(e -> dispose());
        buttons.add(saveBtn);
        buttons.add(cancelBtn);
        add(buttons, BorderLayout.SOUTH);
    }
}
