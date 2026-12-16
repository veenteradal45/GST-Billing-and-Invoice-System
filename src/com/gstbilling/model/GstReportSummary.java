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
