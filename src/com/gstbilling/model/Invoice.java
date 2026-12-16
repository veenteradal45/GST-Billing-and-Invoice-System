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
