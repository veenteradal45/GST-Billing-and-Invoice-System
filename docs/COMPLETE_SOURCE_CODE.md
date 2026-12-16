# Complete Source Code - GST Billing and Invoice System

## sql/schema.sql
```sql
-- ============================================================================
-- GST Billing and Invoice System (Domain: Banking and Finance)
-- Database: SQLite (JDBC)
-- Core Tables: clients, tax_slabs, invoices
-- Supporting Tables: company_profile, invoice_items, payments
-- ============================================================================

PRAGMA foreign_keys = ON;

-- 1. Seller / Organization Profile (for Intra-State vs Inter-State GST determination)
CREATE TABLE IF NOT EXISTS company_profile (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    company_name TEXT NOT NULL,
    gstin TEXT NOT NULL,
    pan TEXT,
    state_name TEXT NOT NULL,
    state_code TEXT NOT NULL,
    address TEXT NOT NULL,
    phone TEXT,
    email TEXT,
    bank_name TEXT,
    account_no TEXT,
    ifsc_code TEXT
);

-- 2. Core Table: clients
CREATE TABLE IF NOT EXISTS clients (
    client_id INTEGER PRIMARY KEY AUTOINCREMENT,
    client_name TEXT NOT NULL,
    business_name TEXT,
    gstin TEXT UNIQUE,
    pan TEXT,
    email TEXT,
    phone TEXT NOT NULL,
    address TEXT NOT NULL,
    city TEXT,
    state_name TEXT NOT NULL,
    state_code TEXT NOT NULL,
    client_type TEXT NOT NULL DEFAULT 'B2B' CHECK (client_type IN ('B2B', 'B2C')),
    created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))
);

-- 3. Core Table: tax_slabs
CREATE TABLE IF NOT EXISTS tax_slabs (
    slab_id INTEGER PRIMARY KEY AUTOINCREMENT,
    slab_name TEXT NOT NULL UNIQUE,
    gst_rate REAL NOT NULL CHECK (gst_rate >= 0 AND gst_rate <= 100),
    cgst_rate REAL NOT NULL,
    sgst_rate REAL NOT NULL,
    igst_rate REAL NOT NULL,
    hsn_sac_code TEXT NOT NULL,
    category TEXT NOT NULL,
    description TEXT,
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))
);

-- 4. Core Table: invoices
CREATE TABLE IF NOT EXISTS invoices (
    invoice_id INTEGER PRIMARY KEY AUTOINCREMENT,
    invoice_number TEXT NOT NULL UNIQUE,
    client_id INTEGER NOT NULL,
    invoice_date TEXT NOT NULL,
    due_date TEXT NOT NULL,
    supply_type TEXT NOT NULL CHECK (supply_type IN ('INTRA_STATE', 'INTER_STATE')),
    place_of_supply TEXT NOT NULL,
    subtotal REAL NOT NULL DEFAULT 0.0,
    total_discount REAL NOT NULL DEFAULT 0.0,
    taxable_amount REAL NOT NULL DEFAULT 0.0,
    total_cgst REAL NOT NULL DEFAULT 0.0,
    total_sgst REAL NOT NULL DEFAULT 0.0,
    total_igst REAL NOT NULL DEFAULT 0.0,
    total_tax REAL NOT NULL DEFAULT 0.0,
    grand_total REAL NOT NULL DEFAULT 0.0,
    paid_amount REAL NOT NULL DEFAULT 0.0,
    payment_status TEXT NOT NULL DEFAULT 'UNPAID' CHECK (payment_status IN ('UNPAID', 'PARTIAL', 'PAID', 'CANCELLED')),
    notes TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (client_id) REFERENCES clients(client_id) ON DELETE RESTRICT
);

-- 5. Invoice Line Items (Links invoices with tax_slabs)
CREATE TABLE IF NOT EXISTS invoice_items (
    item_id INTEGER PRIMARY KEY AUTOINCREMENT,
    invoice_id INTEGER NOT NULL,
    slab_id INTEGER NOT NULL,
    item_description TEXT NOT NULL,
    hsn_sac_code TEXT NOT NULL,
    quantity REAL NOT NULL CHECK (quantity > 0),
    unit TEXT NOT NULL DEFAULT 'Nos',
    unit_price REAL NOT NULL CHECK (unit_price >= 0),
    discount_amount REAL NOT NULL DEFAULT 0.0 CHECK (discount_amount >= 0),
    taxable_value REAL NOT NULL,
    gst_rate REAL NOT NULL,
    cgst_amount REAL NOT NULL DEFAULT 0.0,
    sgst_amount REAL NOT NULL DEFAULT 0.0,
    igst_amount REAL NOT NULL DEFAULT 0.0,
    line_total REAL NOT NULL,
    FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE,
    FOREIGN KEY (slab_id) REFERENCES tax_slabs(slab_id) ON DELETE RESTRICT
);

-- 6. Banking & Finance Payments Ledger
CREATE TABLE IF NOT EXISTS payments (
    payment_id INTEGER PRIMARY KEY AUTOINCREMENT,
    invoice_id INTEGER NOT NULL,
    payment_date TEXT NOT NULL,
    amount REAL NOT NULL CHECK (amount > 0),
    payment_mode TEXT NOT NULL CHECK (payment_mode IN ('NEFT', 'RTGS', 'IMPS', 'UPI', 'CHEQUE', 'CARD', 'CASH')),
    reference_no TEXT,
    remarks TEXT,
    created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),
    FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE
);

-- Helpful Indexes for Reporting & Lookups
CREATE INDEX IF NOT EXISTS idx_invoices_client ON invoices(client_id);
CREATE INDEX IF NOT EXISTS idx_invoices_date ON invoices(invoice_date);
CREATE INDEX IF NOT EXISTS idx_invoices_status ON invoices(payment_status);
CREATE INDEX IF NOT EXISTS idx_items_invoice ON invoice_items(invoice_id);
CREATE INDEX IF NOT EXISTS idx_items_slab ON invoice_items(slab_id);
CREATE INDEX IF NOT EXISTS idx_payments_invoice ON payments(invoice_id);

-- ============================================================================
-- Seed Data
-- ============================================================================

INSERT OR IGNORE INTO company_profile (
    id, company_name, gstin, pan, state_name, state_code, address, phone, email, bank_name, account_no, ifsc_code
) VALUES (
    1,
    'Apex FinTech & Advisory Pvt. Ltd.',
    '27AABCA1234F1Z5',
    'AABCA1234F',
    'Maharashtra',
    '27',
    '402, Nariman Point Business Hub, Mumbai - 400021',
    '+91-22-40128899',
    'billing@apexfintech.in',
    'State Bank of India',
    '30987654321',
    'SBIN0000300'
);

INSERT OR IGNORE INTO tax_slabs (slab_name, gst_rate, cgst_rate, sgst_rate, igst_rate, hsn_sac_code, category, description, is_active) VALUES
('GST 0% (Exempt)', 0.0, 0.0, 0.0, 0.0, '9993', 'Exempt Services', 'Zero-rated financial / educational / essential goods & services', 1),
('GST 5% (Essential)', 5.0, 2.5, 2.5, 5.0, '9965', 'Logistics & Essentials', 'Transport, essential commodities, and basic advisory services', 1),
('GST 12% (Standard-Low)', 12.0, 6.0, 6.0, 12.0, '8523', 'Software & Packaged Goods', 'Packaged software licenses, business stationery, and allied goods', 1),
('GST 18% (Financial & IT)', 18.0, 9.0, 9.0, 18.0, '9971', 'Banking & Financial Services', 'Banking fees, fintech consulting, audit, cloud & IT services', 1),
('GST 28% (Luxury & Capital)', 28.0, 14.0, 14.0, 28.0, '8703', 'High-Value Capital Goods', 'Luxury equipment, automobiles, and demerit goods', 1);

INSERT OR IGNORE INTO clients (client_name, business_name, gstin, pan, email, phone, address, city, state_name, state_code, client_type) VALUES
('Rajesh Sharma', 'Sharma Capital Markets Ltd.', '27AAACS4567K1Z2', 'AAACS4567K', 'accounts@sharmacapital.in', '9820112233', '14, Dalal Street, Fort', 'Mumbai', 'Maharashtra', '27', 'B2B'),
('Priya Nair', 'Nair Microfinance Solutions', '29AAACN7890L1Z8', 'AAACN7890L', 'finance@nairmicro.in', '9845098765', '88, MG Road, Indiranagar', 'Bengaluru', 'Karnataka', '29', 'B2B'),
('Vikram Mehta', 'Mehta Wealth Advisors', '07AABCM2345D1Z1', 'AABCM2345D', 'billing@mehtawealth.com', '9811223344', '210, Connaught Place', 'New Delhi', 'Delhi', '07', 'B2B'),
('Ananya Desai', 'Desai Retail & Traders', '24AABCD9012M1Z4', 'AABCD9012M', 'ananya@desaitraders.in', '9898776655', '45, CG Road, Navrangpura', 'Ahmedabad', 'Gujarat', '24', 'B2B'),
('Karan Malhotra', 'Individual Retail Client', NULL, 'ABCPM5544E', 'karan.m@gmail.com', '9765432109', '12, Koregaon Park', 'Pune', 'Maharashtra', '27', 'B2C');

INSERT OR IGNORE INTO invoices (
    invoice_id, invoice_number, client_id, invoice_date, due_date, supply_type, place_of_supply,
    subtotal, total_discount, taxable_amount, total_cgst, total_sgst, total_igst, total_tax, grand_total, paid_amount, payment_status, notes
) VALUES
(1, 'INV-2026-0001', 1, '2026-12-01', '2026-12-15', 'INTRA_STATE', '27-Maharashtra',
 50000.00, 0.00, 50000.00, 4500.00, 4500.00, 0.00, 9000.00, 59000.00, 59000.00, 'PAID', 'Q4 Financial Compliance & Audit'),
(2, 'INV-2026-0002', 2, '2026-12-03', '2026-12-18', 'INTER_STATE', '29-Karnataka',
 100000.00, 0.00, 100000.00, 0.00, 0.00, 16800.00, 16800.00, 116800.00, 50000.00, 'PARTIAL', 'Core Banking Integration Milestone 1'),
(3, 'INV-2026-0003', 3, '2026-12-05', '2026-12-20', 'INTER_STATE', '07-Delhi',
 35000.00, 0.00, 35000.00, 0.00, 0.00, 6300.00, 6300.00, 41300.00, 0.00, 'UNPAID', 'Wealth Advisory Portal Setup');

INSERT OR IGNORE INTO invoice_items (
    item_id, invoice_id, slab_id, item_description, hsn_sac_code, quantity, unit, unit_price,
    discount_amount, taxable_value, gst_rate, cgst_amount, sgst_amount, igst_amount, line_total
) VALUES
(1, 1, 4, 'Financial Risk Audit & Advisory', '9971', 1, 'Service', 50000.00, 0.00, 50000.00, 18.0, 4500.00, 4500.00, 0.00, 59000.00),
(2, 2, 4, 'Core Banking API Integration', '9971', 1, 'Project', 80000.00, 0.00, 80000.00, 18.0, 0.00, 0.00, 14400.00, 94400.00),
(3, 2, 3, 'Accounting Software License', '8523', 2, 'License', 10000.00, 0.00, 20000.00, 12.0, 0.00, 0.00, 2400.00, 22400.00),
(4, 3, 4, 'Portfolio Analytics Setup', '9971', 1, 'Service', 35000.00, 0.00, 35000.00, 18.0, 0.00, 0.00, 6300.00, 41300.00);

INSERT OR IGNORE INTO payments (
    payment_id, invoice_id, payment_date, amount, payment_mode, reference_no, remarks
) VALUES
(1, 1, '2026-12-02', 59000.00, 'NEFT', 'NEFT261202001928', 'Full invoice settlement received'),
(2, 2, '2026-12-04', 50000.00, 'RTGS', 'RTGS261204882104', 'Advance 50k milestone payment');

```

