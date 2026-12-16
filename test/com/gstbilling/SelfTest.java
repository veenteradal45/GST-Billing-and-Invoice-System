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
