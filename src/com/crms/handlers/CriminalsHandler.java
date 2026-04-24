package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/criminals, POST /api/criminals, DELETE /api/criminals/{id} */
public class CriminalsHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        boolean hasId = path.matches(".*/criminals/\\d+");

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
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT * FROM criminals ORDER BY criminal_id DESC");
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void create(HttpExchange ex) throws IOException {
        String body   = JsonUtil.readBody(ex);
        String name   = JsonUtil.getJsonField(body, "name");
        String dob    = JsonUtil.getJsonField(body, "dob");
        String gender = JsonUtil.getJsonField(body, "gender");
        String address= JsonUtil.getJsonField(body, "address");
        String contact= JsonUtil.getJsonField(body, "contact");
        String desc   = JsonUtil.getJsonField(body, "description");
        String status = JsonUtil.getJsonField(body, "status");
        if (status == null) status = "AT_LARGE";

        String sql = "INSERT INTO criminals (name,dob,gender,address,contact,description,status) VALUES(?,?,?,?,?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, name);
            ps.setString(2, dob);
            ps.setString(3, gender);
            ps.setString(4, address);
            ps.setString(5, contact);
            ps.setString(6, desc);
            ps.setString(7, status);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    long id = keys.getLong(1);
                    addLog("CRIMINAL_ADDED", "Criminal profile: " + name + " added (status: " + status + ")");
                    JsonUtil.sendJson(ex, 200, "{\"criminal_id\":" + id + "}");
                }
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void delete(HttpExchange ex, String id) throws IOException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "DELETE FROM criminals WHERE criminal_id=?")) {
            ps.setInt(1, Integer.parseInt(id));
            ps.executeUpdate();
            addLog("CRIMINAL_DELETED", "Criminal #" + id + " removed from database");
            JsonUtil.sendJson(ex, 200, JsonUtil.ok("Deleted"));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
