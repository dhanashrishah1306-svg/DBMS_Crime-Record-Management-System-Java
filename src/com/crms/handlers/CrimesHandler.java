package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/**
 * Handles all /api/crimes routes:
 *   GET    /api/crimes          → list all crimes
 *   GET    /api/crimes/{id}     → get one crime
 *   POST   /api/crimes          → add crime
 *   PUT    /api/crimes/{id}     → update crime
 *   DELETE /api/crimes/{id}     → delete crime
 *
 * JDBC Demo: Shows PreparedStatement with ? parameters to prevent SQL injection
 */
public class CrimesHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();

        // Routes: /api/crimes  vs  /api/crimes/{id}
        boolean hasId = path.matches(".*/crimes/\\d+");

        if ("GET".equals(method) && !hasId) {
            getAll(ex);
        } else if ("GET".equals(method) && hasId) {
            getOne(ex, extractId(ex));
        } else if ("POST".equals(method)) {
            create(ex);
        } else if ("PUT".equals(method) && hasId) {
            update(ex, extractId(ex));
        } else if ("DELETE".equals(method) && hasId) {
            delete(ex, extractId(ex));
        } else {
            JsonUtil.sendJson(ex, 405, JsonUtil.error("Method Not Allowed"));
        }
    }

    // ── GET /api/crimes ─────────────────────────────────
    private void getAll(HttpExchange ex) throws IOException {
        String sql = "SELECT * FROM crimes ORDER BY date DESC";
        // JDBC: open connection → prepare statement → execute → convert to JSON
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    // ── GET /api/crimes/{id} ─────────────────────────────
    private void getOne(HttpExchange ex, String id) throws IOException {
        String sql = "SELECT * FROM crimes WHERE crime_id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setInt(1, Integer.parseInt(id));   // JDBC: bind parameter
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    JsonUtil.sendJson(ex, 200, JsonUtil.rowToJson(rs));
                } else {
                    JsonUtil.sendJson(ex, 404, JsonUtil.error("Not found"));
                }
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    // ── POST /api/crimes ─────────────────────────────────
    private void create(HttpExchange ex) throws IOException {
        String body        = JsonUtil.readBody(ex);
        String crimeType   = JsonUtil.getJsonField(body, "crime_type");
        String location    = JsonUtil.getJsonField(body, "location");
        String description = JsonUtil.getJsonField(body, "description");
        String date        = JsonUtil.getJsonField(body, "date");
        String status      = JsonUtil.getJsonField(body, "status");
        String officer     = JsonUtil.getJsonField(body, "assigned_officer");
        if (status == null) status = "OPEN";

        String sql = "INSERT INTO crimes (crime_type,location,description,date,status,assigned_officer) VALUES(?,?,?,?,?,?)";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            // JDBC: bind 6 parameters with PreparedStatement
            ps.setString(1, crimeType);
            ps.setString(2, location);
            ps.setString(3, description);
            ps.setString(4, date);
            ps.setString(5, status.toUpperCase());
            ps.setString(6, officer);
            ps.executeUpdate();

            // Get auto-generated primary key
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    addLog("CRIME_ADDED", crimeType + " at " + location + " added (ID: " + id + ")");
                    JsonUtil.sendJson(ex, 200, "{\"crime_id\":" + id + "}");
                }
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    // ── PUT /api/crimes/{id} ─────────────────────────────
    private void update(HttpExchange ex, String id) throws IOException {
        String body        = JsonUtil.readBody(ex);
        String crimeType   = JsonUtil.getJsonField(body, "crime_type");
        String location    = JsonUtil.getJsonField(body, "location");
        String description = JsonUtil.getJsonField(body, "description");
        String date        = JsonUtil.getJsonField(body, "date");
        String status      = JsonUtil.getJsonField(body, "status");
        String officer     = JsonUtil.getJsonField(body, "assigned_officer");

        String sql = "UPDATE crimes SET crime_type=?,location=?,description=?,date=?,status=?,assigned_officer=? WHERE crime_id=?";

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, crimeType);
            ps.setString(2, location);
            ps.setString(3, description);
            ps.setString(4, date);
            ps.setString(5, status != null ? status.toUpperCase() : "OPEN");
            ps.setString(6, officer);
            ps.setInt(7, Integer.parseInt(id));
            ps.executeUpdate();

            addLog("CRIME_UPDATED", "Crime #" + id + " updated — status: " + status);
            JsonUtil.sendJson(ex, 200, JsonUtil.ok("Updated"));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    // ── DELETE /api/crimes/{id} ──────────────────────────
    private void delete(HttpExchange ex, String id) throws IOException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM crimes WHERE crime_id=?")) {

            ps.setInt(1, Integer.parseInt(id));
            ps.executeUpdate();
            addLog("CRIME_DELETED", "Crime #" + id + " deleted from database");
            JsonUtil.sendJson(ex, 200, JsonUtil.ok("Deleted"));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