## src/com/gstbilling/dao/ClientDao.java
```java
package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the {@code clients} table (Full CRUD + Search).
 */
public class ClientDao {

    public List<Client> findAll(String searchQuery) throws SQLException {
        List<Client> list = new ArrayList<>();
        boolean hasQuery = searchQuery != null && !searchQuery.trim().isEmpty();
        String sql = "SELECT * FROM clients "
                + (hasQuery ? "WHERE lower(client_name) LIKE ? OR lower(coalesce(business_name,'')) LIKE ? OR lower(coalesce(gstin,'')) LIKE ? OR lower(state_name) LIKE ? " : "")
                + "ORDER BY client_id DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasQuery) {
                String pattern = "%" + searchQuery.trim().toLowerCase() + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Client findById(int clientId) throws SQLException {
        String sql = "SELECT * FROM clients WHERE client_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public int insert(Client c) throws SQLException {
        String sql = "INSERT INTO clients (client_name, business_name, gstin, pan, email, phone, address, city, state_name, state_code, client_type) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, c);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    c.setClientId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void update(Client c) throws SQLException {
        String sql = "UPDATE clients SET client_name=?, business_name=?, gstin=?, pan=?, email=?, phone=?, "
                + "address=?, city=?, state_name=?, state_code=?, client_type=? WHERE client_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, c);
            ps.setInt(12, c.getClientId());
            ps.executeUpdate();
        }
    }

    public void delete(int clientId) throws SQLException {
        String sql = "DELETE FROM clients WHERE client_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            ps.executeUpdate();
        }
    }

    private void bindParams(PreparedStatement ps, Client c) throws SQLException {
        ps.setString(1, c.getClientName());
        ps.setString(2, emptyToNull(c.getBusinessName()));
        String gstin = emptyToNull(c.getGstin());
        if (gstin == null) {
            ps.setNull(3, Types.VARCHAR);
        } else {
            ps.setString(3, gstin.toUpperCase());
        }
        ps.setString(4, emptyToNull(c.getPan()));
        ps.setString(5, emptyToNull(c.getEmail()));
        ps.setString(6, c.getPhone());
        ps.setString(7, c.getAddress());
        ps.setString(8, emptyToNull(c.getCity()));
        ps.setString(9, c.getStateName());
        ps.setString(10, c.getStateCode());
        ps.setString(11, c.getClientType());
    }

    private String emptyToNull(String val) {
        if (val == null || val.trim().isEmpty()) {
            return null;
        }
        return val.trim();
    }

    private Client mapRow(ResultSet rs) throws SQLException {
        Client c = new Client();
        c.setClientId(rs.getInt("client_id"));
        c.setClientName(rs.getString("client_name"));
        c.setBusinessName(rs.getString("business_name"));
        c.setGstin(rs.getString("gstin"));
        c.setPan(rs.getString("pan"));
        c.setEmail(rs.getString("email"));
        c.setPhone(rs.getString("phone"));
        c.setAddress(rs.getString("address"));
        c.setCity(rs.getString("city"));
        c.setStateName(rs.getString("state_name"));
        c.setStateCode(rs.getString("state_code"));
        c.setClientType(rs.getString("client_type"));
        c.setCreatedAt(rs.getString("created_at"));
        return c;
    }
}

```

## src/com/gstbilling/dao/CompanyProfileDao.java
```java
package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.CompanyProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * JDBC Data Access Object for the seller {@code company_profile}.
 */
public class CompanyProfileDao {

    public CompanyProfile getProfile() throws SQLException {
        String sql = "SELECT id, company_name, gstin, pan, state_name, state_code, address, phone, email, bank_name, account_no, ifsc_code "
                + "FROM company_profile WHERE id = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                CompanyProfile p = new CompanyProfile();
                p.setId(rs.getInt("id"));
                p.setCompanyName(rs.getString("company_name"));
                p.setGstin(rs.getString("gstin"));
                p.setPan(rs.getString("pan"));
                p.setStateName(rs.getString("state_name"));
                p.setStateCode(rs.getString("state_code"));
                p.setAddress(rs.getString("address"));
                p.setPhone(rs.getString("phone"));
                p.setEmail(rs.getString("email"));
                p.setBankName(rs.getString("bank_name"));
                p.setAccountNo(rs.getString("account_no"));
                p.setIfscCode(rs.getString("ifsc_code"));
                return p;
            }
        }
        return null;
    }

    public void updateProfile(CompanyProfile p) throws SQLException {
        String sql = "UPDATE company_profile SET company_name=?, gstin=?, pan=?, state_name=?, state_code=?, "
                + "address=?, phone=?, email=?, bank_name=?, account_no=?, ifsc_code=? WHERE id=1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getCompanyName());
            ps.setString(2, p.getGstin());
            ps.setString(3, p.getPan());
            ps.setString(4, p.getStateName());
            ps.setString(5, p.getStateCode());
            ps.setString(6, p.getAddress());
            ps.setString(7, p.getPhone());
            ps.setString(8, p.getEmail());
            ps.setString(9, p.getBankName());
            ps.setString(10, p.getAccountNo());
            ps.setString(11, p.getIfscCode());
            ps.executeUpdate();
        }
    }
}

```

## src/com/gstbilling/dao/InvoiceDao.java
```java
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

```

## src/com/gstbilling/dao/PaymentDao.java
```java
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

```

## src/com/gstbilling/dao/TaxSlabDao.java
```java
package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.TaxSlab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the {@code tax_slabs} table (Full CRUD).
 */
public class TaxSlabDao {

    public List<TaxSlab> findAll(boolean activeOnly) throws SQLException {
        List<TaxSlab> list = new ArrayList<>();
        String sql = "SELECT * FROM tax_slabs "
                + (activeOnly ? "WHERE is_active = 1 " : "")
                + "ORDER BY gst_rate ASC, slab_id ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int insert(TaxSlab s) throws SQLException {
        String sql = "INSERT INTO tax_slabs (slab_name, gst_rate, cgst_rate, sgst_rate, igst_rate, hsn_sac_code, category, description, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, s);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    s.setSlabId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void update(TaxSlab s) throws SQLException {
        String sql = "UPDATE tax_slabs SET slab_name=?, gst_rate=?, cgst_rate=?, sgst_rate=?, igst_rate=?, "
                + "hsn_sac_code=?, category=?, description=?, is_active=? WHERE slab_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, s);
            ps.setInt(10, s.getSlabId());
            ps.executeUpdate();
        }
    }

    public void delete(int slabId) throws SQLException {
        String sql = "DELETE FROM tax_slabs WHERE slab_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slabId);
            ps.executeUpdate();
        }
    }

    private void bindParams(PreparedStatement ps, TaxSlab s) throws SQLException {
        double rate = s.getGstRate();
        ps.setString(1, s.getSlabName());
        ps.setDouble(2, rate);
        ps.setDouble(3, rate / 2.0);
        ps.setDouble(4, rate / 2.0);
        ps.setDouble(5, rate);
        ps.setString(6, s.getHsnSacCode());
        ps.setString(7, s.getCategory());
        ps.setString(8, s.getDescription());
        ps.setInt(9, s.isActive() ? 1 : 0);
    }

    private TaxSlab mapRow(ResultSet rs) throws SQLException {
        TaxSlab s = new TaxSlab();
        s.setSlabId(rs.getInt("slab_id"));
        s.setSlabName(rs.getString("slab_name"));
        s.setGstRate(rs.getDouble("gst_rate"));
        s.setCgstRate(rs.getDouble("cgst_rate"));
        s.setSgstRate(rs.getDouble("sgst_rate"));
        s.setIgstRate(rs.getDouble("igst_rate"));
        s.setHsnSacCode(rs.getString("hsn_sac_code"));
        s.setCategory(rs.getString("category"));
        s.setDescription(rs.getString("description"));
        s.setActive(rs.getInt("is_active") == 1);
        return s;
    }
}

```

