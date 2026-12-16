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
