import api.IPOApiClient;
import database.DatabaseManager;
import history.HistoricalData;
import model.IPO;
import model.HistoricalIPO;
import predictor.GainPredictor;
import util.DisplayHelper;

import com.google.gson.Gson;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Entry point of the IPO Listing Gain Predictor.
 * Initializes the database, starts the built-in HTTP server, and serves web requests.
 */
public class Main {
    private static final int PORT = 8080;
    private static DatabaseManager dbManager;
    private static IPOApiClient apiClient;
    private static GainPredictor predictor;
    private static HistoricalData historicalData;
    private static Gson gson;

    public static void main(String[] args) {
        System.out.println("=================================================");
        System.out.println("     IPO Listing Gain Predictor Backend Server   ");
        System.out.println("=================================================");

        // 1. Initialize core layers
        dbManager = new DatabaseManager();
        dbManager.initializeDatabase(); // Self-healing creation of database/tables
        
        apiClient = new IPOApiClient();
        predictor = new GainPredictor();
        historicalData = new HistoricalData(dbManager);
        gson = new Gson();

        // 2. Perform initial sync on startup
        syncIPOs();

        // 3. Start the Web Server
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);
            
            // Register API handlers
            server.createContext("/api/ipos", new IposHandler());
            server.createContext("/api/ipos/top", new TopIposHandler());
            server.createContext("/api/ipos/historical", new HistoricalIposHandler());
            server.createContext("/api/ipos/sync", new SyncHandler());
            
            // Register static file handler for dashboard UI
            server.createContext("/", new StaticFileHandler());
            
            server.setExecutor(null); // default executor
            server.start();
            
