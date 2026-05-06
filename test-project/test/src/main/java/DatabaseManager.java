import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class DatabaseManager {

    // 資料庫檔案名稱，執行後會在專案根目錄產生這個檔案
    private static final String DB_URL = "jdbc:sqlite:ticket_history.db";

    /**
     * 初始化資料庫與資料表
     * 建議在應用程式剛啟動時呼叫此方法
     */
    public static void initializeDatabase() {
        // SQL 語法：建立一個名為 search_history 的資料表
        String createTableSQL = "CREATE TABLE IF NOT EXISTS search_history ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "url TEXT NOT NULL, "
                + "keyword TEXT NOT NULL, "
                + "status TEXT NOT NULL, " // 例如："開始監控"、"搶票成功"
                + "timestamp TEXT NOT NULL"
                + ");";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {
            
            // 執行建表 SQL
            stmt.execute(createTableSQL);
            System.out.println("✅ 資料庫與資料表初始化成功！");
            
        } catch (Exception e) {
            System.err.println("❌ 資料庫初始化失敗: " + e.getMessage());
        }
    }

    /**
     * 儲存查詢與監控紀錄
     * * @param url 目標網址
     * @param keyword 關鍵字
     * @param status 當前狀態 (如: "開始監控", "發現票券")
     */
    public static void saveRecord(String url, String keyword, String status) {
        String insertSQL = "INSERT INTO search_history(url, keyword, status, timestamp) VALUES(?,?,?,?)";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertSQL)) {

            // 取得當下時間
            String currentTime = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));

            // 將參數填入 SQL 語句
            pstmt.setString(1, url);
            pstmt.setString(2, keyword);
            pstmt.setString(3, status);
            pstmt.setString(4, currentTime);

            pstmt.executeUpdate();
            System.out.println("💾 紀錄已儲存 -> 狀態: " + status);

        } catch (Exception e) {
            System.err.println("❌ 儲存紀錄失敗: " + e.getMessage());
        }
    }
    /**
     * 讀取最新的 10 筆歷史紀錄
     */
    public static String getRecentHistory() {
        StringBuilder historyText = new StringBuilder("=== 最近 10 筆歷史紀錄 ===\n");
        String querySQL = "SELECT * FROM search_history ORDER BY id DESC LIMIT 10";

        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement();
             java.sql.ResultSet rs = stmt.executeQuery(querySQL)) {

            while (rs.next()) {
                historyText.append(String.format("[%s] 網址: %s | 狀態: %s\n",
                        rs.getString("timestamp"),
                        rs.getString("url"),
                        rs.getString("status")));
            }
        } catch (Exception e) {
            return "讀取紀錄失敗: " + e.getMessage();
        }
        return historyText.toString();
    }
}