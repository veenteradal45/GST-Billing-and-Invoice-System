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
