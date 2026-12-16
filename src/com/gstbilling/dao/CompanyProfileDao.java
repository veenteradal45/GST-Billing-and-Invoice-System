package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.CompanyProfile;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

/**
 * JDBC Data Access Object for the seller {@code company_profile}.
 */
public class CompanyProfileDao {

    public CompanyProfile getProfile() throws SQLException {
        String sql = "SELECT id, company_name, gstin, pan, state_name, state_code, address, phone, email, bank_name, account_no, ifsc_code "
                + "FROM company_profile WHERE id = 1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                CompanyProfile p = new CompanyProfile();
                p.setId(rs.getInt("id"));
                p.setCompanyName(rs.getString("company_name"));
                p.setGstin(rs.getString("gstin"));
                p.setPan(rs.getString("pan"));
                p.setStateName(rs.getString("state_name"));
                p.setStateCode(rs.getString("state_code"));
                p.setAddress(rs.getString("address"));
                p.setPhone(rs.getString("phone"));
                p.setEmail(rs.getString("email"));
                p.setBankName(rs.getString("bank_name"));
                p.setAccountNo(rs.getString("account_no"));
                p.setIfscCode(rs.getString("ifsc_code"));
                return p;
            }
        }
        return null;
    }

    public void updateProfile(CompanyProfile p) throws SQLException {
        String sql = "UPDATE company_profile SET company_name=?, gstin=?, pan=?, state_name=?, state_code=?, "
                + "address=?, phone=?, email=?, bank_name=?, account_no=?, ifsc_code=? WHERE id=1";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getCompanyName());
            ps.setString(2, p.getGstin());
            ps.setString(3, p.getPan());
            ps.setString(4, p.getStateName());
            ps.setString(5, p.getStateCode());
            ps.setString(6, p.getAddress());
            ps.setString(7, p.getPhone());
            ps.setString(8, p.getEmail());
            ps.setString(9, p.getBankName());
            ps.setString(10, p.getAccountNo());
            ps.setString(11, p.getIfscCode());
            ps.executeUpdate();
        }
    }
}
