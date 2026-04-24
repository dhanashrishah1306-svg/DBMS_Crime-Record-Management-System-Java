package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.sql.*;

/** GET /api/stats — Dashboard summary counts */
public class StatsHandler implements HttpHandler {
    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String sql = "SELECT " +
            "(SELECT COUNT(*) FROM crimes)                              AS total_crimes," +
            "(SELECT COUNT(*) FROM crimes WHERE status='OPEN')          AS open_cases," +
            "(SELECT COUNT(*) FROM crimes WHERE status='CLOSED')        AS closed_cases," +
            "(SELECT COUNT(*) FROM crimes WHERE status='CRITICAL')      AS critical_cases," +
            "(SELECT COUNT(*) FROM crimes WHERE status='PENDING')       AS pending_cases," +
            "(SELECT COUNT(*) FROM fir)                                 AS total_firs," +
            "(SELECT COUNT(*) FROM criminals)                           AS total_criminals," +
            "(SELECT COUNT(*) FROM criminals WHERE status='IN_CUSTODY') AS in_custody," +
            "(SELECT COUNT(*) FROM evidence)                            AS total_evidence," +
            "(SELECT COUNT(*) FROM warrants WHERE status='ACTIVE')      AS active_warrants";

        // ── JDBC: Connection → PreparedStatement → ResultSet ──
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            if (rs.next()) {
                JsonUtil.sendJson(ex, 200, JsonUtil.rowToJson(rs));
            } else {
                JsonUtil.sendJson(ex, 200, "{}");
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
    private void sendCors(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        ex.sendResponseHeaders(204, -1);
    }
}