## src/com/gstbilling/db/DatabaseManager.java
```java
package com.gstbilling.db;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Central JDBC connection manager for SQLite.
 * Ensures foreign key enforcement, initializes all tables on startup,
 * and seeds default Banking & Finance sample data if the database is empty.
 */
public final class DatabaseManager {
    private static final String DB_DIR = "data";
    private static final String DB_FILE = DB_DIR + File.separator + "gst_billing.db";
    private static String jdbcUrl = "jdbc:sqlite:" + DB_FILE;

    private DatabaseManager() {}

    /**
     * Allows overriding the JDBC URL (useful for automated tests).
     */
    public static void setJdbcUrl(String url) {
        jdbcUrl = url;
    }

    public static String getJdbcUrl() {
        return jdbcUrl;
    }

    public static Connection getConnection() throws SQLException {
        if (jdbcUrl.startsWith("jdbc:sqlite:") && !jdbcUrl.equals("jdbc:sqlite::memory:")) {
            File dir = new File(DB_DIR);
            if (!dir.exists()) {
                dir.mkdirs();
            }
        }
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON;");
        }
        return conn;
    }

    public static void initializeDatabase() throws SQLException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException e) {
            throw new SQLException("SQLite JDBC driver not found on classpath. Add sqlite-jdbc JAR to lib/.", e);
        }

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS company_profile ("
                    + "id INTEGER PRIMARY KEY CHECK (id = 1),"
                    + "company_name TEXT NOT NULL,"
                    + "gstin TEXT NOT NULL,"
                    + "pan TEXT,"
                    + "state_name TEXT NOT NULL,"
                    + "state_code TEXT NOT NULL,"
                    + "address TEXT NOT NULL,"
                    + "phone TEXT,"
                    + "email TEXT,"
                    + "bank_name TEXT,"
                    + "account_no TEXT,"
                    + "ifsc_code TEXT"
                    + ");");

            stmt.execute("CREATE TABLE IF NOT EXISTS clients ("
                    + "client_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "client_name TEXT NOT NULL,"
                    + "business_name TEXT,"
                    + "gstin TEXT UNIQUE,"
                    + "pan TEXT,"
                    + "email TEXT,"
                    + "phone TEXT NOT NULL,"
                    + "address TEXT NOT NULL,"
                    + "city TEXT,"
                    + "state_name TEXT NOT NULL,"
                    + "state_code TEXT NOT NULL,"
                    + "client_type TEXT NOT NULL DEFAULT 'B2B' CHECK (client_type IN ('B2B', 'B2C')),"
                    + "created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime'))"
                    + ");");

            stmt.execute("CREATE TABLE IF NOT EXISTS tax_slabs ("
                    + "slab_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "slab_name TEXT NOT NULL UNIQUE,"
                    + "gst_rate REAL NOT NULL CHECK (gst_rate >= 0 AND gst_rate <= 100),"
                    + "cgst_rate REAL NOT NULL,"
                    + "sgst_rate REAL NOT NULL,"
                    + "igst_rate REAL NOT NULL,"
                    + "hsn_sac_code TEXT NOT NULL,"
                    + "category TEXT NOT NULL,"
                    + "description TEXT,"
                    + "is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0, 1))"
                    + ");");

            stmt.execute("CREATE TABLE IF NOT EXISTS invoices ("
                    + "invoice_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "invoice_number TEXT NOT NULL UNIQUE,"
                    + "client_id INTEGER NOT NULL,"
                    + "invoice_date TEXT NOT NULL,"
                    + "due_date TEXT NOT NULL,"
                    + "supply_type TEXT NOT NULL CHECK (supply_type IN ('INTRA_STATE', 'INTER_STATE')),"
                    + "place_of_supply TEXT NOT NULL,"
                    + "subtotal REAL NOT NULL DEFAULT 0.0,"
                    + "total_discount REAL NOT NULL DEFAULT 0.0,"
                    + "taxable_amount REAL NOT NULL DEFAULT 0.0,"
                    + "total_cgst REAL NOT NULL DEFAULT 0.0,"
                    + "total_sgst REAL NOT NULL DEFAULT 0.0,"
                    + "total_igst REAL NOT NULL DEFAULT 0.0,"
                    + "total_tax REAL NOT NULL DEFAULT 0.0,"
                    + "grand_total REAL NOT NULL DEFAULT 0.0,"
                    + "paid_amount REAL NOT NULL DEFAULT 0.0,"
                    + "payment_status TEXT NOT NULL DEFAULT 'UNPAID' CHECK (payment_status IN ('UNPAID', 'PARTIAL', 'PAID', 'CANCELLED')),"
                    + "notes TEXT,"
                    + "created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),"
                    + "FOREIGN KEY (client_id) REFERENCES clients(client_id) ON DELETE RESTRICT"
                    + ");");

            stmt.execute("CREATE TABLE IF NOT EXISTS invoice_items ("
                    + "item_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "invoice_id INTEGER NOT NULL,"
                    + "slab_id INTEGER NOT NULL,"
                    + "item_description TEXT NOT NULL,"
                    + "hsn_sac_code TEXT NOT NULL,"
                    + "quantity REAL NOT NULL CHECK (quantity > 0),"
                    + "unit TEXT NOT NULL DEFAULT 'Nos',"
                    + "unit_price REAL NOT NULL CHECK (unit_price >= 0),"
                    + "discount_amount REAL NOT NULL DEFAULT 0.0 CHECK (discount_amount >= 0),"
                    + "taxable_value REAL NOT NULL,"
                    + "gst_rate REAL NOT NULL,"
                    + "cgst_amount REAL NOT NULL DEFAULT 0.0,"
                    + "sgst_amount REAL NOT NULL DEFAULT 0.0,"
                    + "igst_amount REAL NOT NULL DEFAULT 0.0,"
                    + "line_total REAL NOT NULL,"
                    + "FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE,"
                    + "FOREIGN KEY (slab_id) REFERENCES tax_slabs(slab_id) ON DELETE RESTRICT"
                    + ");");

            stmt.execute("CREATE TABLE IF NOT EXISTS payments ("
                    + "payment_id INTEGER PRIMARY KEY AUTOINCREMENT,"
                    + "invoice_id INTEGER NOT NULL,"
                    + "payment_date TEXT NOT NULL,"
                    + "amount REAL NOT NULL CHECK (amount > 0),"
                    + "payment_mode TEXT NOT NULL CHECK (payment_mode IN ('NEFT', 'RTGS', 'IMPS', 'UPI', 'CHEQUE', 'CARD', 'CASH')),"
                    + "reference_no TEXT,"
                    + "remarks TEXT,"
                    + "created_at TEXT NOT NULL DEFAULT (datetime('now', 'localtime')),"
                    + "FOREIGN KEY (invoice_id) REFERENCES invoices(invoice_id) ON DELETE CASCADE"
                    + ");");

            stmt.execute("CREATE INDEX IF NOT EXISTS idx_invoices_client ON invoices(client_id);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_invoices_date ON invoices(invoice_date);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_invoices_status ON invoices(payment_status);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_items_invoice ON invoice_items(invoice_id);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_items_slab ON invoice_items(slab_id);");
            stmt.execute("CREATE INDEX IF NOT EXISTS idx_payments_invoice ON payments(invoice_id);");

            seedInitialData(stmt);
        }
    }

    private static void seedInitialData(Statement stmt) throws SQLException {
        stmt.execute("INSERT OR IGNORE INTO company_profile ("
                + "id, company_name, gstin, pan, state_name, state_code, address, phone, email, bank_name, account_no, ifsc_code"
                + ") VALUES ("
                + "1, 'Apex FinTech & Advisory Pvt. Ltd.', '27AABCA1234F1Z5', 'AABCA1234F', 'Maharashtra', '27',"
                + "'402, Nariman Point Business Hub, Mumbai - 400021', '+91-22-40128899', 'billing@apexfintech.in',"
                + "'State Bank of India', '30987654321', 'SBIN0000300'"
                + ");");

        stmt.execute("INSERT OR IGNORE INTO tax_slabs (slab_name, gst_rate, cgst_rate, sgst_rate, igst_rate, hsn_sac_code, category, description, is_active) VALUES "
                + "('GST 0% (Exempt)', 0.0, 0.0, 0.0, 0.0, '9993', 'Exempt Services', 'Zero-rated financial / educational / essential goods & services', 1),"
                + "('GST 5% (Essential)', 5.0, 2.5, 2.5, 5.0, '9965', 'Logistics & Essentials', 'Transport, essential commodities, and basic advisory services', 1),"
                + "('GST 12% (Standard-Low)', 12.0, 6.0, 6.0, 12.0, '8523', 'Software & Packaged Goods', 'Packaged software licenses, business stationery, and allied goods', 1),"
                + "('GST 18% (Financial & IT)', 18.0, 9.0, 9.0, 18.0, '9971', 'Banking & Financial Services', 'Banking fees, fintech consulting, audit, cloud & IT services', 1),"
                + "('GST 28% (Luxury & Capital)', 28.0, 14.0, 14.0, 28.0, '8703', 'High-Value Capital Goods', 'Luxury equipment, automobiles, and demerit goods', 1);");

        stmt.execute("INSERT OR IGNORE INTO clients (client_id, client_name, business_name, gstin, pan, email, phone, address, city, state_name, state_code, client_type) VALUES "
                + "(1, 'Rajesh Sharma', 'Sharma Capital Markets Ltd.', '27AAACS4567K1Z2', 'AAACS4567K', 'accounts@sharmacapital.in', '9820112233', '14, Dalal Street, Fort', 'Mumbai', 'Maharashtra', '27', 'B2B'),"
                + "(2, 'Priya Nair', 'Nair Microfinance Solutions', '29AAACN7890L1Z8', 'AAACN7890L', 'finance@nairmicro.in', '9845098765', '88, MG Road, Indiranagar', 'Bengaluru', 'Karnataka', '29', 'B2B'),"
                + "(3, 'Vikram Mehta', 'Mehta Wealth Advisors', '07AABCM2345D1Z1', 'AABCM2345D', 'billing@mehtawealth.com', '9811223344', '210, Connaught Place', 'New Delhi', 'Delhi', '07', 'B2B'),"
                + "(4, 'Ananya Desai', 'Desai Retail & Traders', '24AABCD9012M1Z4', 'AABCD9012M', 'ananya@desaitraders.in', '9898776655', '45, CG Road, Navrangpura', 'Ahmedabad', 'Gujarat', '24', 'B2B'),"
                + "(5, 'Karan Malhotra', 'Individual Retail Client', NULL, 'ABCPM5544E', 'karan.m@gmail.com', '9765432109', '12, Koregaon Park', 'Pune', 'Maharashtra', '27', 'B2C');");

        stmt.execute("INSERT OR IGNORE INTO invoices ("
                + "invoice_id, invoice_number, client_id, invoice_date, due_date, supply_type, place_of_supply,"
                + "subtotal, total_discount, taxable_amount, total_cgst, total_sgst, total_igst, total_tax, grand_total, paid_amount, payment_status, notes"
                + ") VALUES "
                + "(1, 'INV-2026-0001', 1, '2026-12-01', '2026-12-15', 'INTRA_STATE', '27-Maharashtra', 50000.00, 0.00, 50000.00, 4500.00, 4500.00, 0.00, 9000.00, 59000.00, 59000.00, 'PAID', 'Q4 Financial Compliance & Audit'),"
                + "(2, 'INV-2026-0002', 2, '2026-12-03', '2026-12-18', 'INTER_STATE', '29-Karnataka', 100000.00, 0.00, 100000.00, 0.00, 0.00, 16800.00, 16800.00, 116800.00, 50000.00, 'PARTIAL', 'Core Banking Integration Milestone 1'),"
                + "(3, 'INV-2026-0003', 3, '2026-12-05', '2026-12-20', 'INTER_STATE', '07-Delhi', 35000.00, 0.00, 35000.00, 0.00, 0.00, 6300.00, 6300.00, 41300.00, 0.00, 'UNPAID', 'Wealth Advisory Portal Setup');");

        stmt.execute("INSERT OR IGNORE INTO invoice_items ("
                + "item_id, invoice_id, slab_id, item_description, hsn_sac_code, quantity, unit, unit_price,"
                + "discount_amount, taxable_value, gst_rate, cgst_amount, sgst_amount, igst_amount, line_total"
                + ") VALUES "
                + "(1, 1, 4, 'Financial Risk Audit & Advisory', '9971', 1, 'Service', 50000.00, 0.00, 50000.00, 18.0, 4500.00, 4500.00, 0.00, 59000.00),"
                + "(2, 2, 4, 'Core Banking API Integration', '9971', 1, 'Project', 80000.00, 0.00, 80000.00, 18.0, 0.00, 0.00, 14400.00, 94400.00),"
                + "(3, 2, 3, 'Accounting Software License', '8523', 2, 'License', 10000.00, 0.00, 20000.00, 12.0, 0.00, 0.00, 2400.00, 22400.00),"
                + "(4, 3, 4, 'Portfolio Analytics Setup', '9971', 1, 'Service', 35000.00, 0.00, 35000.00, 18.0, 0.00, 0.00, 6300.00, 41300.00);");

        stmt.execute("INSERT OR IGNORE INTO payments ("
                + "payment_id, invoice_id, payment_date, amount, payment_mode, reference_no, remarks"
                + ") VALUES "
                + "(1, 1, '2026-12-02', 59000.00, 'NEFT', 'NEFT261202001928', 'Full invoice settlement received'),"
                + "(2, 2, '2026-12-04', 50000.00, 'RTGS', 'RTGS261204882104', 'Advance 50k milestone payment');");
    }
}

```

## src/com/gstbilling/Main.java
```java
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

```

## src/com/gstbilling/model/Client.java
```java
package com.gstbilling.model;

/**
 * Represents a customer/client record stored in the {@code clients} table.
 */
public class Client {
    private int clientId;
    private String clientName;
    private String businessName;
    private String gstin;
    private String pan;
    private String email;
    private String phone;
    private String address;
    private String city;
    private String stateName;
    private String stateCode;
    private String clientType; // B2B or B2C
    private String createdAt;

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }

    public String getPan() { return pan; }
    public void setPan(String pan) { this.pan = pan; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getStateName() { return stateName; }
    public void setStateName(String stateName) { this.stateName = stateName; }

    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }

    public String getClientType() { return clientType; }
    public void setClientType(String clientType) { this.clientType = clientType; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getDisplayLabel() {
        String title = (businessName != null && !businessName.trim().isEmpty())
                ? businessName + " (" + clientName + ")"
                : clientName;
        return title + " [" + stateCode + "-" + stateName + "]";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}

```

## src/com/gstbilling/model/CompanyProfile.java
```java
package com.gstbilling.model;

/**
 * Seller organization profile used to determine intra-state vs. inter-state GST
 * and populate header/bank details on tax invoices.
 */
public class CompanyProfile {
    private int id = 1;
    private String companyName;
    private String gstin;
    private String pan;
    private String stateName;
    private String stateCode;
    private String address;
    private String phone;
    private String email;
    private String bankName;
    private String accountNo;
    private String ifscCode;

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }

    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }

    public String getPan() { return pan; }
    public void setPan(String pan) { this.pan = pan; }

    public String getStateName() { return stateName; }
    public void setStateName(String stateName) { this.stateName = stateName; }

    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getBankName() { return bankName; }
    public void setBankName(String bankName) { this.bankName = bankName; }

    public String getAccountNo() { return accountNo; }
    public void setAccountNo(String accountNo) { this.accountNo = accountNo; }

    public String getIfscCode() { return ifscCode; }
    public void setIfscCode(String ifscCode) { this.ifscCode = ifscCode; }
}

```

## src/com/gstbilling/model/GstReportSummary.java
```java
package com.gstbilling.model;

/**
 * Aggregated GST metrics used for Dashboard KPIs and Slab/Client summary reports.
 */
public class GstReportSummary {
    private String label;
    private double rate;
    private int count;
    private double taxableValue;
    private double cgst;
    private double sgst;
    private double igst;
    private double totalTax;
    private double totalAmount;

    public String getLabel() { return label; }
    public void setLabel(String label) { this.label = label; }

    public double getRate() { return rate; }
    public void setRate(double rate) { this.rate = rate; }

    public int getCount() { return count; }
    public void setCount(int count) { this.count = count; }

    public double getTaxableValue() { return taxableValue; }
    public void setTaxableValue(double taxableValue) { this.taxableValue = taxableValue; }

    public double getCgst() { return cgst; }
    public void setCgst(double cgst) { this.cgst = cgst; }

    public double getSgst() { return sgst; }
    public void setSgst(double sgst) { this.sgst = sgst; }

    public double getIgst() { return igst; }
    public void setIgst(double igst) { this.igst = igst; }

    public double getTotalTax() { return totalTax; }
    public void setTotalTax(double totalTax) { this.totalTax = totalTax; }

    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
}

```

## src/com/gstbilling/model/Invoice.java
```java
package com.gstbilling.model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a GST Tax Invoice stored in the {@code invoices} table.
 */
public class Invoice {
    private int invoiceId;
    private String invoiceNumber;
    private int clientId;
    private String clientDisplayName;
    private String clientGstin;
    private String invoiceDate;
    private String dueDate;
    private String supplyType; // INTRA_STATE or INTER_STATE
    private String placeOfSupply;
    private double subtotal;
    private double totalDiscount;
    private double taxableAmount;
    private double totalCgst;
    private double totalSgst;
    private double totalIgst;
    private double totalTax;
    private double grandTotal;
    private double paidAmount;
    private String paymentStatus; // UNPAID, PARTIAL, PAID, CANCELLED
    private String notes;
    private String createdAt;
    private List<InvoiceItem> items = new ArrayList<>();

    public int getInvoiceId() { return invoiceId; }
    public void setInvoiceId(int invoiceId) { this.invoiceId = invoiceId; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public String getClientDisplayName() { return clientDisplayName; }
    public void setClientDisplayName(String clientDisplayName) { this.clientDisplayName = clientDisplayName; }

    public String getClientGstin() { return clientGstin; }
    public void setClientGstin(String clientGstin) { this.clientGstin = clientGstin; }

    public String getInvoiceDate() { return invoiceDate; }
    public void setInvoiceDate(String invoiceDate) { this.invoiceDate = invoiceDate; }

    public String getDueDate() { return dueDate; }
    public void setDueDate(String dueDate) { this.dueDate = dueDate; }

    public String getSupplyType() { return supplyType; }
    public void setSupplyType(String supplyType) { this.supplyType = supplyType; }

    public String getPlaceOfSupply() { return placeOfSupply; }
    public void setPlaceOfSupply(String placeOfSupply) { this.placeOfSupply = placeOfSupply; }

    public double getSubtotal() { return subtotal; }
    public void setSubtotal(double subtotal) { this.subtotal = subtotal; }

    public double getTotalDiscount() { return totalDiscount; }
    public void setTotalDiscount(double totalDiscount) { this.totalDiscount = totalDiscount; }

    public double getTaxableAmount() { return taxableAmount; }
    public void setTaxableAmount(double taxableAmount) { this.taxableAmount = taxableAmount; }

    public double getTotalCgst() { return totalCgst; }
    public void setTotalCgst(double totalCgst) { this.totalCgst = totalCgst; }

    public double getTotalSgst() { return totalSgst; }
    public void setTotalSgst(double totalSgst) { this.totalSgst = totalSgst; }

    public double getTotalIgst() { return totalIgst; }
    public void setTotalIgst(double totalIgst) { this.totalIgst = totalIgst; }

    public double getTotalTax() { return totalTax; }
    public void setTotalTax(double totalTax) { this.totalTax = totalTax; }

    public double getGrandTotal() { return grandTotal; }
    public void setGrandTotal(double grandTotal) { this.grandTotal = grandTotal; }

    public double getPaidAmount() { return paidAmount; }
    public void setPaidAmount(double paidAmount) { this.paidAmount = paidAmount; }

    public double getBalanceDue() {
        return Math.max(0.0, Math.round((grandTotal - paidAmount) * 100.0) / 100.0);
    }

    public String getPaymentStatus() { return paymentStatus; }
    public void setPaymentStatus(String paymentStatus) { this.paymentStatus = paymentStatus; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public List<InvoiceItem> getItems() { return items; }
    public void setItems(List<InvoiceItem> items) { this.items = items; }
}

```

