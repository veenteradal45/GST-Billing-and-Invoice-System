# Entity-Relationship (ER) Diagram — GST Billing and Invoice System

**Domain:** Banking and Finance  
**Database Engine:** SQLite (via JDBC `org.sqlite.JDBC`)  
**Core Tables:** `clients`, `tax_slabs`, `invoices`  
**Supporting Tables:** `company_profile`, `invoice_items`, `payments`

## ER Diagram (Mermaid)

```mermaid
erDiagram
    COMPANY_PROFILE {
        INTEGER id PK
        TEXT company_name
        TEXT gstin
        TEXT pan
        TEXT state_name
        TEXT state_code
        TEXT address
        TEXT phone
        TEXT email
        TEXT bank_name
        TEXT account_no
        TEXT ifsc_code
    }

    CLIENTS {
        INTEGER client_id PK
        TEXT client_name
        TEXT business_name
        TEXT gstin UK
        TEXT pan
        TEXT email
        TEXT phone
        TEXT address
        TEXT city
        TEXT state_name
        TEXT state_code
        TEXT client_type
        TEXT created_at
    }

    TAX_SLABS {
        INTEGER slab_id PK
        TEXT slab_name UK
        REAL gst_rate
        REAL cgst_rate
        REAL sgst_rate
        REAL igst_rate
        TEXT hsn_sac_code
        TEXT category
        TEXT description
        INTEGER is_active
    }

    INVOICES {
        INTEGER invoice_id PK
        TEXT invoice_number UK
        INTEGER client_id FK
        TEXT invoice_date
        TEXT due_date
        TEXT supply_type
        TEXT place_of_supply
        REAL subtotal
        REAL total_discount
        REAL taxable_amount
        REAL total_cgst
        REAL total_sgst
        REAL total_igst
        REAL total_tax
        REAL grand_total
        REAL paid_amount
        TEXT payment_status
        TEXT notes
        TEXT created_at
    }

    INVOICE_ITEMS {
        INTEGER item_id PK
        INTEGER invoice_id FK
        INTEGER slab_id FK
        TEXT item_description
        TEXT hsn_sac_code
        REAL quantity
        TEXT unit
        REAL unit_price
        REAL discount_amount
        REAL taxable_value
        REAL gst_rate
        REAL cgst_amount
        REAL sgst_amount
        REAL igst_amount
        REAL line_total
    }

    PAYMENTS {
        INTEGER payment_id PK
        INTEGER invoice_id FK
        TEXT payment_date
        REAL amount
        TEXT payment_mode
        TEXT reference_no
        TEXT remarks
        TEXT created_at
    }

    CLIENTS ||--o{ INVOICES : "receives"
    INVOICES ||--|{ INVOICE_ITEMS : "contains"
    TAX_SLABS ||--o{ INVOICE_ITEMS : "governs_rate"
    INVOICES ||--o{ PAYMENTS : "settled_by"
```

## Cardinality & Integrity Rules

1. **`clients` 1 : N `invoices`** — A client can have multiple GST invoices; `ON DELETE RESTRICT` prevents deleting a client who already has historical invoices.
2. **`invoices` 1 : N `invoice_items`** — Each invoice contains one or more line items; `ON DELETE CASCADE` removes child items if a draft/unneeded invoice is deleted.
3. **`tax_slabs` 1 : N `invoice_items`** — Every line item references a GST slab (`0%`, `5%`, `12%`, `18%`, `28%`, or custom); `ON DELETE RESTRICT` preserves tax audit integrity.
4. **`invoices` 1 : N `payments`** — Supports partial and full settlements (`NEFT`, `RTGS`, `IMPS`, `UPI`, `CHEQUE`, `CARD`, `CASH`); `PaymentDao` updates `invoices.paid_amount` and `invoices.payment_status` atomically within a JDBC transaction.
