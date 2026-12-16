# GST Billing and Invoice System (Java Swing + JDBC + SQLite)

**Domain:** Banking and Finance  
**Core Database Tables:** `clients`, `tax_slabs`, `invoices` (plus `invoice_items`, `payments`, and `company_profile`)

## Features
- **Full JDBC CRUD** for `clients`, `tax_slabs`, `invoices` (+ line items), and `payments` using `PreparedStatement` and explicit JDBC transactions (`commit` / `rollback`).
- **Automatic GST Tax Engine**:
  - Compares Seller Origin State (`company_profile.state_code`) vs. Client State (`clients.state_code`).
  - **Intra-State Supply**: Splits GST equally into **CGST + SGST**.
  - **Inter-State Supply**: Charges full **IGST**.
  - Validates 15-character Indian **GSTIN** format and auto-selects the state from the first 2 digits.
- **Formatted GST Tax Invoice Printout**: Live HTML preview with **Print / Save PDF** and **Export HTML** buttons, including HSN/SAC breakdown, Amount in Words (Indian numbering), and Seller Bank Settlement details.
- **Banking & Finance Payment Ledger**: Tracks `NEFT`, `RTGS`, `IMPS`, `UPI`, `CHEQUE`, `CARD`, and `CASH` receipts, automatically updating invoice status (`UNPAID` -> `PARTIAL` -> `PAID`).
- **GST Summary Reports**: Tax Slab-wise GST Liability and Client-wise GSTR-1 style revenue report with **CSV Export**.

## Project Structure
```
gst-billing-jdbc/
├── lib/                   # sqlite-jdbc + slf4j JARs
├── sql/schema.sql         # Complete SQLite DDL + seed data
├── docs/
│   ├── ER_DIAGRAM.md      # Mermaid ER diagram & cardinality rules
│   └── PROJECT_REPORT.md  # Academic/technical documentation
├── src/com/gstbilling/    # Java source code (db, model, dao, service, ui)
├── test/com/gstbilling/   # Automated JDBC & GST SelfTest
├── build.bat              # Compile Java sources
└── run.bat                # Launch Java Swing desktop app
```

## How to Run
1. Ensure **Java JDK 8+** (`javac` and `java`) is on your `PATH`.
2. Double-click **`run.bat`** (or run `build.bat` then `run.bat` from Command Prompt / PowerShell).
3. On first launch, the SQLite database is automatically created and seeded at `data/gst_billing.db`.