## src/com/gstbilling/model/InvoiceItem.java
```java
package com.gstbilling.model;

/**
 * Line item inside an invoice, linked to a {@link TaxSlab}.
 */
public class InvoiceItem {
    private int itemId;
    private int invoiceId;
    private int slabId;
    private String slabName;
    private String itemDescription;
    private String hsnSacCode;
    private double quantity;
    private String unit;
    private double unitPrice;
    private double discountAmount;
    private double taxableValue;
    private double gstRate;
    private double cgstAmount;
    private double sgstAmount;
    private double igstAmount;
    private double lineTotal;

    public int getItemId() { return itemId; }
    public void setItemId(int itemId) { this.itemId = itemId; }

    public int getInvoiceId() { return invoiceId; }
    public void setInvoiceId(int invoiceId) { this.invoiceId = invoiceId; }

    public int getSlabId() { return slabId; }
    public void setSlabId(int slabId) { this.slabId = slabId; }

    public String getSlabName() { return slabName; }
    public void setSlabName(String slabName) { this.slabName = slabName; }

    public String getItemDescription() { return itemDescription; }
    public void setItemDescription(String itemDescription) { this.itemDescription = itemDescription; }

    public String getHsnSacCode() { return hsnSacCode; }
    public void setHsnSacCode(String hsnSacCode) { this.hsnSacCode = hsnSacCode; }

    public double getQuantity() { return quantity; }
    public void setQuantity(double quantity) { this.quantity = quantity; }

    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }

    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }

    public double getDiscountAmount() { return discountAmount; }
    public void setDiscountAmount(double discountAmount) { this.discountAmount = discountAmount; }

    public double getTaxableValue() { return taxableValue; }
    public void setTaxableValue(double taxableValue) { this.taxableValue = taxableValue; }

    public double getGstRate() { return gstRate; }
    public void setGstRate(double gstRate) { this.gstRate = gstRate; }

    public double getCgstAmount() { return cgstAmount; }
    public void setCgstAmount(double cgstAmount) { this.cgstAmount = cgstAmount; }

    public double getSgstAmount() { return sgstAmount; }
    public void setSgstAmount(double sgstAmount) { this.sgstAmount = sgstAmount; }

    public double getIgstAmount() { return igstAmount; }
    public void setIgstAmount(double igstAmount) { this.igstAmount = igstAmount; }

    public double getLineTotal() { return lineTotal; }
    public void setLineTotal(double lineTotal) { this.lineTotal = lineTotal; }
}

```

## src/com/gstbilling/model/Payment.java
```java
package com.gstbilling.model;

/**
 * Payment settlement record in the {@code payments} table.
 */
public class Payment {
    private int paymentId;
    private int invoiceId;
    private String invoiceNumber;
    private String clientName;
    private String paymentDate;
    private double amount;
    private String paymentMode;
    private String referenceNo;
    private String remarks;
    private String createdAt;

    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int paymentId) { this.paymentId = paymentId; }

    public int getInvoiceId() { return invoiceId; }
    public void setInvoiceId(int invoiceId) { this.invoiceId = invoiceId; }

    public String getInvoiceNumber() { return invoiceNumber; }
    public void setInvoiceNumber(String invoiceNumber) { this.invoiceNumber = invoiceNumber; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getPaymentDate() { return paymentDate; }
    public void setPaymentDate(String paymentDate) { this.paymentDate = paymentDate; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getPaymentMode() { return paymentMode; }
    public void setPaymentMode(String paymentMode) { this.paymentMode = paymentMode; }

    public String getReferenceNo() { return referenceNo; }
    public void setReferenceNo(String referenceNo) { this.referenceNo = referenceNo; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }
}

```

## src/com/gstbilling/model/TaxSlab.java
```java
package com.gstbilling.model;

/**
 * Represents a GST rate slab stored in the {@code tax_slabs} table.
 */
public class TaxSlab {
    private int slabId;
    private String slabName;
    private double gstRate;
    private double cgstRate;
    private double sgstRate;
    private double igstRate;
    private String hsnSacCode;
    private String category;
    private String description;
    private boolean active = true;

    public int getSlabId() { return slabId; }
    public void setSlabId(int slabId) { this.slabId = slabId; }

    public String getSlabName() { return slabName; }
    public void setSlabName(String slabName) { this.slabName = slabName; }

    public double getGstRate() { return gstRate; }
    public void setGstRate(double gstRate) {
        this.gstRate = gstRate;
        this.cgstRate = gstRate / 2.0;
        this.sgstRate = gstRate / 2.0;
        this.igstRate = gstRate;
    }

    public double getCgstRate() { return cgstRate; }
    public void setCgstRate(double cgstRate) { this.cgstRate = cgstRate; }

    public double getSgstRate() { return sgstRate; }
    public void setSgstRate(double sgstRate) { this.sgstRate = sgstRate; }

    public double getIgstRate() { return igstRate; }
    public void setIgstRate(double igstRate) { this.igstRate = igstRate; }

    public String getHsnSacCode() { return hsnSacCode; }
    public void setHsnSacCode(String hsnSacCode) { this.hsnSacCode = hsnSacCode; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    @Override
    public String toString() {
        return String.format("%s (%.1f%% | HSN/SAC: %s)", slabName, gstRate, hsnSacCode);
    }
}

```

## src/com/gstbilling/service/GstCalculator.java
```java
package com.gstbilling.service;

import com.gstbilling.model.Invoice;
import com.gstbilling.model.InvoiceItem;
import com.gstbilling.model.TaxSlab;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Pure GST tax calculation and validation engine.
 * Applies CGST + SGST for intra-state supply and IGST for inter-state supply.
 */
public final class GstCalculator {

    private static final Pattern GSTIN_PATTERN =
            Pattern.compile("^[0-9]{2}[A-Z]{5}[0-9]{4}[A-Z]{1}[1-9A-Z]{1}Z[0-9A-Z]{1}$");

    private static final Map<String, String> INDIAN_STATES = new LinkedHashMap<>();

    static {
        INDIAN_STATES.put("01", "Jammu & Kashmir");
        INDIAN_STATES.put("02", "Himachal Pradesh");
        INDIAN_STATES.put("03", "Punjab");
        INDIAN_STATES.put("04", "Chandigarh");
        INDIAN_STATES.put("05", "Uttarakhand");
        INDIAN_STATES.put("06", "Haryana");
        INDIAN_STATES.put("07", "Delhi");
        INDIAN_STATES.put("08", "Rajasthan");
        INDIAN_STATES.put("09", "Uttar Pradesh");
        INDIAN_STATES.put("10", "Bihar");
        INDIAN_STATES.put("11", "Sikkim");
        INDIAN_STATES.put("12", "Arunachal Pradesh");
        INDIAN_STATES.put("18", "Assam");
        INDIAN_STATES.put("19", "West Bengal");
        INDIAN_STATES.put("20", "Jharkhand");
        INDIAN_STATES.put("21", "Odisha");
        INDIAN_STATES.put("22", "Chhattisgarh");
        INDIAN_STATES.put("23", "Madhya Pradesh");
        INDIAN_STATES.put("24", "Gujarat");
        INDIAN_STATES.put("27", "Maharashtra");
        INDIAN_STATES.put("29", "Karnataka");
        INDIAN_STATES.put("30", "Goa");
        INDIAN_STATES.put("32", "Kerala");
        INDIAN_STATES.put("33", "Tamil Nadu");
        INDIAN_STATES.put("36", "Telangana");
        INDIAN_STATES.put("37", "Andhra Pradesh");
    }

    private GstCalculator() {}

    public static Map<String, String> getIndianStates() {
        return INDIAN_STATES;
    }

    public static boolean isValidGstin(String gstin) {
        if (gstin == null || gstin.trim().isEmpty()) {
            return false;
        }
        return GSTIN_PATTERN.matcher(gstin.trim().toUpperCase()).matches();
    }

    public static boolean isIntraState(String sellerStateCode, String clientStateCode) {
        if (sellerStateCode == null || clientStateCode == null) {
            return true;
        }
        return sellerStateCode.trim().equalsIgnoreCase(clientStateCode.trim());
    }

    public static void computeLineItem(InvoiceItem item, TaxSlab slab, boolean intraState) {
        double gross = round2(item.getQuantity() * item.getUnitPrice());
        double discount = Math.min(gross, Math.max(0.0, round2(item.getDiscountAmount())));
        double taxable = round2(gross - discount);

        double gstRate = slab.getGstRate();
        double cgst = 0.0;
        double sgst = 0.0;
        double igst = 0.0;

        if (intraState) {
            cgst = round2(taxable * (gstRate / 2.0) / 100.0);
            sgst = round2(taxable * (gstRate / 2.0) / 100.0);
        } else {
            igst = round2(taxable * gstRate / 100.0);
        }

        item.setSlabId(slab.getSlabId());
        item.setSlabName(slab.getSlabName());
        if (item.getHsnSacCode() == null || item.getHsnSacCode().trim().isEmpty()) {
            item.setHsnSacCode(slab.getHsnSacCode());
        }
        item.setDiscountAmount(discount);
        item.setTaxableValue(taxable);
        item.setGstRate(gstRate);
        item.setCgstAmount(cgst);
        item.setSgstAmount(sgst);
        item.setIgstAmount(igst);
        item.setLineTotal(round2(taxable + cgst + sgst + igst));
    }

    public static void computeInvoiceTotals(Invoice invoice, boolean intraState) {
        double subtotal = 0.0;
        double discount = 0.0;
        double taxable = 0.0;
        double cgst = 0.0;
        double sgst = 0.0;
        double igst = 0.0;

        for (InvoiceItem item : invoice.getItems()) {
            subtotal += round2(item.getQuantity() * item.getUnitPrice());
            discount += item.getDiscountAmount();
            taxable += item.getTaxableValue();
            cgst += item.getCgstAmount();
            sgst += item.getSgstAmount();
            igst += item.getIgstAmount();
        }

        invoice.setSupplyType(intraState ? "INTRA_STATE" : "INTER_STATE");
        invoice.setSubtotal(round2(subtotal));
        invoice.setTotalDiscount(round2(discount));
        invoice.setTaxableAmount(round2(taxable));
        invoice.setTotalCgst(round2(cgst));
        invoice.setTotalSgst(round2(sgst));
        invoice.setTotalIgst(round2(igst));
        double totalTax = round2(cgst + sgst + igst);
        invoice.setTotalTax(totalTax);
        invoice.setGrandTotal(round2(taxable + totalTax));
    }

    public static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    public static String formatCurrency(double amount) {
        return String.format("Rs. %,.2f", amount);
    }

    public static String amountToWords(double amount) {
        long rupees = (long) Math.floor(amount);
        long paise = Math.round((amount - rupees) * 100);
        String words = convertNumberToIndianWords(rupees) + " Rupees";
        if (paise > 0) {
            words += " and " + convertNumberToIndianWords(paise) + " Paise";
        }
        return words + " Only";
    }

    private static final String[] UNITS = {
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine",
            "Ten", "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen",
            "Seventeen", "Eighteen", "Nineteen"
    };
    private static final String[] TENS = {
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
    };

    private static String convertNumberToIndianWords(long n) {
        if (n == 0) {
            return "Zero";
        }
        StringBuilder sb = new StringBuilder();
        if (n >= 10_000_000) {
            sb.append(convertNumberToIndianWords(n / 10_000_000)).append(" Crore ");
            n %= 10_000_000;
        }
        if (n >= 100_000) {
            sb.append(convertNumberToIndianWords(n / 100_000)).append(" Lakh ");
            n %= 100_000;
        }
        if (n >= 1000) {
            sb.append(convertNumberToIndianWords(n / 1000)).append(" Thousand ");
            n %= 1000;
        }
        if (n >= 100) {
            sb.append(UNITS[(int) (n / 100)]).append(" Hundred ");
            n %= 100;
        }
        if (n > 0) {
            if (n < 20) {
                sb.append(UNITS[(int) n]);
            } else {
                sb.append(TENS[(int) (n / 10)]);
                if (n % 10 > 0) {
                    sb.append(" ").append(UNITS[(int) (n % 10)]);
                }
            }
        }
        return sb.toString().trim();
    }
}

```