            System.out.println("\n[SERVER] Web application dashboard ready at: http://localhost:" + PORT);
            System.out.println("[SERVER] Press Ctrl+C to terminate the process.");
            System.out.println("=================================================");
        } catch (IOException e) {
            System.err.println("[SERVER] Critical: Failed to start web server: " + e.getMessage());
        }
    }

    /**
     * Helper to fetch current IPO listings, predict gains, and save to database.
     */
    private static synchronized int syncIPOs() {
        System.out.println("\n[SYNC] Initiating live IPO data synchronization...");
        
        // Fetch raw data
        List<IPO> rawIPOs = apiClient.fetchLiveIPOs();
        
        // Run predictor algorithms
        List<IPO> predictedIPOs = predictor.predictBatch(rawIPOs);
        
        // Save to Database (upsert)
        dbManager.saveIPOs(predictedIPOs);
        System.out.println("[SYNC] Synchronization completed successfully.");

        // Print table preview in console
        List<IPO> currentDbIPOs = dbManager.getAllIPOs();
        DisplayHelper.printIPOTable(currentDbIPOs);

        return predictedIPOs.size();
    }

    // --- HTTP HANDLERS ---

    /**
     * Handler to serve static frontend dashboard files (HTML, CSS, JS).
     */
    static class StaticFileHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String path = exchange.getRequestURI().getPath();
            
            // Map empty path or root request to index.html
            String fileName = path.equals("/") ? "index.html" : path.substring(1);

            // Prevent basic directory traversal
            if (fileName.contains("..") || fileName.contains("\\") || fileName.startsWith("/")) {
                sendErrorResponse(exchange, 400, "Bad Request");
                return;
            }

            Path filePath = Paths.get("web", fileName);
            if (!Files.exists(filePath) || Files.isDirectory(filePath)) {
                // If requesting api or non-existent files, check next
                if (path.startsWith("/api/")) {
                    sendErrorResponse(exchange, 404, "API Endpoint Not Found");
                } else {
                    sendErrorResponse(exchange, 404, "File Not Found: " + fileName);
                }
                return;
            }

            // Detect Content-Type based on extension
            String contentType = "text/plain";
            if (fileName.endsWith(".html")) {
                contentType = "text/html; charset=utf-8";
            } else if (fileName.endsWith(".css")) {
                contentType = "text/css; charset=utf-8";
            } else if (fileName.endsWith(".js")) {
                contentType = "application/javascript; charset=utf-8";
            } else if (fileName.endsWith(".png")) {
                contentType = "image/png";
            } else if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
                contentType = "image/jpeg";
            } else if (fileName.endsWith(".ico")) {
                contentType = "image/x-icon";
            }

            byte[] bytes = Files.readAllBytes(filePath);
            sendBytesResponse(exchange, 200, bytes, contentType);
        }
    }

    /**
     * API Handler for `/api/ipos`
     * Supports search query, sort criteria, sort order, and category filters on the backend.
     */
    static class IposHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendErrorResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            // Fetch from database
            List<IPO> ipos = dbManager.getAllIPOs();

            // Extract query parameters
            String query = exchange.getRequestURI().getQuery();
            Map<String, String> params = parseQueryParams(query);

            String search = params.getOrDefault("search", "");
            String category = params.getOrDefault("category", "All");
            String sortBy = params.getOrDefault("sort", "name");
            String order = params.getOrDefault("order", "asc");

            // 1. Filter using Java Streams (DSA search)
            ipos = predictor.filterIPOs(ipos, search, category);

            // 2. Sort using Comparators (DSA sorting)
            boolean ascending = "asc".equalsIgnoreCase(order);
            ipos = predictor.sortIPOs(ipos, sortBy, ascending);

            // Calculate current stats dynamically for the page
            Map<String, Object> stats = predictor.computeStats(ipos);

            Map<String, Object> responseData = new HashMap<>();
            responseData.put("ipos", ipos);
            responseData.put("stats", stats);

            String jsonResponse = gson.toJson(responseData);
            sendJsonResponse(exchange, 200, jsonResponse);
        }
    }

    /**
     * API Handler for `/api/ipos/top`
     * Retrieves the top 5 IPOs based on predicted gain using PriorityQueue (Max Heap).
     */
    static class TopIposHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendErrorResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            List<IPO> allIpos = dbManager.getAllIPOs();
            // DSA: PriorityQueue Max Heap logic to fetch top 5
            List<IPO> top5 = predictor.getTopIPOs(allIpos, 5);

            String jsonResponse = gson.toJson(top5);
            sendJsonResponse(exchange, 200, jsonResponse);
        }
    }

    /**
     * API Handler for `/api/ipos/historical`
     * Returns historical IPO dataset along with correlation analysis (Pearson Correlation).
     */
    static class HistoricalIposHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendErrorResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            List<HistoricalIPO> history = historicalData.getHistoricalIPOs();
            double gmpCorrelation = historicalData.calculateGmpListingGainCorrelation();
            double subCorrelation = historicalData.calculateSubscriptionListingGainCorrelation();

            Map<String, Object> responseData = new HashMap<>();
            responseData.put("history", history);
            responseData.put("gmpListingCorrelation", gmpCorrelation);
            responseData.put("subscriptionListingCorrelation", subCorrelation);

            String jsonResponse = gson.toJson(responseData);
            sendJsonResponse(exchange, 200, jsonResponse);
        }
    }

    /**
     * API Handler for `/api/ipos/sync`
     * Re-runs live data sync.
     */
    static class SyncHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Support POST or GET for simplicity in dashboard reload triggers
            if (!"POST".equalsIgnoreCase(exchange.getRequestMethod()) && !"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                sendErrorResponse(exchange, 405, "Method Not Allowed");
                return;
            }

            try {
                int count = syncIPOs();
                Map<String, Object> result = new HashMap<>();
                result.put("success", true);
                result.put("message", "Synchronized " + count + " IPOs successfully.");
                result.put("count", count);

                sendJsonResponse(exchange, 200, gson.toJson(result));
            } catch (Exception e) {
                Map<String, Object> result = new HashMap<>();
                result.put("success", false);
                result.put("message", "Sync failed: " + e.getMessage());
                sendJsonResponse(exchange, 500, gson.toJson(result));
            }
        }
    }

    // --- UTILITY SERVER METHODS ---

    private static Map<String, String> parseQueryParams(String query) {
        Map<String, String> params = new HashMap<>();
        if (query == null || query.isBlank()) {
            return params;
        }
        String[] pairs = query.split("&");
        for (String pair : pairs) {
            String[] idx = pair.split("=");
            try {
                String key = URLDecoder.decode(idx[0], StandardCharsets.UTF_8);
                String value = idx.length > 1 ? URLDecoder.decode(idx[1], StandardCharsets.UTF_8) : "";
                params.put(key, value);
            } catch (Exception e) {
                // Ignore decoding errors for bad inputs
            }
        }
        return params;
    }

    private static void sendJsonResponse(HttpExchange exchange, int statusCode, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        sendBytesResponse(exchange, statusCode, bytes, "application/json; charset=utf-8");
    }

    private static void sendErrorResponse(HttpExchange exchange, int statusCode, String message) throws IOException {
        Map<String, Object> error = new HashMap<>();
        error.put("error", true);
        error.put("message", message);
        String json = gson.toJson(error);
        sendJsonResponse(exchange, statusCode, json);
    }

    private static void sendBytesResponse(HttpExchange exchange, int statusCode, byte[] bytes, String contentType) throws IOException {
        // Enable CORS (Cross-Origin Resource Sharing)
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type,Authorization");
        exchange.getResponseHeaders().set("Content-Type", contentType);
        
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
