package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;
import java.time.LocalDate;

/** GET /api/warrants, POST /api/warrants, PUT /api/warrants/{id}/revoke */
public class WarrantsHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        if ("GET".equals(method)) {
            getAll(ex);
        } else if ("POST".equals(method) && path.endsWith("/warrants")) {
            create(ex);
        } else if ("PUT".equals(method) && path.contains("/revoke")) {
            String id = path.replaceAll(".*/warrants/(\\d+)/revoke", "$1");
            revoke(ex, id);
        } else {
            JsonUtil.sendJson(ex, 405, JsonUtil.error("Method Not Allowed"));
        }
    }

    private void getAll(HttpExchange ex) throws IOException {
        String sql = "SELECT w.*, cr.name AS criminal_name, cr.status AS criminal_status," +
                     " c.crime_type, c.location AS crime_location" +
                     " FROM warrants w" +
                     " LEFT JOIN criminals cr ON w.criminal_id = cr.criminal_id" +
                     " LEFT JOIN crimes c ON w.crime_id = c.crime_id" +
                     " ORDER BY w.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void create(HttpExchange ex) throws IOException {
        String body       = JsonUtil.readBody(ex);
        String criminalId = JsonUtil.getJsonField(body, "criminal_id");
        String crimeId    = JsonUtil.getJsonField(body, "crime_id");
        String issuedBy   = JsonUtil.getJsonField(body, "issued_by");
        String validUntil = JsonUtil.getJsonField(body, "valid_until");
        String reason     = JsonUtil.getJsonField(body, "reason");

        try (Connection conn = DBConnection.getConnection()) {
            int count = 0;
            try (PreparedStatement countPs = conn.prepareStatement("SELECT COUNT(*) AS cnt FROM warrants");
                 ResultSet rs = countPs.executeQuery()) {
                if (rs.next()) count = rs.getInt("cnt");
            }
            String wNum = "WRT-" + LocalDate.now().getYear() + "-" + String.format("%03d", count + 1);
            String today = LocalDate.now().toString();

            String sql = "INSERT INTO warrants (warrant_number,criminal_id,crime_id,issued_by,issued_date,valid_until,reason,status)" +
                         " VALUES(?,?,?,?,?,?,?,'ACTIVE')";
            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1, wNum);
                ps.setInt(2, Integer.parseInt(criminalId));
                if (crimeId != null && !crimeId.equals("null")) ps.setInt(3, Integer.parseInt(crimeId));
                else ps.setNull(3, Types.INTEGER);
                ps.setString(4, issuedBy);
                ps.setString(5, today);
                ps.setString(6, validUntil);
                ps.setString(7, reason);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        long id = keys.getLong(1);
                        addLog("WARRANT_ISSUED", "Warrant " + wNum + " issued by " + issuedBy + " for Criminal #" + criminalId);
                        JsonUtil.sendJson(ex, 200, "{\"warrant_id\":" + id + ",\"warrant_number\":\"" + wNum + "\"}");
                    }
                }
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void revoke(HttpExchange ex, String id) throws IOException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "UPDATE warrants SET status='REVOKED' WHERE warrant_id=?")) {
            ps.setInt(1, Integer.parseInt(id));
            ps.executeUpdate();
            addLog("WARRANT_REVOKED", "Warrant #" + id + " revoked");
            JsonUtil.sendJson(ex, 200, JsonUtil.ok("Revoked"));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
