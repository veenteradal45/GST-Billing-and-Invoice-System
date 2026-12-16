package com.gstbilling.dao;

import com.gstbilling.db.DatabaseManager;
import com.gstbilling.model.Client;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;
import java.util.ArrayList;
import java.util.List;

/**
 * JDBC Data Access Object for the {@code clients} table (Full CRUD + Search).
 */
public class ClientDao {

    public List<Client> findAll(String searchQuery) throws SQLException {
        List<Client> list = new ArrayList<>();
        boolean hasQuery = searchQuery != null && !searchQuery.trim().isEmpty();
        String sql = "SELECT * FROM clients "
                + (hasQuery ? "WHERE lower(client_name) LIKE ? OR lower(coalesce(business_name,'')) LIKE ? OR lower(coalesce(gstin,'')) LIKE ? OR lower(state_name) LIKE ? " : "")
                + "ORDER BY client_id DESC";

        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasQuery) {
                String pattern = "%" + searchQuery.trim().toLowerCase() + "%";
                ps.setString(1, pattern);
                ps.setString(2, pattern);
                ps.setString(3, pattern);
                ps.setString(4, pattern);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }
        }
        return list;
    }

    public Client findById(int clientId) throws SQLException {
        String sql = "SELECT * FROM clients WHERE client_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    public int insert(Client c) throws SQLException {
        String sql = "INSERT INTO clients (client_name, business_name, gstin, pan, email, phone, address, city, state_name, state_code, client_type) "
                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindParams(ps, c);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int id = keys.getInt(1);
                    c.setClientId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public void update(Client c) throws SQLException {
        String sql = "UPDATE clients SET client_name=?, business_name=?, gstin=?, pan=?, email=?, phone=?, "
                + "address=?, city=?, state_name=?, state_code=?, client_type=? WHERE client_id=?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindParams(ps, c);
            ps.setInt(12, c.getClientId());
            ps.executeUpdate();
        }
    }

    public void delete(int clientId) throws SQLException {
        String sql = "DELETE FROM clients WHERE client_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            ps.executeUpdate();
        }
    }

    private void bindParams(PreparedStatement ps, Client c) throws SQLException {
        ps.setString(1, c.getClientName());
        ps.setString(2, emptyToNull(c.getBusinessName()));
        String gstin = emptyToNull(c.getGstin());
        if (gstin == null) {
            ps.setNull(3, Types.VARCHAR);
        } else {
            ps.setString(3, gstin.toUpperCase());
        }
        ps.setString(4, emptyToNull(c.getPan()));
        ps.setString(5, emptyToNull(c.getEmail()));
        ps.setString(6, c.getPhone());
        ps.setString(7, c.getAddress());
        ps.setString(8, emptyToNull(c.getCity()));
        ps.setString(9, c.getStateName());
        ps.setString(10, c.getStateCode());
        ps.setString(11, c.getClientType());
    }

    private String emptyToNull(String val) {
        if (val == null || val.trim().isEmpty()) {
            return null;
        }
        return val.trim();
    }

    private Client mapRow(ResultSet rs) throws SQLException {
        Client c = new Client();
        c.setClientId(rs.getInt("client_id"));
        c.setClientName(rs.getString("client_name"));
        c.setBusinessName(rs.getString("business_name"));
        c.setGstin(rs.getString("gstin"));
        c.setPan(rs.getString("pan"));
        c.setEmail(rs.getString("email"));
        c.setPhone(rs.getString("phone"));
        c.setAddress(rs.getString("address"));
        c.setCity(rs.getString("city"));
        c.setStateName(rs.getString("state_name"));
        c.setStateCode(rs.getString("state_code"));
        c.setClientType(rs.getString("client_type"));
        c.setCreatedAt(rs.getString("created_at"));
        return c;
    }
}
