package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;

import java.io.IOException;
import java.sql.*;

/** Shared helper for all handlers */
public abstract class BaseHandler implements HttpHandler {

    protected void sendCors(HttpExchange ex) throws IOException {
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        ex.sendResponseHeaders(204, -1);
    }

    /**
     * Inserts a row into audit_logs.
     * Uses JDBC PreparedStatement to prevent SQL injection.
     */
    protected void addLog(String action, String details) {
        String sql = "INSERT INTO audit_logs (action, details, user) VALUES (?,?,?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, action);
            ps.setString(2, details);
            ps.setString(3, "ADMIN");
            ps.executeUpdate();
        } catch (SQLException ignored) {}
    }

    /** Extract the last path segment as an ID, e.g. /api/crimes/42 → "42" */
    protected String extractId(HttpExchange ex) {
        String path = ex.getRequestURI().getPath();
        String[] parts = path.split("/");
        return parts[parts.length - 1];
    }
}
