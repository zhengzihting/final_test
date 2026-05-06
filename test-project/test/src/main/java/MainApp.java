import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainApp extends Application {

    private TicketMonitor monitor;
    private TextArea logArea;

    @Override
    public void start(Stage primaryStage) {
        // 1. 初始化資料庫
        DatabaseManager.initializeDatabase();

        // 2. 建立 UI 元件
        Label urlLabel = new Label("售票網址:");
        TextField urlInput = new TextField("https://example.com/tickets");
        urlInput.setPrefWidth(300);

        Label keywordLabel = new Label("關鍵字:");
        TextField keywordInput = new TextField("立即購票");

        Button startBtn = new Button("▶ 開始監控");
        Button stopBtn = new Button("⏹ 停止");
        Button historyBtn = new Button("📜 讀取歷史紀錄");

        // 日誌顯示區
        logArea = new TextArea();
        logArea.setEditable(false); // 設定為唯讀
        logArea.setPrefHeight(300);
        logArea.setStyle("-fx-font-family: 'Consolas'; -fx-font-size: 14px;");

        // 3. 佈局設定 (Layout)
        HBox inputLayout1 = new HBox(10, urlLabel, urlInput);
        HBox inputLayout2 = new HBox(10, keywordLabel, keywordInput);
        HBox buttonLayout = new HBox(10, startBtn, stopBtn, historyBtn);
        
        VBox mainLayout = new VBox(15, inputLayout1, inputLayout2, buttonLayout, logArea);
        mainLayout.setPadding(new Insets(20)); // 設定邊距

        // 4. 設定按鈕點擊事件
        startBtn.setOnAction(e -> {
            String url = urlInput.getText();
            String keyword = keywordInput.getText();
            
            appendLog("準備啟動監控...");
            startBtn.setDisable(true); // 避免重複點擊
            
            // 建立監控器，並將 appendLog 方法當作回調傳入
            monitor = new TicketMonitor(url, keyword, this::appendLog);
            monitor.startMonitoring(5); // 每 5 秒執行一次
        });

        stopBtn.setOnAction(e -> {
            if (monitor != null) {
                monitor.stopMonitoring();
                startBtn.setDisable(false); // 恢復開始按鈕
            }
        });

        historyBtn.setOnAction(e -> {
            String history = DatabaseManager.getRecentHistory();
            appendLog(history);
        });

        // 5. 設定並顯示視窗
        Scene scene = new Scene(mainLayout, 500, 500);
        primaryStage.setTitle("搶票與監控系統");
        primaryStage.setScene(scene);
        
        // 當視窗關閉時，確保所有背景程式都關閉
        primaryStage.setOnCloseRequest(e -> {
            if (monitor != null) monitor.stopMonitoring();
            Platform.exit();
            System.exit(0);
        });
        
        primaryStage.show();
    }

    /**
     * 安全地將文字更新到 UI 上
     */
    private void appendLog(String message) {
        // Platform.runLater 確保這段程式碼在 JavaFX 的 UI 執行緒上執行
        Platform.runLater(() -> {
            logArea.appendText(message + "\n");
        });
    }

    public static void main(String[] args) {
        launch(args); // 啟動 JavaFX 應用程式
    }
}