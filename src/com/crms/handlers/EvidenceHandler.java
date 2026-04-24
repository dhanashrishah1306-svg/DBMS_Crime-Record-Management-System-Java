package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/evidence, POST /api/evidence, DELETE /api/evidence/{id} */
public class EvidenceHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        boolean hasId = path.matches(".*/evidence/\\d+");

        if ("GET".equals(method) && !hasId) {
            getAll(ex);
        } else if ("POST".equals(method) && !hasId) {
            create(ex);
        } else if ("DELETE".equals(method) && hasId) {
            delete(ex, extractId(ex));
        } else {
            JsonUtil.sendJson(ex, 405, JsonUtil.error("Method Not Allowed"));
        }
    }

    private void getAll(HttpExchange ex) throws IOException {
        String sql = "SELECT e.*, c.crime_type, c.location AS crime_location " +
                     "FROM evidence e LEFT JOIN crimes c ON e.crime_id = c.crime_id " +
                     "ORDER BY e.collected_at DESC";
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
        String crimeId    = JsonUtil.getJsonField(body, "crime_id");
        String title      = JsonUtil.getJsonField(body, "title");
        String fileType   = JsonUtil.getJsonField(body, "file_type");
        String filePath   = JsonUtil.getJsonField(body, "file_path");
        String desc       = JsonUtil.getJsonField(body, "description");
        String collectedBy= JsonUtil.getJsonField(body, "collected_by");

        String sql = "INSERT INTO evidence (crime_id,title,file_type,file_path,description,collected_by) VALUES(?,?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (crimeId != null && !crimeId.equals("null")) ps.setInt(1, Integer.parseInt(crimeId));
            else ps.setNull(1, Types.INTEGER);
            ps.setString(2, title);
            ps.setString(3, fileType);
            ps.setString(4, filePath);
            ps.setString(5, desc);
            ps.setString(6, collectedBy);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    addLog("EVIDENCE_ADDED", "Evidence \"" + title + "\" (" + fileType + ") added for Crime #" + crimeId);
                    JsonUtil.sendJson(ex, 200, "{\"evidence_id\":" + id + "}");
                }
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void delete(HttpExchange ex, String id) throws IOException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM evidence WHERE evidence_id=?")) {
            ps.setInt(1, Integer.parseInt(id));
            ps.executeUpdate();
            addLog("EVIDENCE_DELETED", "Evidence #" + id + " removed");
            JsonUtil.sendJson(ex, 200, JsonUtil.ok("Deleted"));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
