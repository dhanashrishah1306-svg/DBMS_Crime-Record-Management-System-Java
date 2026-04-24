package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/officers — with JOIN to police_stations */
public class OfficersHandler extends BaseHandler {
    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }
        String sql = "SELECT o.*, s.station_name FROM officers o " +
                     "LEFT JOIN police_stations s ON o.station_id = s.station_id " +
                     "ORDER BY o.officer_id";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
