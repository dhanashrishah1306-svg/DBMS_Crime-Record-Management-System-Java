package com.crms.handlers;

import com.crms.db.DBConnection;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;

import java.io.IOException;
import java.sql.*;

/** GET /api/fir, POST /api/fir, DELETE /api/fir/{id} */
public class FirHandler extends BaseHandler {

    @Override
    public void handle(HttpExchange ex) throws IOException {
        if ("OPTIONS".equals(ex.getRequestMethod())) { sendCors(ex); return; }

        String path   = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        boolean hasId = path.matches(".*/fir/\\d+");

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
                 "SELECT * FROM fir ORDER BY created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            JsonUtil.sendJson(ex, 200, JsonUtil.resultSetToJsonArray(rs));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void create(HttpExchange ex) throws IOException {
        String body = JsonUtil.readBody(ex);
        String complainantName    = JsonUtil.getJsonField(body, "complainant_name");
        String contactNumber      = JsonUtil.getJsonField(body, "contact_number");
        String complainantAddress = JsonUtil.getJsonField(body, "complainant_address");
        String crimeType          = JsonUtil.getJsonField(body, "crime_type");
        String incidentLocation   = JsonUtil.getJsonField(body, "incident_location");
        String incidentDatetime   = JsonUtil.getJsonField(body, "incident_datetime");
        String description        = JsonUtil.getJsonField(body, "description");
        String witnessName        = JsonUtil.getJsonField(body, "witness_name");
        String policeStation      = JsonUtil.getJsonField(body, "police_station");
        String receivingOfficer   = JsonUtil.getJsonField(body, "receiving_officer");

        try (Connection conn = DBConnection.getConnection()) {
            // Count existing FIRs to generate FIR number
            int count = 0;
            try (PreparedStatement countPs = conn.prepareStatement("SELECT COUNT(*) AS cnt FROM fir");
                 ResultSet countRs = countPs.executeQuery()) {
                if (countRs.next()) count = countRs.getInt("cnt");
            }
            String firNumber = String.format("FIR-%04d", count + 1);

            String sql = "INSERT INTO fir (fir_number,complainant_name,contact_number,complainant_address," +
                "crime_type,incident_location,incident_datetime,description," +
                "witness_name,police_station,receiving_officer,status) VALUES(?,?,?,?,?,?,?,?,?,?,?,'OPEN')";

            try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setString(1,  firNumber);
                ps.setString(2,  complainantName);
                ps.setString(3,  contactNumber);
                ps.setString(4,  complainantAddress);
                ps.setString(5,  crimeType);
                ps.setString(6,  incidentLocation);
                ps.setString(7,  incidentDatetime);
                ps.setString(8,  description);
                ps.setString(9,  witnessName);
                ps.setString(10, policeStation);
                ps.setString(11, receivingOfficer);
                ps.executeUpdate();

                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        long id = keys.getLong(1);
                        addLog("FIR_REGISTERED", firNumber + " filed at " + policeStation + " by " + receivingOfficer);
                        JsonUtil.sendJson(ex, 200,
                            "{\"fir_id\":" + id + ",\"fir_number\":\"" + firNumber + "\"}");
                    }
                }
            }
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }

    private void delete(HttpExchange ex, String id) throws IOException {
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM fir WHERE fir_id=?")) {
            ps.setInt(1, Integer.parseInt(id));
            ps.executeUpdate();
            addLog("FIR_DELETED", "FIR #" + id + " deleted");
            JsonUtil.sendJson(ex, 200, JsonUtil.ok("Deleted"));
        } catch (SQLException e) {
            JsonUtil.sendJson(ex, 500, JsonUtil.error(e.getMessage()));
        }
    }
}
