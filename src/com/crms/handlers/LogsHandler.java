package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/logs, POST /api/logs */
public class LogsHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        if ("GET".equals(ex.getRequestMethod())) {
            try (Connection conn = DBConnection.getConnection();
                 PreparedStatement ps = conn.prepareStatement(
                     "SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT 50");
                 ResultSet rs = ps.executeQuery()) {
                JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
            } catch (SQLException e) {
                JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
            }
        } else if ("POST".equals(ex.getRequestMethod())) {
            String body   = JsonUtil.readBody(ex);
            String action = JsonUtil.getJsonField(body, "action");
            String details= JsonUtil.getJsonField(body, "details");
            addLog(action, details);
            JsonUtil.sendJson(ex, 200, "{\"ok\":true}");
        }
    }
}
