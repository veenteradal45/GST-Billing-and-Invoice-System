package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.GstReportSummary;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.InvoiceItem;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.Year;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for {@code invoices} and {@code invoice_items},
 * including transactional creation, status updates, and GST reporting queries.
 */
public class InvoiceDao {

    public String generateNextInvoiceNumber() throws SQLException {
        int currentYear = Year.now().getValue();
        String prefix = "INV-" + currentYear + "-";
        String sql = "SELECT invoice_number FROM invoices WHERE invoice_number LIKE ? ORDER BY invoice_id DESC LIMIT 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, prefix + "%");
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    String last = rs.getString("invoice_number");
                    String suffix = last.substring(prefix.length());
                    try {
                        int next = Integer.parseInt(suffix) + 1;
                        return String.format("%s%04d", prefix, next);
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        return prefix + "0001";
    }

    public int createInvoice(Invoice invoice) throws SQLException {
        String invSql = "INSERT INTO invoices ("
                + "invoice_number, client_id, invoice_date, due_date, supply_type, place_of_supply, "
                + "subtotal, total_discount, taxable_amount, total_cgst, total_sgst, total_igst, total_tax, "
                + "grand_total, paid_amount, payment_status, notes"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        String itemSql = "INSERT INTO invoice_items ("
                + "invoice_id, slab_id, item_description, hsn_sac_code, quantity, unit, unit_price, "
                + "discount_amount, taxable_value, gst_rate, cgst_amount, sgst_amount, igst_amount, line_total"
                + ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            int invoiceId = -1;
            try (PreparedStatement ps = conn.prepareStatement(invSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, invoice.getInvoiceNumber());
                ps.setInt(2, invoice.getClientId());
                ps.setString(3, invoice.getInvoiceDate());
                ps.setString(4, invoice.getDueDate());
                ps.setString(5, invoice.getSupplyType());
                ps.setString(6, invoice.getPlaceOfSupply());
                ps.setDouble(7, invoice.getSubtotal());
                ps.setDouble(8, invoice.getTotalDiscount());
                ps.setDouble(9, invoice.getTaxableAmount());
                ps.setDouble(10, invoice.getTotalCgst());
                ps.setDouble(11, invoice.getTotalSgst());
                ps.setDouble(12, invoice.getTotalIgst());
                ps.setDouble(13, invoice.getTotalTax());
                ps.setDouble(14, invoice.getGrandTotal());
                ps.setDouble(15, invoice.getPaidAmount());
                ps.setString(16, invoice.getPaymentStatus());
                ps.setString(17, invoice.getNotes());
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        invoiceId = keys.getInt(1);
                        invoice.setInvoiceId(invoiceId);
                    }
                }
            }

            if (invoiceId <= 0) {
                throw new SQLException("Failed to retrieve generated invoice_id.");
            }

            try (PreparedStatement ips = conn.prepareStatement(itemSql)) {
                for (InvoiceItem item : invoice.getItems()) {
                    ips.setInt(1, invoiceId);
                    ips.setInt(2, item.getSlabId());
                    ips.setString(3, item.getItemDescription());
                    ips.setString(4, item.getHsnSacCode());
                    ips.setDouble(5, item.getQuantity());
                    ips.setString(6, item.getUnit());
                    ips.setDouble(7, item.getUnitPrice());
                    ips.setDouble(8, item.getDiscountAmount());
                    ips.setDouble(9, item.getTaxableValue());
                    ips.setDouble(10, item.getGstRate());
                    ips.setDouble(11, item.getCgstAmount());
                    ips.setDouble(12, item.getSgstAmount());
                    ips.setDouble(13, item.getIgstAmount());
                    ips.setDouble(14, item.getLineTotal());
                    ips.addBatch();
                }
                ips.executeBatch();
            }

