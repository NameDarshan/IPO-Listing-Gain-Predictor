package database;

import model.IPO;
import model.HistoricalIPO;

import java.io.InputStream;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Manages database connection and handles CRUD operations for IPO records.
 * Self-healing: Creates database and tables automatically if they do not exist.
 * Resilient: Falls back to a local in-memory cache if PostgreSQL is offline/not configured.
 */
public class DatabaseManager {
    private String url;
    private String username;
    private String password;
    
    // In-memory fallback fields
    private boolean useInMemoryFallback = false;
    private final List<IPO> inMemoryIPOs = new ArrayList<>();
    private final List<HistoricalIPO> inMemoryHistoricalIPOs = new ArrayList<>();

    public DatabaseManager() {
        loadProperties();
    }

    // Load database configurations from db.properties
    private void loadProperties() {
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            Properties prop = new Properties();
            if (input == null) {
                System.err.println("Warning: db.properties not found in classpath. Falling back to default settings.");
                this.url = "jdbc:postgresql://localhost:5432/ipo_db";
                this.username = "postgres";
                this.password = "postgres";
                return;
            }
            prop.load(input);
            this.url = prop.getProperty("db.url", "jdbc:postgresql://localhost:5432/ipo_db");
            this.username = prop.getProperty("db.user", "postgres");
            this.password = prop.getProperty("db.password", "postgres");
        } catch (Exception ex) {
            System.err.println("Error reading db.properties: " + ex.getMessage());
            this.url = "jdbc:postgresql://localhost:5432/ipo_db";
            this.username = "postgres";
            this.password = "postgres";
        }
    }

    // Establish a connection with a self-healing retry block if database doesn't exist
    public Connection getConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
            return DriverManager.getConnection(url, username, password);
        } catch (ClassNotFoundException e) {
            throw new SQLException("PostgreSQL JDBC Driver not found", e);
        } catch (SQLException e) {
            // SQLState 3D000: Invalid Catalog Name (Database does not exist)
            if ("3D000".equals(e.getSQLState())) {
                System.out.println("[DB] Database does not exist. Attempting to create database dynamically...");
                createDatabase();
                return DriverManager.getConnection(url, username, password);
            } else {
                throw e;
            }
        }
    }

    // Create the database dynamically using 'postgres' catalog
    private void createDatabase() {
        if (url.lastIndexOf("/") == -1) return;
        String baseUrl = url.substring(0, url.lastIndexOf("/"));
        String dbName = url.substring(url.lastIndexOf("/") + 1);
        String defaultDbUrl = baseUrl + "/postgres";

        try (Connection conn = DriverManager.getConnection(defaultDbUrl, username, password);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE " + dbName);
            System.out.println("[DB] Database '" + dbName + "' created successfully.");
        } catch (SQLException e) {
            System.err.println("[DB] Critical: Failed to create database '" + dbName + "' dynamically: " + e.getMessage());
        }
    }

    // Automatically create tables and seed historical records
    public void initializeDatabase() {
        String createIpoTable = """
            CREATE TABLE IF NOT EXISTS ipo (
                id SERIAL PRIMARY KEY,
                ipo_name VARCHAR(150) NOT NULL UNIQUE,
                gmp_percent DOUBLE PRECISION NOT NULL,
                subscription_rate DOUBLE PRECISION NOT NULL,
                category VARCHAR(50) NOT NULL,
                predicted_gain DOUBLE PRECISION NOT NULL,
                recommendation VARCHAR(50) NOT NULL
            );
        """;

        String createHistoricalTable = """
            CREATE TABLE IF NOT EXISTS historical_ipo (
                id SERIAL PRIMARY KEY,
                ipo_name VARCHAR(150) NOT NULL UNIQUE,
                gmp_percent DOUBLE PRECISION NOT NULL,
                subscription_rate DOUBLE PRECISION NOT NULL,
                actual_listing_gain DOUBLE PRECISION NOT NULL
            );
        """;

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement()) {
            
            System.out.println("[DB] Connecting to PostgreSQL database...");
            stmt.execute(createIpoTable);
            stmt.execute(createHistoricalTable);
            System.out.println("[DB] PostgreSQL tables verified/initialized.");

            // Check if historical data is empty, if so, seed it
            seedHistoricalDataIfEmpty(conn);

        } catch (SQLException e) {
            System.err.println("\n[DB] WARNING: Could not connect to PostgreSQL on localhost:5432: " + e.getMessage());
            System.err.println("[DB] RESILIENT MODE: Falling back to in-memory temporary database.");
            System.err.println("[DB] (Note: Application will work perfectly, but data will not persist on restart.)\n");
            this.useInMemoryFallback = true;
            seedInMemoryHistoricalData();
        }
    }

    // Seed historical table with mock records
    private void seedHistoricalDataIfEmpty(Connection conn) {
        String checkSql = "SELECT COUNT(*) FROM historical_ipo";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(checkSql)) {
            if (rs.next() && rs.getInt(1) == 0) {
                System.out.println("[DB] Historical IPO table is empty. Seeding mock dataset...");
                String insertSql = """
                    INSERT INTO historical_ipo (ipo_name, gmp_percent, subscription_rate, actual_listing_gain)
                    VALUES 
                        (?, ?, ?, ?);
                """;
                try (PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
                    Object[][] seedData = getSeedData();

                    for (Object[] row : seedData) {
                        pstmt.setString(1, (String) row[0]);
                        pstmt.setDouble(2, (Double) row[1]);
                        pstmt.setDouble(3, (Double) row[2]);
                        pstmt.setDouble(4, (Double) row[3]);
                        pstmt.addBatch();
                    }
                    pstmt.executeBatch();
                    System.out.println("[DB] Seeded 10 historical IPO records successfully.");
                }
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error seeding historical data: " + e.getMessage());
        }
    }

    private void seedInMemoryHistoricalData() {
        Object[][] seedData = getSeedData();
        int id = 1;
        for (Object[] row : seedData) {
            inMemoryHistoricalIPOs.add(new HistoricalIPO(
                id++,
                (String) row[0],
                (Double) row[1],
                (Double) row[2],
                (Double) row[3]
            ));
        }
        System.out.println("[DB-MEM] Seeded 10 historical IPO records in-memory.");
    }

    private Object[][] getSeedData() {
        return new Object[][]{
            {"Tata Technologies", 85.0, 69.4, 140.0},
            {"IdeaForge Technology", 60.0, 106.0, 93.0},
            {"Mamaearth (Honasa)", 5.0, 7.6, 2.5},
            {"Senco Gold", 40.0, 77.2, 56.0},
            {"Utkarsh Small Finance", 50.0, 84.8, 92.0},
            {"IREDA", 35.0, 38.8, 87.5},
            {"JNK India", 12.0, 28.1, 49.5},
            {"Indegene Ltd", 25.0, 70.3, 45.8},
            {"Megatherm Induction (SME)", 75.0, 375.5, 98.0},
            {"Royal Sense (SME)", 10.0, 8.5, -5.0}
        };
    }

    // Save or update live IPO predictions (upsert operation)
    public void saveIPOs(List<IPO> ipos) {
        if (useInMemoryFallback) {
            int nextId = inMemoryIPOs.stream().mapToInt(IPO::getId).max().orElse(0) + 1;
            for (IPO newIpo : ipos) {
                boolean found = false;
                for (IPO existing : inMemoryIPOs) {
                    if (existing.getIpoName().equalsIgnoreCase(newIpo.getIpoName())) {
                        existing.setGmpPercent(newIpo.getGmpPercent());
                        existing.setSubscriptionRate(newIpo.getSubscriptionRate());
                        existing.setCategory(newIpo.getCategory());
                        existing.setPredictedGain(newIpo.getPredictedGain());
                        existing.setRecommendation(newIpo.getRecommendation());
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    newIpo.setId(nextId++);
                    inMemoryIPOs.add(newIpo);
                }
            }
            System.out.println("[DB-MEM] Upserted " + ipos.size() + " IPO prediction records in-memory.");
            return;
        }

        String sql = """
            INSERT INTO ipo (ipo_name, gmp_percent, subscription_rate, category, predicted_gain, recommendation)
            VALUES (?, ?, ?, ?, ?, ?)
            ON CONFLICT (ipo_name) 
            DO UPDATE SET 
                gmp_percent = EXCLUDED.gmp_percent,
                subscription_rate = EXCLUDED.subscription_rate,
                category = EXCLUDED.category,
                predicted_gain = EXCLUDED.predicted_gain,
                recommendation = EXCLUDED.recommendation;
        """;

        try (Connection conn = getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            
            for (IPO ipo : ipos) {
                pstmt.setString(1, ipo.getIpoName());
                pstmt.setDouble(2, ipo.getGmpPercent());
                pstmt.setDouble(3, ipo.getSubscriptionRate());
                pstmt.setString(4, ipo.getCategory());
                pstmt.setDouble(5, ipo.getPredictedGain());
                pstmt.setString(6, ipo.getRecommendation());
                pstmt.addBatch();
            }
            pstmt.executeBatch();
            System.out.println("[DB] Upserted " + ipos.size() + " IPO prediction records in PostgreSQL.");
        } catch (SQLException e) {
            System.err.println("[DB] Error saving IPO predictions: " + e.getMessage());
        }
    }

    // Retrieve all active IPO predictions
    public List<IPO> getAllIPOs() {
        if (useInMemoryFallback) {
            return new ArrayList<>(inMemoryIPOs);
        }

        List<IPO> ipos = new ArrayList<>();
        String sql = "SELECT * FROM ipo ORDER BY ipo_name ASC";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                IPO ipo = new IPO(
                    rs.getInt("id"),
                    rs.getString("ipo_name"),
                    rs.getDouble("gmp_percent"),
                    rs.getDouble("subscription_rate"),
                    rs.getString("category"),
                    rs.getDouble("predicted_gain"),
                    rs.getString("recommendation")
                );
                ipos.add(ipo);
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error fetching IPO records: " + e.getMessage());
        }
        return ipos;
    }

    // Retrieve historical IPO records
    public List<HistoricalIPO> getHistoricalIPOs() {
        if (useInMemoryFallback) {
            return new ArrayList<>(inMemoryHistoricalIPOs);
        }

        List<HistoricalIPO> list = new ArrayList<>();
        String sql = "SELECT * FROM historical_ipo ORDER BY actual_listing_gain DESC";

        try (Connection conn = getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            while (rs.next()) {
                HistoricalIPO hipo = new HistoricalIPO(
                    rs.getInt("id"),
                    rs.getString("ipo_name"),
                    rs.getDouble("gmp_percent"),
                    rs.getDouble("subscription_rate"),
                    rs.getDouble("actual_listing_gain")
                );
                list.add(hipo);
            }
        } catch (SQLException e) {
            System.err.println("[DB] Error fetching historical records: " + e.getMessage());
        }
        return list;
    }

    public boolean isUsingInMemoryFallback() {
        return useInMemoryFallback;
    }
}