## src/com/gstbilling/service/InvoiceFormatter.java
```java
package com.gstbilling.service;

import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.InvoiceItem;

/**
 * Generates formatted HTML GST Tax Invoices suitable for Swing preview,
 * printing, and standalone HTML export.
 */
public final class InvoiceFormatter {

    private InvoiceFormatter() {}

    public static String toHtml(CompanyProfile company, Client client, Invoice inv) {
        StringBuilder sb = new StringBuilder();
        boolean isIntra = "INTRA_STATE".equalsIgnoreCase(inv.getSupplyType());

        sb.append("<html><head><style>");
        sb.append("body { font-family: 'Segoe UI', Arial, sans-serif; color: #1e293b; margin: 16px; font-size: 11px; }");
        sb.append(".box { border: 1px solid #cbd5e1; padding: 14px; }");
        sb.append(".header { background-color: #064e3b; color: #ffffff; padding: 12px 16px; }");
        sb.append(".header h1 { margin: 0; font-size: 18px; letter-spacing: 0.5px; }");
        sb.append(".header p { margin: 2px 0 0 0; font-size: 11px; color: #a7f3d0; }");
        sb.append("table { width: 100%; border-collapse: collapse; margin-top: 10px; }");
        sb.append("th, td { border: 1px solid #cbd5e1; padding: 6px 8px; }");
        sb.append("th { background-color: #d1fae5; color: #064e3b; text-align: left; font-weight: bold; }");
        sb.append(".num { text-align: right; }");
        sb.append(".meta td { border: none; padding: 3px 6px; vertical-align: top; }");
        sb.append(".summary { width: 48%; margin-left: 52%; margin-top: 10px; }");
        sb.append(".grand { background-color: #ecfdf5; font-weight: bold; font-size: 12px; }");
        sb.append(".badge { font-weight: bold; color: #0f766e; }");
        sb.append("</style></head><body>");

        sb.append("<div class='box'>");
        sb.append("<div class='header'>");
        sb.append("<h1>TAX INVOICE (GST)</h1>");
        sb.append("<p>").append(esc(company.getCompanyName())).append(" | GSTIN: ").append(esc(company.getGstin())).append("</p>");
        sb.append("</div>");

        sb.append("<table class='meta'><tr>");
        sb.append("<td width='52%'>");
        sb.append("<b>Supplier Details:</b><br/>");
        sb.append(esc(company.getCompanyName())).append("<br/>");
        sb.append(esc(company.getAddress())).append("<br/>");
        sb.append("State: ").append(esc(company.getStateCode())).append(" - ").append(esc(company.getStateName())).append("<br/>");
        sb.append("GSTIN: <b>").append(esc(company.getGstin())).append("</b> | PAN: ").append(esc(company.getPan())).append("<br/>");
        sb.append("Email: ").append(esc(company.getEmail())).append(" | Ph: ").append(esc(company.getPhone()));
        sb.append("</td>");

        sb.append("<td width='48%'>");
        sb.append("<b>Invoice Number:</b> ").append(esc(inv.getInvoiceNumber())).append("<br/>");
        sb.append("<b>Invoice Date:</b> ").append(esc(inv.getInvoiceDate())).append("<br/>");
        sb.append("<b>Due Date:</b> ").append(esc(inv.getDueDate())).append("<br/>");
        sb.append("<b>Supply Type:</b> <span class='badge'>")
                .append(isIntra ? "INTRA-STATE (CGST + SGST)" : "INTER-STATE (IGST)")
                .append("</span><br/>");
        sb.append("<b>Place of Supply:</b> ").append(esc(inv.getPlaceOfSupply())).append("<br/>");
        sb.append("<b>Payment Status:</b> <b>").append(esc(inv.getPaymentStatus())).append("</b>");
        sb.append("</td></tr></table>");

        sb.append("<hr style='border:0;border-top:1px solid #cbd5e1;margin:8px 0;'/>");

        sb.append("<table class='meta'><tr><td>");
        sb.append("<b>Billed To (Client):</b><br/>");
        if (client != null) {
            if (client.getBusinessName() != null && !client.getBusinessName().isEmpty()) {
                sb.append("<b>").append(esc(client.getBusinessName())).append("</b> (Attn: ").append(esc(client.getClientName())).append(")<br/>");
            } else {
                sb.append("<b>").append(esc(client.getClientName())).append("</b><br/>");
            }
            sb.append(esc(client.getAddress()));
            if (client.getCity() != null && !client.getCity().isEmpty()) {
                sb.append(", ").append(esc(client.getCity()));
            }
            sb.append("<br/>");
            sb.append("State: ").append(esc(client.getStateCode())).append(" - ").append(esc(client.getStateName())).append("<br/>");
            sb.append("Client GSTIN: <b>").append(client.getGstin() != null ? esc(client.getGstin()) : "Unregistered (B2C)").append("</b>");
            sb.append(" | Ph: ").append(esc(client.getPhone()));
        } else {
            sb.append(esc(inv.getClientDisplayName()));
        }
        sb.append("</td></tr></table>");

        sb.append("<table>");
        sb.append("<tr>");
        sb.append("<th>#</th><th>Description</th><th>HSN/SAC</th><th class='num'>Qty</th>");
        sb.append("<th class='num'>Rate</th><th class='num'>Disc</th><th class='num'>Taxable</th>");
        sb.append("<th class='num'>GST %</th>");
        if (isIntra) {
            sb.append("<th class='num'>CGST</th><th class='num'>SGST</th>");
        } else {
            sb.append("<th class='num'>IGST</th>");
        }
        sb.append("<th class='num'>Total</th>");
        sb.append("</tr>");

        int idx = 1;
        for (InvoiceItem item : inv.getItems()) {
            sb.append("<tr>");
            sb.append("<td>").append(idx++).append("</td>");
            sb.append("<td>").append(esc(item.getItemDescription())).append("</td>");
            sb.append("<td>").append(esc(item.getHsnSacCode())).append("</td>");
            sb.append("<td class='num'>").append(String.format("%.2f %s", item.getQuantity(), esc(item.getUnit()))).append("</td>");
            sb.append("<td class='num'>").append(fmt(item.getUnitPrice())).append("</td>");
            sb.append("<td class='num'>").append(fmt(item.getDiscountAmount())).append("</td>");
            sb.append("<td class='num'>").append(fmt(item.getTaxableValue())).append("</td>");
            sb.append("<td class='num'>").append(String.format("%.1f%%", item.getGstRate())).append("</td>");
            if (isIntra) {
                sb.append("<td class='num'>").append(fmt(item.getCgstAmount())).append("</td>");
                sb.append("<td class='num'>").append(fmt(item.getSgstAmount())).append("</td>");
            } else {
                sb.append("<td class='num'>").append(fmt(item.getIgstAmount())).append("</td>");
            }
            sb.append("<td class='num'><b>").append(fmt(item.getLineTotal())).append("</b></td>");
            sb.append("</tr>");
        }
        sb.append("</table>");

        sb.append("<table class='summary'>");
        sb.append("<tr><td>Subtotal</td><td class='num'>").append(fmt(inv.getSubtotal())).append("</td></tr>");
        sb.append("<tr><td>Total Discount</td><td class='num'>").append(fmt(inv.getTotalDiscount())).append("</td></tr>");
        sb.append("<tr><td>Taxable Value</td><td class='num'>").append(fmt(inv.getTaxableAmount())).append("</td></tr>");
        if (isIntra) {
            sb.append("<tr><td>Total CGST</td><td class='num'>").append(fmt(inv.getTotalCgst())).append("</td></tr>");
            sb.append("<tr><td>Total SGST</td><td class='num'>").append(fmt(inv.getTotalSgst())).append("</td></tr>");
        } else {
            sb.append("<tr><td>Total IGST</td><td class='num'>").append(fmt(inv.getTotalIgst())).append("</td></tr>");
        }
        sb.append("<tr class='grand'><td>Grand Total</td><td class='num'>Rs. ").append(fmt(inv.getGrandTotal())).append("</td></tr>");
        sb.append("<tr><td>Paid Amount</td><td class='num'>Rs. ").append(fmt(inv.getPaidAmount())).append("</td></tr>");
        sb.append("<tr><td><b>Balance Due</b></td><td class='num'><b>Rs. ").append(fmt(inv.getBalanceDue())).append("</b></td></tr>");
        sb.append("</table>");

        sb.append("<p style='margin-top:10px;'><b>Amount in Words:</b> ").append(esc(GstCalculator.amountToWords(inv.getGrandTotal()))).append("</p>");

        if (inv.getNotes() != null && !inv.getNotes().trim().isEmpty()) {
            sb.append("<p><b>Notes:</b> ").append(esc(inv.getNotes())).append("</p>");
        }

        sb.append("<table class='meta' style='margin-top:12px;border-top:1px solid #cbd5e1;'><tr>");
        sb.append("<td width='60%'><b>Bank Settlement Details:</b><br/>")
                .append("Bank: ").append(esc(company.getBankName())).append("<br/>")
                .append("A/C No: ").append(esc(company.getAccountNo())).append(" | IFSC: ").append(esc(company.getIfscCode()))
                .append("</td>");
        sb.append("<td width='40%' align='right'>For <b>").append(esc(company.getCompanyName())).append("</b><br/><br/><br/>Authorized Signatory</td>");
        sb.append("</tr></table>");

        sb.append("</div></body></html>");
        return sb.toString();
    }

    private static String fmt(double v) {
        return String.format("%,.2f", v);
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}

```

## src/com/gstbilling/ui/ClientsPanel.java
```java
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

```

