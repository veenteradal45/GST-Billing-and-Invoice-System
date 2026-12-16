package com.gstbilling.model;

/**
 * Represents a customer/client record stored in the {@code clients} table.
 */
public class Client {
    private int clientId;
    private String clientName;
    private String businessName;
    private String gstin;
    private String pan;
    private String email;
    private String phone;
    private String address;
    private String city;
    private String stateName;
    private String stateCode;
    private String clientType; // B2B or B2C
    private String createdAt;

    public int getClientId() { return clientId; }
    public void setClientId(int clientId) { this.clientId = clientId; }

    public String getClientName() { return clientName; }
    public void setClientName(String clientName) { this.clientName = clientName; }

    public String getBusinessName() { return businessName; }
    public void setBusinessName(String businessName) { this.businessName = businessName; }

    public String getGstin() { return gstin; }
    public void setGstin(String gstin) { this.gstin = gstin; }

    public String getPan() { return pan; }
    public void setPan(String pan) { this.pan = pan; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }

    public String getStateName() { return stateName; }
    public void setStateName(String stateName) { this.stateName = stateName; }

    public String getStateCode() { return stateCode; }
    public void setStateCode(String stateCode) { this.stateCode = stateCode; }

    public String getClientType() { return clientType; }
    public void setClientType(String clientType) { this.clientType = clientType; }

    public String getCreatedAt() { return createdAt; }
    public void setCreatedAt(String createdAt) { this.createdAt = createdAt; }

    public String getDisplayLabel() {
        String title = (businessName != null && !businessName.trim().isEmpty())
                ? businessName + " (" + clientName + ")"
                : clientName;
        return title + " [" + stateCode + "-" + stateName + "]";
    }

    @Override
    public String toString() {
        return getDisplayLabel();
    }
}
