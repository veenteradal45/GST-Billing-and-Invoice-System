package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.TaxSlab;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the {@code tax_slabs} table (Full CRUD).
 */
public class TaxSlabDao {

    public List<TaxSlab> findAll(boolean activeOnly) throws SQLException {
        List<TaxSlab> list = new ArrayList<>();
        String sql = "SELECT * FROM tax_slabs "
                + (activeOnly ? "WHERE is_active = 1 " : "")
                + "ORDER BY gst_rate ASC, slab_id ASC";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public int insert(TaxSlab s) throws SQLException {
        String sql = "INSERT INTO tax_slabs (slab_name, gst_rate, cgst_rate, sgst_rate, igst_rate, hsn_sac_code, category, description, is_active) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, s);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    s.setSlabId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void update(TaxSlab s) throws SQLException {
        String sql = "UPDATE tax_slabs SET slab_name=?, gst_rate=?, cgst_rate=?, sgst_rate=?, igst_rate=?, "
                + "hsn_sac_code=?, category=?, description=?, is_active=? WHERE slab_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, s);
            ps.setInt(10, s.getSlabId());
            ps.executeUpdate();
        }
    }

    public void delete(int slabId) throws SQLException {
        String sql = "DELETE FROM tax_slabs WHERE slab_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, slabId);
            ps.executeUpdate();
        }
    }

    private void bindParams(PreparedStatement ps, TaxSlab s) throws SQLException {
        double rate = s.getGstRate();
        ps.setString(1, s.getSlabName());
        ps.setDouble(2, rate);
        ps.setDouble(3, rate / 2.0);
        ps.setDouble(4, rate / 2.0);
        ps.setDouble(5, rate);
        ps.setString(6, s.getHsnSacCode());
        ps.setString(7, s.getCategory());
        ps.setString(8, s.getDescription());
        ps.setInt(9, s.isActive() ? 1 : 0);
    }

    private TaxSlab mapRow(ResultSet rs) throws SQLException {
        TaxSlab s = new TaxSlab();
        s.setSlabId(rs.getInt("slab_id"));
        s.setSlabName(rs.getString("slab_name"));
        s.setGstRate(rs.getDouble("gst_rate"));
        s.setCgstRate(rs.getDouble("cgst_rate"));
        s.setSgstRate(rs.getDouble("sgst_rate"));
        s.setIgstRate(rs.getDouble("igst_rate"));
        s.setHsnSacCode(rs.getString("hsn_sac_code"));
        s.setCategory(rs.getString("category"));
        s.setDescription(rs.getString("description"));
        s.setActive(rs.getInt("is_active") == 1);
        return s;
    }
}
