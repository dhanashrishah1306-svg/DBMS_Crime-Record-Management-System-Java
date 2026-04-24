package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/** GET /api/predict — Predictive analysis */
public class PredictHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String locSql =
            "SELECT location, COUNT(*) AS total," +
            " SUM(status IN ('OPEN','CRITICAL')) AS active," +
            " SUM(status='CRITICAL') AS critical," +
            " GROUP_CONCAT(DISTINCT crime_type ORDER BY crime_type SEPARATOR ', ') AS crime_types" +
            " FROM crimes GROUP BY location ORDER BY total DESC";

        String trendSql =
            "SELECT crime_type, COUNT(*) AS count," +
            " SUM(status='OPEN') AS open, SUM(status='CRITICAL') AS critical" +
            " FROM crimes GROUP BY crime_type ORDER BY count DESC";

        String monthSql =
            "SELECT DATE_FORMAT(date,'%b %Y') AS month," +
            " COUNT(*) AS count FROM crimes GROUP BY month ORDER BY MIN(date) DESC LIMIT 6";

        try (Connection conn = DBConnection.getConnection()) {

            // --- Locations ---
            List<String> locList = new ArrayList<>();
            long maxTotal = 1;
            try (PreparedStatement ps = conn.prepareStatement(locSql);
                 ResultSet rs = ps.executeQuery()) {
                boolean first = true;
                while (rs.next()) {
                    long total    = rs.getLong("total");
                    long critical = rs.getLong("critical");
                    long active   = rs.getLong("active");
                    String loc    = rs.getString("location");
                    String types  = rs.getString("crime_types");
                    if (first) { maxTotal = total; first = false; }
                    long riskScore = Math.round((total * 100.0) / maxTotal);
                    String riskLevel = critical > 0 ? "CRITICAL"
                        : total >= maxTotal * 0.6 ? "HIGH"
                        : total >= maxTotal * 0.3 ? "MEDIUM" : "LOW";
                    locList.add("{\"location\":\"" + JsonUtil.escapeJson(loc) + "\"" +
                        ",\"total\":" + total +
                        ",\"active\":" + active +
                        ",\"critical\":" + critical +
                        ",\"crime_types\":\"" + JsonUtil.escapeJson(types == null ? "" : types) + "\"" +
                        ",\"risk_score\":" + riskScore +
                        ",\"risk_level\":\"" + riskLevel + "\"}");
                }
            }

            // --- Trends ---
            List<String> trendList = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(trendSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    trendList.add("{\"crime_type\":\"" + JsonUtil.escapeJson(rs.getString("crime_type")) + "\"" +
                        ",\"count\":" + rs.getLong("count") +
                        ",\"open\":" + rs.getLong("open") +
                        ",\"critical\":" + rs.getLong("critical") + "}");
                }
            }

            // --- Months ---
            List<String> monthList = new ArrayList<>();
            try (PreparedStatement ps = conn.prepareStatement(monthSql);
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    monthList.add("{\"month\":\"" + JsonUtil.escapeJson(rs.getString("month")) + "\"" +
                        ",\"count\":" + rs.getLong("count") + "}");
                }
            }

            String json = "{\"locations\":[" + String.join(",", locList) + "]" +
                          ",\"trends\":[" + String.join(",", trendList) + "]" +
                          ",\"months\":[" + String.join(",", monthList) + "]}";
            JsonUtil.sendJson(ex, 200, json);

        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
