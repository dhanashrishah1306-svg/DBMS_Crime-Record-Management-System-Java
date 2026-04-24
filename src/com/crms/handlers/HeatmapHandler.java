package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/heatmap — Officer workload */
public class HeatmapHandler extends BaseHandler {
    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }
        String sql =
            "SELECT assigned_officer AS name," +
            " COUNT(*) AS total," +
            " SUM(status='CRITICAL') AS critical," +
            " SUM(status='OPEN') AS open_cases," +
            " SUM(status='PENDING') AS pending," +
            " SUM(status='CLOSED') AS closed" +
            " FROM crimes WHERE assigned_officer IS NOT NULL" +
            " GROUP BY assigned_officer ORDER BY total DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
