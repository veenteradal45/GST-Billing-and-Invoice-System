package com.gstbilling.ui;

import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.Invoice;
import com.gstbilling.service.InvoiceFormatter;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JEditorPane;
import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Window;
import java.io.File;
import java.io.FileWriter;
import java.nio.charset.StandardCharsets;

/**
 * Formatted GST Tax Invoice viewer with Print and HTML Export support.
 */
public class InvoicePreviewDialog extends JDialog {

    public InvoicePreviewDialog(Window owner, CompanyProfile company, Client client, Invoice invoice) {
        super(owner, "Tax Invoice Preview - " + invoice.getInvoiceNumber(), ModalityType.APPLICATION_MODAL);
        setSize(880, 680);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout(8, 8));

        String html = InvoiceFormatter.toHtml(company, client, invoice);
        JEditorPane editorPane = new JEditorPane("text/html", html);
        editorPane.setEditable(false);
        editorPane.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(editorPane);
        scrollPane.setBorder(new EmptyBorder(8, 8, 8, 8));
        add(scrollPane, BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 8));
        JButton printBtn = Theme.primaryButton("Print / Save PDF");
        JButton exportBtn = Theme.successButton("Export HTML");
        JButton closeBtn = Theme.secondaryButton("Close");

        printBtn.addActionListener(e -> {
            try {
                editorPane.print();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Print failed: " + ex.getMessage(),
                        "Print Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        exportBtn.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setSelectedFile(new File(invoice.getInvoiceNumber() + ".html"));
            if (chooser.showSaveDialog(this) == JFileChooser.APPROVE_OPTION) {
                try (FileWriter fw = new FileWriter(chooser.getSelectedFile(), StandardCharsets.UTF_8)) {
                    fw.write(html);
                    JOptionPane.showMessageDialog(this, "Invoice exported successfully.",
                            "Export Complete", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Export failed: " + ex.getMessage(),
                            "Export Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        closeBtn.addActionListener(e -> dispose());

        actions.add(exportBtn);
        actions.add(printBtn);
        actions.add(closeBtn);
        add(actions, BorderLayout.SOUTH);
    }
}
