package smart.grid.and.load.shedding.management;
import java.sql.*;

public class SmartGridAndLoadSheddingManagement {
    static final String DB_URL = "jdbc:mysql://localhost:3306/smart_grid";
    static final String USER = "root";
    static final String PASS = ""; 
    
    // গ্রিডের মোট ক্ষমতা
    static final int MAX_GRID_CAPACITY = 500; 

    public static void main(String[] args) {
        System.out.println("--- Smart Grid Management System Starting ---");
        
        try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASS)) {
            System.out.println("Database Connected Successfully!\n");
            
            while (true) {
                performComplexLoadShedding(conn);
                System.out.println("\n--- Waiting 5 seconds for next update ---\n");
                Thread.sleep(5000); 
            }
            
        } catch (SQLException | InterruptedException e) {
            System.out.println("Error in System!");
            e.printStackTrace();
        }
    }

    public static void performComplexLoadShedding(Connection conn) throws SQLException {
        // ১. আগে চেক করা হচ্ছে কোনো জোন তার নিজস্ব ক্যাপাসিটির চেয়ে বেশি লোড নিচ্ছে কি না
        checkLocalZoneOverload(conn);

        int totalCurrentLoad = 0;
        String totalLoadQuery = "SELECT SUM(current_load) as total FROM zones WHERE status='ON'";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(totalLoadQuery)) {
            if (rs.next()) {
                totalCurrentLoad = rs.getInt("total");
            }
        }

        System.out.println("[GRID STATUS] Total Grid Load: " + totalCurrentLoad + "MW / Max: " + MAX_GRID_CAPACITY + "MW");

        // ২. গ্রিড ওভারলোড লজিক (আগের মতোই)
        if (totalCurrentLoad > MAX_GRID_CAPACITY) {
            System.out.println("!!! ALERT: GRID OVERLOADED !!!");
            
            String fetchZones = "SELECT * FROM zones WHERE status='ON' ORDER BY is_priority ASC";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(fetchZones)) {
                while (rs.next() && totalCurrentLoad > MAX_GRID_CAPACITY) {
                    int id = rs.getInt("zone_id");
                    String name = rs.getString("zone_name");
                    int load = rs.getInt("current_load");
                    boolean isPriority = rs.getBoolean("is_priority");

                    if (!isPriority) {
                        updateZoneStatus(conn, id, "OFF");
                        saveLogEntry(conn, id, "AUTO_OFF_OVERLOAD", load);
                        totalCurrentLoad -= load;
                        System.out.println("[ACTION] Shedding performed on: " + name);
                    }
                }
            }
        } else {
            // ৩. পাওয়ার রিকভারি লজিক
            String recoveryQuery = "SELECT * FROM zones WHERE status='OFF' ORDER BY is_priority DESC";
            try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(recoveryQuery)) {
                while (rs.next()) {
                    int id = rs.getInt("zone_id");
                    int load = rs.getInt("current_load");
                    int cap = rs.getInt("max_capacity");

                    // যদি রিস্টোর করার পর লোড লিমিটের মধ্যে থাকে এবং জোনটি ক্যাপাসিটি ক্রস না করে
                    if ((totalCurrentLoad + load <= (MAX_GRID_CAPACITY * 0.9)) && (load <= cap)) { 
                        if (isUnderMaintenance(conn, id)) {
                            System.out.println("[SKIP] Zone ID " + id + " is under Maintenance.");
                            continue;
                        }
                        updateZoneStatus(conn, id, "ON");
                        totalCurrentLoad += load;
                        System.out.println("[RECOVERY] Restoring power to Zone ID: " + id);
                    }
                }
            }
        }
        
        recordAllZonesHistory(conn);
    }

    // --- নতুন যোগ করা মেথড: লোকাল ক্যাপাসিটি চেক ---
    public static void checkLocalZoneOverload(Connection conn) throws SQLException {
        String query = "SELECT * FROM zones WHERE status='ON'";
        try (Statement stmt = conn.createStatement(); ResultSet rs = stmt.executeQuery(query)) {
            while (rs.next()) {
                int id = rs.getInt("zone_id");
                String name = rs.getString("zone_name");
                int load = rs.getInt("current_load");
                int cap = rs.getInt("max_capacity");
                boolean isPriority = rs.getBoolean("is_priority");

                // যদি জোনটি হাই প্রায়োরিটি না হয় এবং লোড ক্যাপাসিটি ক্রস করে
                if (load > cap && !isPriority) {
                    updateZoneStatus(conn, id, "OFF");
                    saveLogEntry(conn, id, "LOCAL_OVERLOAD", load);
                    System.out.println("[LOCAL ALERT] Zone " + name + " exceeded its capacity (" + cap + "MW). Shutting down.");
                }
            }
        }
    }

    public static void recordAllZonesHistory(Connection conn) throws SQLException {
        String fetchAll = "SELECT zone_id, current_load FROM zones";
        String insertHistory = "INSERT INTO load_history (zone_id, recorded_load) VALUES (?, ?)";
        try (Statement stmt = conn.createStatement(); 
             ResultSet rs = stmt.executeQuery(fetchAll);
             PreparedStatement pstmt = conn.prepareStatement(insertHistory)) {
            while (rs.next()) {
                pstmt.setInt(1, rs.getInt("zone_id"));
                pstmt.setInt(2, rs.getInt("current_load"));
                pstmt.executeUpdate();
            }
        }
    }

    public static boolean isUnderMaintenance(Connection conn, int zoneId) throws SQLException {
        String checkSQL = "SELECT COUNT(*) FROM maintenance_logs WHERE zone_id = ? AND status = 'Pending'";
        try (PreparedStatement pstmt = conn.prepareStatement(checkSQL)) {
            pstmt.setInt(1, zoneId);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) return rs.getInt(1) > 0;
            }
        }
        return false;
    }

    public static void saveLogEntry(Connection conn, int zoneId, String action, int currentLoad) throws SQLException {
        String logSQL = "INSERT INTO load_shedding_logs (zone_id, action, load_at_time) VALUES (?, ?, ?)";
        try (PreparedStatement pstmt = conn.prepareStatement(logSQL)) {
            pstmt.setInt(1, zoneId);
            pstmt.setString(2, action);
            pstmt.setInt(3, currentLoad);
            pstmt.executeUpdate();
        }
    }

    public static void updateZoneStatus(Connection conn, int id, String status) throws SQLException {
        String updateSQL = "UPDATE zones SET status = ? WHERE zone_id = ?";
        try (PreparedStatement pstmt = conn.prepareStatement(updateSQL)) {
            pstmt.setString(1, status);
            pstmt.setInt(2, id);
            pstmt.executeUpdate();
        }
    }
}