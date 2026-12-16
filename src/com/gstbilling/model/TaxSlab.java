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
