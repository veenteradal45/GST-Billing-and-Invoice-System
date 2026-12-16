package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.Payment;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for {@code payments}, ensuring atomic updates to invoice
 * {@code paid_amount} and {@code payment_status}.
 */
public class PaymentDao {

    public List<Payment> findAll() throws SQLException {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT p.*, i.invoice_number, coalesce(c.business_name, c.client_name) AS client_name "
                + "FROM payments p "
                + "JOIN invoices i ON p.invoice_id = i.invoice_id "
                + "JOIN clients c ON i.client_id = c.client_id "
                + "ORDER BY p.payment_id DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public List<Payment> findByInvoiceId(int invoiceId) throws SQLException {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT p.*, i.invoice_number, coalesce(c.business_name, c.client_name) AS client_name "
                + "FROM payments p "
                + "JOIN invoices i ON p.invoice_id = i.invoice_id "
                + "JOIN clients c ON i.client_id = c.client_id "
                + "WHERE p.invoice_id = ? ORDER BY p.payment_id DESC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    /**
     * Records a payment and recalculates the parent invoice's paid_amount & payment_status
     * inside a single JDBC transaction.
     */
    public void recordPayment(Payment payment) throws SQLException {
        String insertSql = "INSERT INTO payments (invoice_id, payment_date, amount, payment_mode, reference_no, remarks) "
                + "VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);

            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, payment.getInvoiceId());
                ps.setString(2, payment.getPaymentDate());
                ps.setDouble(3, payment.getAmount());
                ps.setString(4, payment.getPaymentMode());
                ps.setString(5, payment.getReferenceNo());
                ps.setString(6, payment.getRemarks());
                ps.executeUpdate();
            }

            syncInvoicePaymentTotals(conn, payment.getInvoiceId());
            conn.commit();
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

    public void deletePayment(int paymentId, int invoiceId) throws SQLException {
        Connection conn = null;
        try {
            conn = DatabaseManager.getConnection();
            conn.setAutoCommit(false);
            try (PreparedStatement ps = conn.prepareStatement("DELETE FROM payments WHERE payment_id = ?")) {
                ps.setInt(1, paymentId);
                ps.executeUpdate();
            }
            syncInvoicePaymentTotals(conn, invoiceId);
            conn.commit();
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

    private void syncInvoicePaymentTotals(Connection conn, int invoiceId) throws SQLException {
        String sumSql = "SELECT coalesce(SUM(amount), 0) FROM payments WHERE invoice_id = ?";
        String invSql = "SELECT grand_total, payment_status FROM invoices WHERE invoice_id = ?";
        String updSql = "UPDATE invoices SET paid_amount = ?, payment_status = ? WHERE invoice_id = ?";

        double paidSum = 0.0;
        try (PreparedStatement ps = conn.prepareStatement(sumSql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    paidSum = Math.round(rs.getDouble(1) * 100.0) / 100.0;
                }
            }
        }

        double grandTotal = 0.0;
        String currentStatus = "UNPAID";
        try (PreparedStatement ps = conn.prepareStatement(invSql)) {
            ps.setInt(1, invoiceId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    grandTotal = rs.getDouble("grand_total");
                    currentStatus = rs.getString("payment_status");
                }
            }
        }

        String nextStatus = currentStatus;
        if (!"CANCELLED".equalsIgnoreCase(currentStatus)) {
            if (paidSum <= 0.0) {
                nextStatus = "UNPAID";
            } else if (paidSum + 0.01 >= grandTotal) {
                nextStatus = "PAID";
            } else {
                nextStatus = "PARTIAL";
            }
        }

        try (PreparedStatement ps = conn.prepareStatement(updSql)) {
            ps.setDouble(1, paidSum);
            ps.setString(2, nextStatus);
            ps.setInt(3, invoiceId);
            ps.executeUpdate();
        }
    }

    private Payment mapRow(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setPaymentId(rs.getInt("payment_id"));
        p.setInvoiceId(rs.getInt("invoice_id"));
        p.setInvoiceNumber(rs.getString("invoice_number"));
        p.setClientName(rs.getString("client_name"));
        p.setPaymentDate(rs.getString("payment_date"));
        p.setAmount(rs.getDouble("amount"));
        p.setPaymentMode(rs.getString("payment_mode"));
        p.setReferenceNo(rs.getString("reference_no"));
        p.setRemarks(rs.getString("remarks"));
        p.setCreatedAt(rs.getString("created_at"));
        return p;
    }
}
