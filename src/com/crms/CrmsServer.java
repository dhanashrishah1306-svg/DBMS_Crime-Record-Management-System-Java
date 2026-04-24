package com.crms;

import com.crms.db.DBConnection;
import com.crms.handlers.*;
import com.crms.util.JsonUtil;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.concurrent.Executors;


public class CrmsServer {

    private static final int PORT = 3000;
    private static final String FRONTEND_DIR = "frontend";

    public static void main(String[] args) throws IOException {

        //  1. Test DB Connection 
        System.out.println("Connecting to MySQL via JDBC...");
        try (Connection testConn = DBConnection.getConnection()) {
            System.out.println(" MySQL connected — crms_db");
            addStartupLog(testConn);
        } catch (Exception e) {
            System.err.println("DB Error: " + e.getMessage());
            System.err.println("   Check DB credentials in DBConnection.java");
            System.exit(1);
        }

        // 2. Create HTTP Server
        HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

        //  3. Register API Routes
        // Dashboard
        server.createContext("/api/stats",           new StatsHandler());
        server.createContext("/api/dashboard/recent",new DashboardRecentHandler());
        server.createContext("/api/stats/by-type",   new StatsByTypeHandler());
        server.createContext("/api/heatmap",         new HeatmapHandler());
        server.createContext("/api/predict",         new PredictHandler());
        server.createContext("/api/logs",            new LogsHandler());

        // CRUD entities
        server.createContext("/api/crimes",      new CrimesHandler());
        server.createContext("/api/fir",         new FirHandler());
        server.createContext("/api/criminals",   new CriminalsHandler());
        server.createContext("/api/officers",    new OfficersHandler());
        server.createContext("/api/evidence",    new EvidenceHandler());
        server.createContext("/api/warrants",    new WarrantsHandler());

        // 4. Serve Frontend Static Files
        server.createContext("/", new StaticFileHandler(FRONTEND_DIR));

        //  5. Thread Pool & Start 
        server.setExecutor(Executors.newFixedThreadPool(10));
        server.start();

        System.out.println("-------------------------------------");
        System.out.println("  CRMS Java Server running!");
        System.out.println("  http://localhost:" + PORT + "/index.html");
        System.out.println("  http://localhost:" + PORT + "/api/stats");
        System.out.println("--------------------------------------");
    }

    private static void addStartupLog(Connection conn) {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT INTO audit_logs (action, details, user) VALUES (?,?,?)")) {
            ps.setString(1, "SYSTEM_START");
            ps.setString(2, "CRMS Java server started");
            ps.setString(3, "ADMIN");
            ps.executeUpdate();
        } catch (Exception ignored) {}
    }

    /**
     * Serves static HTML/CSS/JS files from the frontend folder.
     * This replaces Express's express.static() middleware.
     */
    static class StaticFileHandler implements HttpHandler {
        private final String baseDir;

        StaticFileHandler(String baseDir) {
            this.baseDir = baseDir;
        }

        @Override
        public void handle(HttpExchange ex) throws IOException {
            // Handle CORS preflight
            if ("OPTIONS".equals(ex.getRequestMethod())) {
                ex.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
                ex.getResponseHeaders().set("Access-Control-Allow-Methods", "GET,POST,PUT,DELETE,OPTIONS");
                ex.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
                ex.sendResponseHeaders(204, -1);
                return;
            }

            String path = ex.getRequestURI().getPath();
            if (path.equals("/") || path.isEmpty()) path = "/index.html";

            File file = new File(baseDir + path);

            if (!file.exists() || file.isDirectory()) {
                String resp = "404 Not Found";
                ex.sendResponseHeaders(404, resp.length());
                try (OutputStream os = ex.getResponseBody()) {
                    os.write(resp.getBytes());
                }
                return;
            }

            String mimeType = getMimeType(path);
            byte[] content = Files.readAllBytes(file.toPath());
            ex.getResponseHeaders().set("Content-Type", mimeType);
            ex.sendResponseHeaders(200, content.length);
            try (OutputStream os = ex.getResponseBody()) {
                os.write(content);
            }
        }

        private String getMimeType(String path) {
            if (path.endsWith(".html")) return "text/html; charset=UTF-8";
            if (path.endsWith(".css"))  return "text/css";
            if (path.endsWith(".js"))   return "application/javascript";
            if (path.endsWith(".png"))  return "image/png";
            if (path.endsWith(".jpg") || path.endsWith(".jpeg")) return "image/jpeg";
            return "application/octet-stream";
        }
    }
}