## src/com/gstbilling/ui/CreateInvoicePanel.java
```java
package com.gstbilling.ui;

import com.gstbilling.dao.ClientDao;
import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.TaxSlabDao;
import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.InvoiceItem;
import com.gstbilling.model.TaxSlab;
import com.gstbilling.service.GstCalculator;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Interactive GST Invoice Builder supporting dynamic line items,
 * automatic CGST+SGST vs. IGST tax determination, and transactional JDBC persistence.
 */
public class CreateInvoicePanel extends JPanel {
    private final ClientDao clientDao = new ClientDao();
    private final TaxSlabDao taxSlabDao = new TaxSlabDao();
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final CompanyProfileDao companyDao = new CompanyProfileDao();
    private final Runnable onInvoiceCreated;

    private final JComboBox<Client> clientCombo = new JComboBox<>();
    private final JTextField invoiceNoField = new JTextField();
    private final JTextField invoiceDateField = new JTextField(LocalDate.now().toString());
    private final JTextField dueDateField = new JTextField(LocalDate.now().plusDays(15).toString());
    private final JLabel supplyTypeLbl = new JLabel("INTRA_STATE (CGST + SGST)");
    private final JTextField notesField = new JTextField();

    private final JTextField descField = new JTextField();
    private final JComboBox<TaxSlab> slabCombo = new JComboBox<>();
    private final JTextField hsnField = new JTextField();
    private final JTextField qtyField = new JTextField("1");
    private final JTextField unitField = new JTextField("Service");
    private final JTextField priceField = new JTextField("0");
    private final JTextField discountField = new JTextField("0");

    private final DefaultTableModel itemsModel;
    private final JTable itemsTable;
    private final List<InvoiceItem> draftItems = new ArrayList<>();

    private final JLabel subtotalLbl = new JLabel("Rs. 0.00");
    private final JLabel cgstLbl = new JLabel("Rs. 0.00");
    private final JLabel sgstLbl = new JLabel("Rs. 0.00");
    private final JLabel igstLbl = new JLabel("Rs. 0.00");
    private final JLabel grandTotalLbl = new JLabel("Rs. 0.00");

    private CompanyProfile companyProfile;

    public CreateInvoicePanel(Runnable onInvoiceCreated) {
        this.onInvoiceCreated = onInvoiceCreated;
        setLayout(new BorderLayout(12, 12));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(16, 20, 16, 20));

        JLabel title = new JLabel("Create New GST Tax Invoice");
        title.setFont(Theme.FONT_TITLE);
        add(title, BorderLayout.NORTH);

        JPanel main = new JPanel(new BorderLayout(12, 12));
        main.setOpaque(false);

        // Top Card: Invoice Header
        JPanel headerCard = Theme.cardPanel();
        headerCard.setLayout(new GridLayout(3, 4, 10, 8));
        headerCard.add(new JLabel("Select Client *:"));
        headerCard.add(clientCombo);
        headerCard.add(new JLabel("Invoice Number *:"));
        headerCard.add(invoiceNoField);
        headerCard.add(new JLabel("Invoice Date (YYYY-MM-DD):"));
        headerCard.add(invoiceDateField);
        headerCard.add(new JLabel("Due Date (YYYY-MM-DD):"));
        headerCard.add(dueDateField);
        headerCard.add(new JLabel("GST Supply Rule:"));
        supplyTypeLbl.setFont(Theme.FONT_BOLD);
        supplyTypeLbl.setForeground(Theme.PRIMARY);
        headerCard.add(supplyTypeLbl);
        headerCard.add(new JLabel("Remarks / Notes:"));
        headerCard.add(notesField);
        main.add(headerCard, BorderLayout.NORTH);

        // Center: Add Line Item + Line Items Table
        JPanel centerPanel = new JPanel(new BorderLayout(0, 10));
        centerPanel.setOpaque(false);

        JPanel addLineCard = Theme.cardPanel();
        addLineCard.setLayout(new BorderLayout(8, 8));
        JLabel lineHdr = new JLabel("Add Invoice Line Item (Select GST Tax Slab)");
        lineHdr.setFont(Theme.FONT_SUBTITLE);
        addLineCard.add(lineHdr, BorderLayout.NORTH);

        JPanel lineGrid = new JPanel(new GridLayout(2, 7, 8, 6));
        lineGrid.setOpaque(false);
        lineGrid.add(new JLabel("Description *"));
        lineGrid.add(new JLabel("Tax Slab *"));
        lineGrid.add(new JLabel("HSN/SAC"));
        lineGrid.add(new JLabel("Qty *"));
        lineGrid.add(new JLabel("Unit"));
        lineGrid.add(new JLabel("Unit Price *"));
        lineGrid.add(new JLabel("Discount (Rs.)"));
        lineGrid.add(descField);
        lineGrid.add(slabCombo);
        lineGrid.add(hsnField);
        lineGrid.add(qtyField);
        lineGrid.add(unitField);
        lineGrid.add(priceField);
        lineGrid.add(discountField);
        addLineCard.add(lineGrid, BorderLayout.CENTER);

        JPanel lineBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        lineBtns.setOpaque(false);
        JButton addItemBtn = Theme.primaryButton("+ Add Line Item");
        JButton removeItemBtn = Theme.dangerButton("Remove Selected Item");
        addItemBtn.addActionListener(e -> addLineItem());
        removeItemBtn.addActionListener(e -> removeSelectedItem());
        lineBtns.add(removeItemBtn);
        lineBtns.add(addItemBtn);
        addLineCard.add(lineBtns, BorderLayout.SOUTH);

        centerPanel.add(addLineCard, BorderLayout.NORTH);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout());
        itemsModel = new DefaultTableModel(
                new String[]{"Description", "HSN/SAC", "Qty", "Rate", "Disc", "Taxable", "GST %", "CGST", "SGST", "IGST", "Line Total"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        itemsTable = new JTable(itemsModel);
        Theme.styleTable(itemsTable);
        tableCard.add(new JScrollPane(itemsTable), BorderLayout.CENTER);
        centerPanel.add(tableCard, BorderLayout.CENTER);

        main.add(centerPanel, BorderLayout.CENTER);

        // Bottom: Totals + Save Invoice
        JPanel bottomCard = Theme.cardPanel();
        bottomCard.setLayout(new BorderLayout(10, 0));

        JPanel totalsGrid = new JPanel(new GridLayout(1, 5, 12, 0));
        totalsGrid.setOpaque(false);
        totalsGrid.add(makeMetric("Taxable Total", subtotalLbl));
        totalsGrid.add(makeMetric("CGST", cgstLbl));
        totalsGrid.add(makeMetric("SGST", sgstLbl));
        totalsGrid.add(makeMetric("IGST", igstLbl));
        totalsGrid.add(makeMetric("Grand Total", grandTotalLbl));
        bottomCard.add(totalsGrid, BorderLayout.CENTER);

        JPanel actionBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 4));
        actionBtns.setOpaque(false);
        JButton resetBtn = Theme.secondaryButton("Reset Draft");
        JButton saveBtn = Theme.successButton("Save & Preview Invoice");
        resetBtn.addActionListener(e -> resetDraft());
        saveBtn.addActionListener(e -> saveInvoice());
        actionBtns.add(resetBtn);
        actionBtns.add(saveBtn);
        bottomCard.add(actionBtns, BorderLayout.EAST);

        main.add(bottomCard, BorderLayout.SOUTH);
        add(main, BorderLayout.CENTER);

        clientCombo.addActionListener(e -> recalculateDraft());
        slabCombo.addActionListener(e -> {
            TaxSlab s = (TaxSlab) slabCombo.getSelectedItem();
            if (s != null) {
                hsnField.setText(s.getHsnSacCode());
            }
        });

        refreshLookups();
    }

    private JPanel makeMetric(String label, JLabel value) {
        JPanel p = new JPanel(new GridLayout(2, 1));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(new java.awt.Font("Segoe UI", java.awt.Font.PLAIN, 11));
        l.setForeground(Theme.TEXT_MUTED);
        value.setFont(Theme.FONT_SUBTITLE);
        value.setForeground(Theme.TEXT_DARK);
        p.add(l);
        p.add(value);
        return p;
    }

    public void refreshLookups() {
        try {
            companyProfile = companyDao.getProfile();
            invoiceNoField.setText(invoiceDao.generateNextInvoiceNumber());

            Client prevClient = (Client) clientCombo.getSelectedItem();
            clientCombo.removeAllItems();
            for (Client c : clientDao.findAll(null)) {
                clientCombo.addItem(c);
                if (prevClient != null && prevClient.getClientId() == c.getClientId()) {
                    clientCombo.setSelectedItem(c);
                }
            }

            slabCombo.removeAllItems();
            for (TaxSlab s : taxSlabDao.findAll(true)) {
                slabCombo.addItem(s);
            }
            TaxSlab first = (TaxSlab) slabCombo.getSelectedItem();
            if (first != null) {
                hsnField.setText(first.getHsnSacCode());
            }
            recalculateDraft();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading invoice lookups: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private boolean isCurrentSupplyIntraState() {
        Client c = (Client) clientCombo.getSelectedItem();
        String sellerState = companyProfile != null ? companyProfile.getStateCode() : "27";
        String clientState = c != null ? c.getStateCode() : sellerState;
        return GstCalculator.isIntraState(sellerState, clientState);
    }

    private void addLineItem() {
        String desc = descField.getText().trim();
        TaxSlab slab = (TaxSlab) slabCombo.getSelectedItem();
        if (desc.isEmpty() || slab == null) {
            JOptionPane.showMessageDialog(this, "Enter item description and select a tax slab.");
            return;
        }
        double qty, price, discount;
        try {
            qty = Double.parseDouble(qtyField.getText().trim());
            price = Double.parseDouble(priceField.getText().trim());
            discount = Double.parseDouble(discountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Quantity, Unit Price, and Discount must be valid numbers.");
            return;
        }
        if (qty <= 0 || price < 0 || discount < 0) {
            JOptionPane.showMessageDialog(this, "Quantity must be > 0, and Price/Discount must be >= 0.");
            return;
        }

        InvoiceItem item = new InvoiceItem();
        item.setItemDescription(desc);
        item.setHsnSacCode(hsnField.getText().trim().isEmpty() ? slab.getHsnSacCode() : hsnField.getText().trim());
        item.setQuantity(qty);
        item.setUnit(unitField.getText().trim().isEmpty() ? "Nos" : unitField.getText().trim());
        item.setUnitPrice(price);
        item.setDiscountAmount(discount);
        item.setSlabId(slab.getSlabId());
        item.setGstRate(slab.getGstRate());

        GstCalculator.computeLineItem(item, slab, isCurrentSupplyIntraState());
        draftItems.add(item);

        descField.setText("");
        qtyField.setText("1");
        priceField.setText("0");
        discountField.setText("0");
        recalculateDraft();
    }

    private void removeSelectedItem() {
        int row = itemsTable.getSelectedRow();
        if (row >= 0 && row < draftItems.size()) {
            draftItems.remove(row);
            recalculateDraft();
        }
    }

    private void recalculateDraft() {
        boolean intra = isCurrentSupplyIntraState();
        Client c = (Client) clientCombo.getSelectedItem();
        String pos = c != null ? (c.getStateCode() + "-" + c.getStateName()) : "";
        supplyTypeLbl.setText(intra
                ? "INTRA_STATE (CGST + SGST) | " + pos
                : "INTER_STATE (IGST) | " + pos);

        // Recompute each item in case client state changed after items were added
        List<TaxSlab> allSlabs = new ArrayList<>();
        for (int i = 0; i < slabCombo.getItemCount(); i++) {
            allSlabs.add(slabCombo.getItemAt(i));
        }

        Invoice temp = new Invoice();
        for (InvoiceItem item : draftItems) {
            TaxSlab matched = null;
            for (TaxSlab s : allSlabs) {
                if (s.getSlabId() == item.getSlabId()) {
                    matched = s;
                    break;
                }
            }
            if (matched != null) {
                GstCalculator.computeLineItem(item, matched, intra);
            }
            temp.getItems().add(item);
        }
        GstCalculator.computeInvoiceTotals(temp, intra);

        itemsModel.setRowCount(0);
        for (InvoiceItem item : draftItems) {
            itemsModel.addRow(new Object[]{
                    item.getItemDescription(),
                    item.getHsnSacCode(),
                    String.format("%.2f %s", item.getQuantity(), item.getUnit()),
                    String.format("%,.2f", item.getUnitPrice()),
                    String.format("%,.2f", item.getDiscountAmount()),
                    String.format("%,.2f", item.getTaxableValue()),
                    String.format("%.1f%%", item.getGstRate()),
                    String.format("%,.2f", item.getCgstAmount()),
                    String.format("%,.2f", item.getSgstAmount()),
                    String.format("%,.2f", item.getIgstAmount()),
                    String.format("%,.2f", item.getLineTotal())
            });
        }

        subtotalLbl.setText(GstCalculator.formatCurrency(temp.getTaxableAmount()));
        cgstLbl.setText(GstCalculator.formatCurrency(temp.getTotalCgst()));
        sgstLbl.setText(GstCalculator.formatCurrency(temp.getTotalSgst()));
        igstLbl.setText(GstCalculator.formatCurrency(temp.getTotalIgst()));
        grandTotalLbl.setText(GstCalculator.formatCurrency(temp.getGrandTotal()));
    }

    private void saveInvoice() {
        Client client = (Client) clientCombo.getSelectedItem();
        if (client == null) {
            JOptionPane.showMessageDialog(this, "Please create/select a client first.");
            return;
        }
        if (draftItems.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Add at least one line item before saving the invoice.");
            return;
        }
        String invNo = invoiceNoField.getText().trim();
        String invDate = invoiceDateField.getText().trim();
        String dueDate = dueDateField.getText().trim();
        if (invNo.isEmpty() || invDate.isEmpty() || dueDate.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Invoice Number, Invoice Date, and Due Date are required.");
            return;
        }

        boolean intra = isCurrentSupplyIntraState();
        Invoice invoice = new Invoice();
        invoice.setInvoiceNumber(invNo);
        invoice.setClientId(client.getClientId());
        invoice.setInvoiceDate(invDate);
        invoice.setDueDate(dueDate);
        invoice.setPlaceOfSupply(client.getStateCode() + "-" + client.getStateName());
        invoice.setNotes(notesField.getText().trim());
        invoice.setPaidAmount(0.0);
        invoice.setPaymentStatus("UNPAID");
        invoice.getItems().addAll(draftItems);
        GstCalculator.computeInvoiceTotals(invoice, intra);

        try {
            int newId = invoiceDao.createInvoice(invoice);
            Invoice saved = invoiceDao.findByIdWithItems(newId);
            JOptionPane.showMessageDialog(this, "Invoice " + invNo + " saved successfully!");
            resetDraft();
            if (onInvoiceCreated != null) {
                onInvoiceCreated.run();
            }
            if (saved != null && companyProfile != null) {
                new InvoicePreviewDialog(SwingUtilities.getWindowAncestor(this), companyProfile, client, saved)
                        .setVisible(true);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error saving invoice: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void resetDraft() {
        draftItems.clear();
        notesField.setText("");
        invoiceDateField.setText(LocalDate.now().toString());
        dueDateField.setText(LocalDate.now().plusDays(15).toString());
        refreshLookups();
    }
}

```

## src/com/gstbilling/ui/DashboardPanel.java
```java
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

```

## src/com/gstbilling/ui/InvoicePreviewDialog.java
```java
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

```