            conn.commit();
            return invoiceId;
        } catch (SQLException ex) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            throw ex;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    public List<Invoice> findAll(String search, String statusFilter) throws SQLException {
        List<Invoice> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
                "SELECT i.*, coalesce(c.business_name, c.client_name) AS client_display, c.gstin AS client_gstin "
                        + "FROM invoices i JOIN clients c ON i.client_id = c.client_id WHERE 1=1 ");

        List<String> params = new ArrayList<>();
        if (search != null && !search.trim().isEmpty()) {
            sql.append("AND (lower(i.invoice_number) LIKE ? OR lower(c.client_name) LIKE ? OR lower(coalesce(c.business_name,'')) LIKE ?) ");
            String p = "%" + search.trim().toLowerCase() + "%";
            params.add(p);
            params.add(p);
            params.add(p);
        }
        if (statusFilter != null && !"ALL".equalsIgnoreCase(statusFilter)) {
            sql.append("AND i.payment_status = ? ");
            params.add(statusFilter);
        }
        sql.append("ORDER BY i.invoice_id DESC");

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapInvoice(rs));
                }
            }
        }
        return list;
    }

    public Invoice findByIdWithItems(int invoiceId) throws SQLException {
        String invSql = "SELECT i.*, coalesce(c.business_name, c.client_name) AS client_display, c.gstin AS client_gstin "
                + "FROM invoices i JOIN clients c ON i.client_id = c.client_id WHERE i.invoice_id = ?";
        String itemsSql = "SELECT ii.*, ts.slab_name FROM invoice_items ii "
                + "JOIN tax_slabs ts ON ii.slab_id = ts.slab_id WHERE ii.invoice_id = ? ORDER BY ii.item_id ASC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(invSql)) {
            ps.setInt(1, invoiceId);
            Invoice inv = null;
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    inv = mapInvoice(rs);
                }
            }
            if (inv == null) {
                return null;
            }
            try (PreparedStatement ips = conn.prepareStatement(itemsSql)) {
                ips.setInt(1, invoiceId);
                try (ResultSet irs = ips.executeQuery()) {
                    while (irs.next()) {
                        InvoiceItem item = new InvoiceItem();
                        item.setItemId(irs.getInt("item_id"));
                        item.setInvoiceId(irs.getInt("invoice_id"));
                        item.setSlabId(irs.getInt("slab_id"));
                        item.setSlabName(irs.getString("slab_name"));
                        item.setItemDescription(irs.getString("item_description"));
                        item.setHsnSacCode(irs.getString("hsn_sac_code"));
                        item.setQuantity(irs.getDouble("quantity"));
                        item.setUnit(irs.getString("unit"));
                        item.setUnitPrice(irs.getDouble("unit_price"));
                        item.setDiscountAmount(irs.getDouble("discount_amount"));
                        item.setTaxableValue(irs.getDouble("taxable_value"));
                        item.setGstRate(irs.getDouble("gst_rate"));
                        item.setCgstAmount(irs.getDouble("cgst_amount"));
                        item.setSgstAmount(irs.getDouble("sgst_amount"));
                        item.setIgstAmount(irs.getDouble("igst_amount"));
                        item.setLineTotal(irs.getDouble("line_total"));
                        inv.getItems().add(item);
                    }
                }
            }
            return inv;
        }
    }

    public void updateStatus(int invoiceId, String newStatus) throws SQLException {
        String sql = "UPDATE invoices SET payment_status = ? WHERE invoice_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, newStatus);
            ps.setInt(2, invoiceId);
            ps.executeUpdate();
        }
    }

    public void deleteInvoice(int invoiceId) throws SQLException {
        String sql = "DELETE FROM invoices WHERE invoice_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            ps.executeUpdate();
        }
    }

    public double[] getDashboardMetrics() throws SQLException {
        // Returns [totalInvoices, totalBilled, totalGst, totalPaid, pendingReceivables, totalClients]
        double[] metrics = new double[6];
        String invSql = "SELECT COUNT(*) AS cnt, "
                + "coalesce(SUM(CASE WHEN payment_status <> 'CANCELLED' THEN grand_total ELSE 0 END), 0) AS billed, "
                + "coalesce(SUM(CASE WHEN payment_status <> 'CANCELLED' THEN total_tax ELSE 0 END), 0) AS gst, "
                + "coalesce(SUM(CASE WHEN payment_status <> 'CANCELLED' THEN paid_amount ELSE 0 END), 0) AS paid, "
                + "coalesce(SUM(CASE WHEN payment_status IN ('UNPAID','PARTIAL') THEN (grand_total - paid_amount) ELSE 0 END), 0) AS pending "
                + "FROM invoices";
        String clientSql = "SELECT COUNT(*) FROM clients";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(invSql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                metrics[0] = rs.getInt("cnt");
                metrics[1] = rs.getDouble("billed");
                metrics[2] = rs.getDouble("gst");
                metrics[3] = rs.getDouble("paid");
                metrics[4] = rs.getDouble("pending");
            }
            try (PreparedStatement cps = conn.prepareStatement(clientSql);
                 ResultSet crs = cps.executeQuery()) {
                if (crs.next()) {
                    metrics[5] = crs.getInt(1);
                }
            }
        }
        return metrics;
    }

    public List<GstReportSummary> getTaxSlabSummaryReport() throws SQLException {
        List<GstReportSummary> list = new ArrayList<>();
        String sql = "SELECT ts.slab_name, ts.gst_rate, COUNT(ii.item_id) AS item_cnt, "
                + "coalesce(SUM(ii.taxable_value), 0) AS taxable, "
                + "coalesce(SUM(ii.cgst_amount), 0) AS cgst, "
                + "coalesce(SUM(ii.sgst_amount), 0) AS sgst, "
                + "coalesce(SUM(ii.igst_amount), 0) AS igst, "
                + "coalesce(SUM(ii.line_total), 0) AS total_amt "
                + "FROM tax_slabs ts "
                + "LEFT JOIN invoice_items ii ON ts.slab_id = ii.slab_id "
                + "LEFT JOIN invoices i ON ii.invoice_id = i.invoice_id AND i.payment_status <> 'CANCELLED' "
                + "GROUP BY ts.slab_id, ts.slab_name, ts.gst_rate "
                + "ORDER BY ts.gst_rate ASC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                GstReportSummary s = new GstReportSummary();
                s.setLabel(rs.getString("slab_name"));
                s.setRate(rs.getDouble("gst_rate"));
                s.setCount(rs.getInt("item_cnt"));
                s.setTaxableValue(rs.getDouble("taxable"));
                s.setCgst(rs.getDouble("cgst"));
                s.setSgst(rs.getDouble("sgst"));
                s.setIgst(rs.getDouble("igst"));
                s.setTotalTax(s.getCgst() + s.getSgst() + s.getIgst());
                s.setTotalAmount(rs.getDouble("total_amt"));
                list.add(s);
            }
        }
        return list;
    }

    public List<GstReportSummary> getClientGstSummaryReport() throws SQLException {
        List<GstReportSummary> list = new ArrayList<>();
        String sql = "SELECT coalesce(c.business_name, c.client_name) || ' (' || c.state_code || ')' AS label, "
                + "COUNT(i.invoice_id) AS inv_cnt, "
                + "coalesce(SUM(i.taxable_amount), 0) AS taxable, "
                + "coalesce(SUM(i.total_cgst), 0) AS cgst, "
                + "coalesce(SUM(i.total_sgst), 0) AS sgst, "
                + "coalesce(SUM(i.total_igst), 0) AS igst, "
                + "coalesce(SUM(i.total_tax), 0) AS tax_total, "
                + "coalesce(SUM(i.grand_total), 0) AS grand_total "
                + "FROM clients c "
                + "JOIN invoices i ON c.client_id = i.client_id AND i.payment_status <> 'CANCELLED' "
                + "GROUP BY c.client_id "
                + "ORDER BY grand_total DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                GstReportSummary s = new GstReportSummary();
                s.setLabel(rs.getString("label"));
                s.setCount(rs.getInt("inv_cnt"));
                s.setTaxableValue(rs.getDouble("taxable"));
                s.setCgst(rs.getDouble("cgst"));
                s.setSgst(rs.getDouble("sgst"));
                s.setIgst(rs.getDouble("igst"));
                s.setTotalTax(rs.getDouble("tax_total"));
                s.setTotalAmount(rs.getDouble("grand_total"));
                list.add(s);
            }
        }
        return list;
    }

    private Invoice mapInvoice(ResultSet rs) throws SQLException {
        Invoice inv = new Invoice();
        inv.setInvoiceId(rs.getInt("invoice_id"));
        inv.setInvoiceNumber(rs.getString("invoice_number"));
        inv.setClientId(rs.getInt("client_id"));
        inv.setClientDisplayName(rs.getString("client_display"));
        inv.setClientGstin(rs.getString("client_gstin"));
        inv.setInvoiceDate(rs.getString("invoice_date"));
        inv.setDueDate(rs.getString("due_date"));
        inv.setSupplyType(rs.getString("supply_type"));
        inv.setPlaceOfSupply(rs.getString("place_of_supply"));
        inv.setSubtotal(rs.getDouble("subtotal"));
        inv.setTotalDiscount(rs.getDouble("total_discount"));
        inv.setTaxableAmount(rs.getDouble("taxable_amount"));
        inv.setTotalCgst(rs.getDouble("total_cgst"));
        inv.setTotalSgst(rs.getDouble("total_sgst"));
        inv.setTotalIgst(rs.getDouble("total_igst"));
        inv.setTotalTax(rs.getDouble("total_tax"));
        inv.setGrandTotal(rs.getDouble("grand_total"));
        inv.setPaidAmount(rs.getDouble("paid_amount"));
        inv.setPaymentStatus(rs.getString("payment_status"));
        inv.setNotes(rs.getString("notes"));
        inv.setCreatedAt(rs.getString("created_at"));
        return inv;
    }
}
