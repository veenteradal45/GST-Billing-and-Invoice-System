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