## src/com/gstbilling/ui/InvoicesPanel.java
```java
package com.gstbilling.ui;

import com.gstbilling.dao.ClientDao;
import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.PaymentDao;
import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.Payment;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Invoices register supporting search, status filtering, Tax Invoice preview/print,
 * payment recording, status cancellation, and deletion.
 */
public class InvoicesPanel extends JPanel {
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final ClientDao clientDao = new ClientDao();
    private final CompanyProfileDao companyDao = new CompanyProfileDao();
    private final PaymentDao paymentDao = new PaymentDao();
    private final Runnable onDataChanged;

    private final JTextField searchField = new JTextField(16);
    private final JComboBox<String> statusFilterCombo =
            new JComboBox<>(new String[]{"ALL", "UNPAID", "PARTIAL", "PAID", "CANCELLED"});
    private final DefaultTableModel tableModel;
    private final JTable table;
    private List<Invoice> loadedInvoices = new ArrayList<>();

    public InvoicesPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel title = new JLabel("Invoices Register (Table: invoices)");
        title.setFont(Theme.FONT_TITLE);
        header.add(title, BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        filters.add(new JLabel("Search:"));
        filters.add(searchField);
        filters.add(new JLabel("Status:"));
        filters.add(statusFilterCombo);
        JButton filterBtn = Theme.secondaryButton("Apply");
        filterBtn.addActionListener(e -> loadInvoices());
        filters.add(filterBtn);
        header.add(filters, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout(0, 10));
        tableModel = new DefaultTableModel(
                new String[]{"ID", "Invoice #", "Client", "Date", "Due Date", "Supply", "Taxable", "CGST", "SGST", "IGST", "Grand Total", "Paid", "Balance", "Status"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(0).setMaxWidth(42);
        for (int col = 6; col <= 12; col++) {
            table.getColumnModel().getColumn(col).setCellRenderer(Theme.rightAlignRenderer());
        }
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton previewBtn = Theme.primaryButton("View / Print Tax Invoice");
        JButton payBtn = Theme.successButton("Record Payment");
        JButton cancelBtn = Theme.secondaryButton("Mark Cancelled");
        JButton deleteBtn = Theme.dangerButton("Delete Invoice");

        previewBtn.addActionListener(e -> previewSelected());
        payBtn.addActionListener(e -> recordPaymentForSelected());
        cancelBtn.addActionListener(e -> cancelSelected());
        deleteBtn.addActionListener(e -> deleteSelected());

        actions.add(previewBtn);
        actions.add(payBtn);
        actions.add(cancelBtn);
        actions.add(deleteBtn);
        tableCard.add(actions, BorderLayout.SOUTH);

        add(tableCard, BorderLayout.CENTER);
        loadInvoices();
    }

    public void loadInvoices() {
        try {
            loadedInvoices = invoiceDao.findAll(searchField.getText(), (String) statusFilterCombo.getSelectedItem());
            tableModel.setRowCount(0);
            for (Invoice inv : loadedInvoices) {
                tableModel.addRow(new Object[]{
                        inv.getInvoiceId(),
                        inv.getInvoiceNumber(),
                        inv.getClientDisplayName(),
                        inv.getInvoiceDate(),
                        inv.getDueDate(),
                        inv.getSupplyType(),
                        String.format("%,.2f", inv.getTaxableAmount()),
                        String.format("%,.2f", inv.getTotalCgst()),
                        String.format("%,.2f", inv.getTotalSgst()),
                        String.format("%,.2f", inv.getTotalIgst()),
                        String.format("%,.2f", inv.getGrandTotal()),
                        String.format("%,.2f", inv.getPaidAmount()),
                        String.format("%,.2f", inv.getBalanceDue()),
                        inv.getPaymentStatus()
                });
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading invoices: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Invoice getSelectedInvoice() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedInvoices.size()) {
            JOptionPane.showMessageDialog(this, "Please select an invoice row first.");
            return null;
        }
        return loadedInvoices.get(row);
    }

    private void previewSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        try {
            Invoice full = invoiceDao.findByIdWithItems(sel.getInvoiceId());
            Client client = clientDao.findById(sel.getClientId());
            CompanyProfile company = companyDao.getProfile();
            new InvoicePreviewDialog(SwingUtilities.getWindowAncestor(this), company, client, full).setVisible(true);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to open invoice preview: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void recordPaymentForSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        if ("CANCELLED".equalsIgnoreCase(sel.getPaymentStatus())) {
            JOptionPane.showMessageDialog(this, "Cannot record payment for a cancelled invoice.");
            return;
        }
        double balance = sel.getBalanceDue();
        if (balance <= 0.0) {
            JOptionPane.showMessageDialog(this, "This invoice is already fully PAID.");
            return;
        }

        JTextField dateField = new JTextField(LocalDate.now().toString());
        JTextField amountField = new JTextField(String.format("%.2f", balance));
        JComboBox<String> modeCombo = new JComboBox<>(new String[]{"NEFT", "RTGS", "IMPS", "UPI", "CHEQUE", "CARD", "CASH"});
        JTextField refField = new JTextField();
        JTextField remarksField = new JTextField("Settlement for " + sel.getInvoiceNumber());

        JPanel form = new JPanel(new GridLayout(5, 2, 8, 8));
        form.add(new JLabel("Payment Date (YYYY-MM-DD):"));
        form.add(dateField);
        form.add(new JLabel("Amount (Balance Rs. " + String.format("%,.2f", balance) + "):"));
        form.add(amountField);
        form.add(new JLabel("Payment Mode:"));
        form.add(modeCombo);
        form.add(new JLabel("UTR / Reference No:"));
        form.add(refField);
        form.add(new JLabel("Remarks:"));
        form.add(remarksField);

        int res = JOptionPane.showConfirmDialog(this, form,
                "Record Payment - " + sel.getInvoiceNumber(), JOptionPane.OK_CANCEL_OPTION);
        if (res != JOptionPane.OK_OPTION) {
            return;
        }

        double amt;
        try {
            amt = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid payment amount.");
            return;
        }
        if (amt <= 0 || amt > balance + 0.01) {
            JOptionPane.showMessageDialog(this, "Amount must be > 0 and <= Balance Due.");
            return;
        }

        Payment p = new Payment();
        p.setInvoiceId(sel.getInvoiceId());
        p.setPaymentDate(dateField.getText().trim());
        p.setAmount(amt);
        p.setPaymentMode((String) modeCombo.getSelectedItem());
        p.setReferenceNo(refField.getText().trim());
        p.setRemarks(remarksField.getText().trim());

        try {
            paymentDao.recordPayment(p);
            loadInvoices();
            if (onDataChanged != null) {
                onDataChanged.run();
            }
            JOptionPane.showMessageDialog(this, "Payment recorded and invoice status updated.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to record payment: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void cancelSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Mark invoice " + sel.getInvoiceNumber() + " as CANCELLED?",
                "Confirm Cancel", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            invoiceDao.updateStatus(sel.getInvoiceId(), "CANCELLED");
            loadInvoices();
            if (onDataChanged != null) onDataChanged.run();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error cancelling invoice: " + ex.getMessage());
        }
    }

    private void deleteSelected() {
        Invoice sel = getSelectedInvoice();
        if (sel == null) return;
        int confirm = JOptionPane.showConfirmDialog(this,
                "Permanently delete invoice " + sel.getInvoiceNumber() + " and its line items/payments?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            invoiceDao.deleteInvoice(sel.getInvoiceId());
            loadInvoices();
            if (onDataChanged != null) onDataChanged.run();
            JOptionPane.showMessageDialog(this, "Invoice deleted.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error deleting invoice: " + ex.getMessage());
        }
    }
}

```

## src/com/gstbilling/ui/MainFrame.java
```java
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

```

## src/com/gstbilling/ui/PaymentsPanel.java
```java
package com.gstbilling.ui;

import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.PaymentDao;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.Payment;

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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Banking & Finance Payment Ledger panel for recording and auditing settlements.
 */
public class PaymentsPanel extends JPanel {
    private final PaymentDao paymentDao = new PaymentDao();
    private final InvoiceDao invoiceDao = new InvoiceDao();
    private final Runnable onDataChanged;

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final JComboBox<String> pendingInvoiceCombo = new JComboBox<>();
    private final JTextField dateField = new JTextField(LocalDate.now().toString());
    private final JTextField amountField = new JTextField();
    private final JComboBox<String> modeCombo =
            new JComboBox<>(new String[]{"NEFT", "RTGS", "IMPS", "UPI", "CHEQUE", "CARD", "CASH"});
    private final JTextField refField = new JTextField();
    private final JTextField remarksField = new JTextField();

    private List<Payment> loadedPayments = new ArrayList<>();
    private List<Invoice> openInvoices = new ArrayList<>();

    public PaymentsPanel(Runnable onDataChanged) {
        this.onDataChanged = onDataChanged;
        setLayout(new BorderLayout(14, 14));
        setBackground(Theme.BG_LIGHT);
        setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Banking & Finance Payment Ledger (Table: payments)");
        title.setFont(Theme.FONT_TITLE);
        add(title, BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(14, 0));
        body.setOpaque(false);

        JPanel formCard = Theme.cardPanel();
        formCard.setLayout(new BorderLayout(0, 10));
        JLabel formTitle = new JLabel("Record Invoice Settlement");
        formTitle.setFont(Theme.FONT_SUBTITLE);
        formCard.add(formTitle, BorderLayout.NORTH);

        JPanel fields = new JPanel(new GridLayout(6, 2, 8, 10));
        fields.setOpaque(false);
        fields.add(new JLabel("Open Invoice *:"));
        fields.add(pendingInvoiceCombo);
        fields.add(new JLabel("Payment Date *:"));
        fields.add(dateField);
        fields.add(new JLabel("Amount (Rs.) *:"));
        fields.add(amountField);
        fields.add(new JLabel("Payment Mode *:"));
        fields.add(modeCombo);
        fields.add(new JLabel("UTR / Cheque / Ref No:"));
        fields.add(refField);
        fields.add(new JLabel("Remarks:"));
        fields.add(remarksField);
        formCard.add(fields, BorderLayout.CENTER);

        pendingInvoiceCombo.addActionListener(e -> {
            int idx = pendingInvoiceCombo.getSelectedIndex();
            if (idx >= 0 && idx < openInvoices.size()) {
                amountField.setText(String.format("%.2f", openInvoices.get(idx).getBalanceDue()));
            }
        });

        JPanel formBtns = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        formBtns.setOpaque(false);
        JButton recordBtn = Theme.successButton("Record Payment");
        JButton deleteBtn = Theme.dangerButton("Delete Selected Receipt");
        recordBtn.addActionListener(e -> savePayment());
        deleteBtn.addActionListener(e -> deleteSelected());
        formBtns.add(recordBtn);
        formBtns.add(deleteBtn);
        formCard.add(formBtns, BorderLayout.SOUTH);

        body.add(formCard, BorderLayout.WEST);

        JPanel tableCard = Theme.cardPanel();
        tableCard.setLayout(new BorderLayout(0, 8));
        tableModel = new DefaultTableModel(
                new String[]{"Payment ID", "Invoice #", "Client", "Date", "Mode", "Reference No", "Amount (Rs.)", "Remarks"}, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        Theme.styleTable(table);
        table.getColumnModel().getColumn(6).setCellRenderer(Theme.rightAlignRenderer());
        tableCard.add(new JScrollPane(table), BorderLayout.CENTER);
        body.add(tableCard, BorderLayout.CENTER);

        add(body, BorderLayout.CENTER);
        loadPayments();
    }

    public void loadPayments() {
        try {
            loadedPayments = paymentDao.findAll();
            tableModel.setRowCount(0);
            for (Payment p : loadedPayments) {
                tableModel.addRow(new Object[]{
                        p.getPaymentId(),
                        p.getInvoiceNumber(),
                        p.getClientName(),
                        p.getPaymentDate(),
                        p.getPaymentMode(),
                        p.getReferenceNo() != null ? p.getReferenceNo() : "-",
                        String.format("%,.2f", p.getAmount()),
                        p.getRemarks() != null ? p.getRemarks() : ""
                });
            }

            openInvoices.clear();
            pendingInvoiceCombo.removeAllItems();
            for (Invoice inv : invoiceDao.findAll(null, "ALL")) {
                if (!"PAID".equalsIgnoreCase(inv.getPaymentStatus())
                        && !"CANCELLED".equalsIgnoreCase(inv.getPaymentStatus())
                        && inv.getBalanceDue() > 0) {
                    openInvoices.add(inv);
                    pendingInvoiceCombo.addItem(String.format("%s - %s (Bal: Rs. %,.2f)",
                            inv.getInvoiceNumber(), inv.getClientDisplayName(), inv.getBalanceDue()));
                }
            }
            if (openInvoices.isEmpty()) {
                amountField.setText("");
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error loading payments: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void savePayment() {
        int idx = pendingInvoiceCombo.getSelectedIndex();
        if (idx < 0 || idx >= openInvoices.size()) {
            JOptionPane.showMessageDialog(this, "No open unpaid/partial invoice selected.");
            return;
        }
        Invoice target = openInvoices.get(idx);
        double amt;
        try {
            amt = Double.parseDouble(amountField.getText().trim());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Enter a valid numeric payment amount.");
            return;
        }
        if (amt <= 0 || amt > target.getBalanceDue() + 0.01) {
            JOptionPane.showMessageDialog(this, "Amount must be > 0 and <= Balance Due.");
            return;
        }

        Payment p = new Payment();
        p.setInvoiceId(target.getInvoiceId());
        p.setPaymentDate(dateField.getText().trim());
        p.setAmount(amt);
        p.setPaymentMode((String) modeCombo.getSelectedItem());
        p.setReferenceNo(refField.getText().trim());
        p.setRemarks(remarksField.getText().trim());

        try {
            paymentDao.recordPayment(p);
            refField.setText("");
            remarksField.setText("");
            loadPayments();
            if (onDataChanged != null) onDataChanged.run();
            JOptionPane.showMessageDialog(this, "Payment recorded successfully.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to record payment: " + ex.getMessage(),
                    "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0 || row >= loadedPayments.size()) {
            JOptionPane.showMessageDialog(this, "Select a payment row to delete.");
            return;
        }
        Payment p = loadedPayments.get(row);
        int confirm = JOptionPane.showConfirmDialog(this,
                "Delete payment #" + p.getPaymentId() + " for " + p.getInvoiceNumber() + "?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm != JOptionPane.YES_OPTION) return;
        try {
            paymentDao.deletePayment(p.getPaymentId(), p.getInvoiceId());
            loadPayments();
            if (onDataChanged != null) onDataChanged.run();
            JOptionPane.showMessageDialog(this, "Payment deleted and invoice balance recalculated.");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error deleting payment: " + ex.getMessage());
        }
    }
}

```

