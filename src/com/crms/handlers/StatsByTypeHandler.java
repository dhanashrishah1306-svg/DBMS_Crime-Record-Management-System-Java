package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/stats/by-type */
public class StatsByTypeHandler extends BaseHandler {
    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                 "SELECT crime_type, COUNT(*) AS count FROM crimes GROUP BY crime_type ORDER BY count DESC");
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
