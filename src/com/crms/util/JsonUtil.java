package com.crms.util;

import com.sun.net.httpserver.HttpExchange;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.Scanner;

/**
 * Utility class for HTTP + JSON operations.
 * Builds JSON strings manually (no external JSON library needed).
 */
public class JsonUtil {

    /** Send a JSON string response */
    public static void sendJson(HttpExchange ex, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json");
        ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
        ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
        ex.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }

    /** Read request body as String */
    public static String readBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody();
             Scanner scanner = new Scanner(is, "UTF-8")) {
            return scanner.useDelimiter("\\A").hasNext() ? scanner.next() : "";
        }
    }

    /** Convert a ResultSet row to a JSON object string */
    public static String rowToJson(ResultSet rs) throws SQLException {
        ResultSetMetaData meta = rs.getMetaData();
        int cols = meta.getColumnCount();
        StringBuilder sb = new StringBuilder("{");
        for (int i = 1; i <= cols; i++) {
            if (i > 1) sb.append(",");
            String colName = meta.getColumnLabel(i);
            Object val = rs.getObject(i);
            sb.append("\"").append(escapeJson(colName)).append("\":");
            appendValue(sb, val);
        }
        sb.append("}");
        return sb.toString();
    }

    /** Convert entire ResultSet to JSON array */
    public static String resultSetToJsonArray(ResultSet rs) throws SQLException {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        while (rs.next()) {
            if (!first) sb.append(",");
            sb.append(rowToJson(rs));
            first = false;
        }
        sb.append("]");
        return sb.toString();
    }

    private static void appendValue(StringBuilder sb, Object val) {
        if (val == null) {
            sb.append("null");
        } else if (val instanceof Number) {
            sb.append(val);
        } else if (val instanceof Boolean) {
            sb.append(val);
        } else {
            sb.append("\"").append(escapeJson(val.toString())).append("\"");
        }
    }

    /** Escape special characters in JSON strings */
    public static String escapeJson(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    /**
     * Very simple JSON parser — extracts a string field from a JSON body.
     * Parses  "key": "value"  or  "key": null  or  "key": 123
     */
    public static String getJsonField(String json, String key) {
        // Try quoted string value
        String pattern = "\"" + key + "\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"";
        java.util.regex.Matcher m =
            java.util.regex.Pattern.compile(pattern).matcher(json);
        if (m.find()) return m.group(1).replace("\\\"", "\"").replace("\\n", "\n");

        // Try unquoted (number/boolean/null) value
        String pattern2 = "\"" + key + "\"\\s*:\\s*([^,}\\]]+)";
        java.util.regex.Matcher m2 =
            java.util.regex.Pattern.compile(pattern2).matcher(json);
        if (m2.find()) {
            String v = m2.group(1).trim();
            return v.equals("null") ? null : v;
        }
        return null;
    }

    public static String error(String msg) {
        return "{\"error\":\"" + escapeJson(msg) + "\"}";
    }

    public static String ok(String msg) {
        return "{\"message\":\"" + escapeJson(msg) + "\"}";
    }
}