## src/com/gstbilling/ui/ReportsPanel.java
```java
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

```

## src/com/gstbilling/ui/SettingsDialog.java
```java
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

```

## src/com/gstbilling/ui/TaxSlabsPanel.java
```java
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

```

## src/com/gstbilling/ui/Theme.java
```java
package com.gstbilling.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;

/**
 * Shared Banking & Finance UI styling constants and Swing component builders
 * (Emerald & Teal Banking Theme).
 */
public final class Theme {
    public static final Color SIDEBAR_BG = new Color(6, 78, 59);
    public static final Color SIDEBAR_ACTIVE = new Color(13, 148, 136);
    public static final Color SIDEBAR_TEXT = new Color(236, 253, 245);
    public static final Color BG_LIGHT = new Color(243, 247, 245);
    public static final Color CARD_BG = Color.WHITE;
    public static final Color BORDER = new Color(199, 214, 208);
    public static final Color PRIMARY = new Color(15, 118, 110);
    public static final Color SUCCESS = new Color(22, 163, 74);
    public static final Color WARNING = new Color(217, 119, 6);
    public static final Color DANGER = new Color(190, 18, 60);
    public static final Color TEXT_DARK = new Color(17, 24, 39);
    public static final Color TEXT_MUTED = new Color(75, 85, 99);

    public static final Font FONT_TITLE = new Font("Segoe UI", Font.BOLD, 20);
    public static final Font FONT_SUBTITLE = new Font("Segoe UI", Font.BOLD, 14);
    public static final Font FONT_BODY = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_BOLD = new Font("Segoe UI", Font.BOLD, 13);
    public static final Font FONT_KPI = new Font("Segoe UI", Font.BOLD, 22);

    private Theme() {}

    public static JButton primaryButton(String text) {
        return styledButton(text, PRIMARY, Color.WHITE);
    }

    public static JButton successButton(String text) {
        return styledButton(text, SUCCESS, Color.WHITE);
    }

    public static JButton dangerButton(String text) {
        return styledButton(text, DANGER, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return styledButton(text, new Color(209, 250, 229), new Color(6, 78, 59));
    }

    public static JButton styledButton(String text, Color bg, Color fg) {
        JButton btn = new JButton(text);
        btn.setUI(new BasicButtonUI());
        btn.setFont(FONT_BOLD);
        btn.setBackground(bg);
        btn.setForeground(fg);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setBorder(new EmptyBorder(8, 15, 8, 15));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    public static JPanel cardPanel() {
        JPanel panel = new JPanel();
        panel.setBackground(CARD_BG);
        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1),
                new EmptyBorder(14, 16, 14, 16)));
        return panel;
    }

    public static JPanel kpiCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 6));
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(4, 1, 1, 1, accent),
                new EmptyBorder(12, 14, 12, 14)));
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        titleLbl.setForeground(TEXT_MUTED);
        valueLabel.setFont(FONT_KPI);
        valueLabel.setForeground(accent.darker());
        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    public static void styleTable(JTable table) {
        table.setFont(FONT_BODY);
        table.setRowHeight(29);
        table.setGridColor(new Color(220, 232, 226));
        table.setSelectionBackground(new Color(167, 243, 208));
        table.setSelectionForeground(TEXT_DARK);
        table.setFillsViewportHeight(true);

        JTableHeader header = table.getTableHeader();
        header.setFont(FONT_BOLD);
        header.setPreferredSize(new Dimension(0, 34));
        header.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tbl, Object value,
                                                           boolean isSelected, boolean hasFocus, int row, int column) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, value, isSelected, hasFocus, row, column);
                lbl.setBackground(new Color(209, 250, 229));
                lbl.setForeground(new Color(6, 78, 59));
                lbl.setFont(FONT_BOLD);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 0, 1, 1, new Color(167, 243, 208)),
                        new EmptyBorder(4, 8, 4, 8)));
                return lbl;
            }
        });
    }

    public static DefaultTableCellRenderer rightAlignRenderer() {
        DefaultTableCellRenderer r = new DefaultTableCellRenderer();
        r.setHorizontalAlignment(SwingConstants.RIGHT);
        return r;
    }
}

```

## test/com/gstbilling/SelfTest.java
```java
package com.gstbilling;

import com.gstbilling.dao.ClientDao;
import com.gstbilling.dao.CompanyProfileDao;
import com.gstbilling.dao.InvoiceDao;
import com.gstbilling.dao.PaymentDao;
import com.gstbilling.dao.TaxSlabDao;
import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.Client;
import com.gstbilling.model.CompanyProfile;
import com.gstbilling.model.GstReportSummary;
import com.gstbilling.model.Invoice;
import com.gstbilling.model.InvoiceItem;
import com.gstbilling.model.Payment;
import com.gstbilling.model.TaxSlab;
import com.gstbilling.service.GstCalculator;
import com.gstbilling.service.InvoiceFormatter;

import java.io.File;
import java.util.List;

/**
 * Automated end-to-end verification suite for JDBC DAOs, transactions, and GST calculations.
 */
public class SelfTest {
    public static void main(String[] args) throws Exception {
        File testDb = new File("build/test_gst_billing.db");
        if (testDb.exists()) {
            testDb.delete();
        }
        testDb.getParentFile().mkdirs();
        DatabaseManager.setJdbcUrl("jdbc:sqlite:" + testDb.getPath());
        DatabaseManager.initializeDatabase();

        CompanyProfileDao companyDao = new CompanyProfileDao();
        ClientDao clientDao = new ClientDao();
        TaxSlabDao slabDao = new TaxSlabDao();
        InvoiceDao invoiceDao = new InvoiceDao();
        PaymentDao paymentDao = new PaymentDao();

        // 1. Verify Seed Data & Company Profile
        CompanyProfile company = companyDao.getProfile();
        assertTrue(company != null && "27".equals(company.getStateCode()), "Seed company profile loaded");
        List<TaxSlab> slabs = slabDao.findAll(true);
        assertTrue(slabs.size() >= 5, "Seed tax_slabs loaded");

        // 2. Verify Client CRUD
        Client newClient = new Client();
        newClient.setClientName("Test FinCorp");
        newClient.setBusinessName("Test FinCorp Advisory");
        newClient.setGstin("27AABCT9999K1Z1");
        newClient.setPhone("9800000001");
        newClient.setAddress("BKC, Mumbai");
        newClient.setStateName("Maharashtra");
        newClient.setStateCode("27");
        newClient.setClientType("B2B");
        int clientId = clientDao.insert(newClient);
        assertTrue(clientId > 0, "Client inserted");
        newClient.setCity("Mumbai");
        clientDao.update(newClient);
        Client fetchedClient = clientDao.findById(clientId);
        assertTrue("Mumbai".equals(fetchedClient.getCity()), "Client updated");

        // 3. Verify TaxSlab CRUD
        TaxSlab customSlab = new TaxSlab();
        customSlab.setSlabName("GST 3% (Gold/Bullion)");
        customSlab.setGstRate(3.0);
        customSlab.setHsnSacCode("7108");
        customSlab.setCategory("Bullion");
        customSlab.setDescription("Bullion & precious metals");
        int slabId = slabDao.insert(customSlab);
        assertTrue(slabId > 0, "TaxSlab inserted");
        customSlab.setDescription("Updated Bullion slab");
        slabDao.update(customSlab);

        // 4. Verify Intra-State Invoice Creation (CGST + SGST)
        Invoice inv = new Invoice();
        inv.setInvoiceNumber(invoiceDao.generateNextInvoiceNumber());
        inv.setClientId(clientId);
        inv.setInvoiceDate("2026-12-07");
        inv.setDueDate("2026-12-22");
        inv.setPlaceOfSupply("27-Maharashtra");
        inv.setPaymentStatus("UNPAID");

        TaxSlab gst18 = slabs.stream().filter(s -> s.getGstRate() == 18.0).findFirst().orElseThrow(RuntimeException::new);
        InvoiceItem item = new InvoiceItem();
        item.setItemDescription("Treasury Management Consulting");
        item.setQuantity(2);
        item.setUnit("Hours");
        item.setUnitPrice(5000.0);
        item.setDiscountAmount(1000.0); // Taxable = 9000.00
        GstCalculator.computeLineItem(item, gst18, true);
        inv.getItems().add(item);
        GstCalculator.computeInvoiceTotals(inv, true);

        assertClose(9000.0, inv.getTaxableAmount(), "Taxable amount");
        assertClose(810.0, inv.getTotalCgst(), "Intra-state CGST 9%");
        assertClose(810.0, inv.getTotalSgst(), "Intra-state SGST 9%");
        assertClose(0.0, inv.getTotalIgst(), "Intra-state IGST 0");
        assertClose(10620.0, inv.getGrandTotal(), "Grand total");

        int invId = invoiceDao.createInvoice(inv);
        Invoice loadedInv = invoiceDao.findByIdWithItems(invId);
        assertTrue(loadedInv != null && loadedInv.getItems().size() == 1, "Invoice + items persisted");

        // 5. Verify Inter-State GST Calculation (IGST only)
        InvoiceItem interItem = new InvoiceItem();
        interItem.setItemDescription("Interstate Fintech Audit");
        interItem.setQuantity(1);
        interItem.setUnit("Service");
        interItem.setUnitPrice(10000.0);
        GstCalculator.computeLineItem(interItem, gst18, false);
        assertClose(0.0, interItem.getCgstAmount(), "Inter-state CGST 0");
        assertClose(1800.0, interItem.getIgstAmount(), "Inter-state IGST 18%");
        assertClose(11800.0, interItem.getLineTotal(), "Inter-state line total");

        // 6. Verify Transactional Payments (UNPAID -> PARTIAL -> PAID)
        Payment p1 = new Payment();
        p1.setInvoiceId(invId);
        p1.setPaymentDate("2026-12-07");
        p1.setAmount(5000.0);
        p1.setPaymentMode("UPI");
        p1.setReferenceNo("UPI123456");
        paymentDao.recordPayment(p1);
        Invoice afterP1 = invoiceDao.findByIdWithItems(invId);
        assertTrue("PARTIAL".equals(afterP1.getPaymentStatus()), "Status becomes PARTIAL");
        assertClose(5620.0, afterP1.getBalanceDue(), "Remaining balance due");

        Payment p2 = new Payment();
        p2.setInvoiceId(invId);
        p2.setPaymentDate("2026-12-07");
        p2.setAmount(5620.0);
        p2.setPaymentMode("NEFT");
        p2.setReferenceNo("NEFT987654");
        paymentDao.recordPayment(p2);
        Invoice afterP2 = invoiceDao.findByIdWithItems(invId);
        assertTrue("PAID".equals(afterP2.getPaymentStatus()), "Status becomes PAID");
        assertClose(0.0, afterP2.getBalanceDue(), "Zero balance due");

        // 7. Verify HTML Formatter & Reports
        String html = InvoiceFormatter.toHtml(company, fetchedClient, afterP2);
        assertTrue(html.contains("TAX INVOICE (GST)") && html.contains("Treasury Management Consulting"), "HTML invoice formatted");
        List<GstReportSummary> slabRep = invoiceDao.getTaxSlabSummaryReport();
        List<GstReportSummary> clientRep = invoiceDao.getClientGstSummaryReport();
        assertTrue(!slabRep.isEmpty() && !clientRep.isEmpty(), "GST Reports returned data");

        // 8. Verify Cleanup / Deletes
        invoiceDao.deleteInvoice(invId);
        slabDao.delete(slabId);
        clientDao.delete(clientId);

        assertTrue(GstCalculator.isValidGstin("27AABCA1234F1Z5"), "Valid GSTIN check");
        assertTrue(!GstCalculator.isValidGstin("INVALID123"), "Invalid GSTIN rejected");

        testDb.delete();
        System.out.println("ALL SELF-TESTS PASSED SUCCESSFULLY!");
    }

    private static void assertTrue(boolean cond, String msg) {
        if (!cond) {
            throw new AssertionError("Assertion failed: " + msg);
        }
    }

    private static void assertClose(double expected, double actual, String msg) {
        if (Math.abs(expected - actual) > 0.01) {
            throw new AssertionError(msg + " expected=" + expected + " actual=" + actual);
        }
    }
}

```

