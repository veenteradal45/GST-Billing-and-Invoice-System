package com.gstbilling;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.ui.MainFrame;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/**
 * Application entry point for the GST Billing and Invoice System.
 */
public class Main {
    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
        }

        try {
            DatabaseManager.initializeDatabase();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(null,
                    "Failed to initialize SQLite JDBC database:\n" + ex.getMessage(),
                    "Startup Error", JOptionPane.ERROR_MESSAGE);
            ex.printStackTrace();
            System.exit(1);
        }

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
