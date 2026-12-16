# Project Report: GST Billing and Invoice System (Java Swing + JDBC + SQLite)

## 1. Project Identification
- **Project Title:** GST Billing and Invoice System
- **Domain:** Banking and Finance
- **Technology Stack:** Java (JDK 8+ / Swing GUI), JDBC (`java.sql.*`), SQLite (`sqlite-jdbc`)
- **Core Tables:** `clients`, `tax_slabs`, `invoices`
- **Supporting Tables:** `company_profile`, `invoice_items`, `payments`

## 2. Problem Statement
Financial institutions, fintech advisories, and commercial enterprises must generate GST-compliant tax invoices, apply accurate HSN/SAC tax slabs, automatically distinguish between **Intra-State (CGST + SGST)** and **Inter-State (IGST)** supplies based on state codes, and reconcile banking settlements (NEFT/RTGS/UPI/Cheque) against outstanding receivables.

## 3. System Architecture (Layered MVC + DAO)
1. **Presentation Layer (`com.gstbilling.ui`)**: Java Swing desktop application (`MainFrame`) with a sidebar navigation shell and dedicated panels:
   - `DashboardPanel`: Live KPI cards (Total Billed, GST Collected, Received, Pending Receivables) and recent invoices.
   - `CreateInvoicePanel`: Dynamic invoice builder with live CGST/SGST vs. IGST recalculation.
   - `InvoicesPanel`: Searchable invoice register, status management, HTML Tax Invoice preview & print/export.
   - `ClientsPanel`: Full CRUD on `clients` with 15-character Indian GSTIN validation and state-code detection.
   - `TaxSlabsPanel`: Full CRUD on `tax_slabs` with automatic CGST/SGST/IGST rate splitting.
   - `PaymentsPanel`: Banking & Finance settlement ledger updating invoice payment status atomically.
   - `ReportsPanel`: Slab-wise GST liability and Client-wise GSTR-1 style revenue summary with CSV export.
2. **Service Layer (`com.gstbilling.service`)**:
   - `GstCalculator`: Pure tax computation engine, Indian GSTIN regex validator, Indian currency-to-words converter (Lakhs/Crores).
   - `InvoiceFormatter`: Generates printable HTML GST Tax Invoices.
3. **Data Access Layer (`com.gstbilling.dao` & `com.gstbilling.db`)**:
   - Uses `PreparedStatement` for all queries (preventing SQL injection).
   - Uses explicit JDBC transactions (`conn.setAutoCommit(false)`, `commit()`, `rollback()`) for multi-table invoice creation (`invoices` + `invoice_items`) and payment settlement (`payments` + `invoices` balance sync).
   - Enforces relational integrity via `PRAGMA foreign_keys = ON`.

## 4. Database Schema Highlights
See [schema.sql](../sql/schema.sql) and [ER_DIAGRAM.md](ER_DIAGRAM.md) for full DDL, foreign keys, indexes, and ER diagram.
