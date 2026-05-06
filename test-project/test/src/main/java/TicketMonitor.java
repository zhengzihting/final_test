import com.microsoft.playwright.*;
import java.awt.*;
import java.io.File;
import java.net.URI;
import java.util.Random;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public class TicketMonitor {
    private final String targetUrl;
    private final String keyword;
    private final int intervalSeconds;
    private final ScheduledExecutorService scheduler;
    private volatile boolean isTicketFound = false; // ✅ 新增 volatile 確保跨執行緒狀態正確
    private final Consumer<String> uiLogger;
    private final Random random = new Random();

    // Playwright 相關物件
    private Playwright playwright;
    private Browser browser;
    private BrowserContext context;
    private Page page;

    public TicketMonitor(String targetUrl, String keyword, Consumer<String> uiLogger) {
        this.targetUrl = targetUrl;
        this.keyword = keyword;
        this.uiLogger = uiLogger;
        this.intervalSeconds = 5;
        this.scheduler = Executors.newScheduledThreadPool(1);
    }

    private void logToUI(String message) {
        System.out.println(message);
        if (uiLogger != null) {
            uiLogger.accept(message);
        }
    }

    public void startMonitoring(int intervalSeconds) {
        logToUI("🚀 正在啟動 Playwright 瀏覽器引擎...");

        // ✅ 將 Playwright 初始化放入 scheduler 中執行，確保所有操作在同一個 Thread
        scheduler.execute(() -> {
            try {
                playwright = Playwright.create();
                browser = playwright.chromium().launch(
                        new BrowserType.LaunchOptions().setHeadless(true));

                context = browser.newContext(new Browser.NewContextOptions()
                        .setUserAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 "
                                + "(KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
                        .setLocale("zh-TW"));

                page = context.newPage();

                logToUI("✅ 瀏覽器啟動完成，開始監控網址: " + targetUrl);
                DatabaseManager.saveRecord(targetUrl, keyword, "開始監控(Playwright)");

                page.navigate(targetUrl);

                // ✅ 初始化完成後，排程網頁檢查
                scheduler.schedule(this::checkWebsite, intervalSeconds, TimeUnit.SECONDS);

            } catch (Exception e) {
                logToUI("❌ Playwright 啟動失敗: " + e.getMessage());
            }
        });
    }

    public void stopMonitoring() {
        scheduler.shutdownNow();

        try { if (page != null) page.close(); } catch (Exception ignored) {}
        try { if (context != null) context.close(); } catch (Exception ignored) {}
        try { if (browser != null) browser.close(); } catch (Exception ignored) {}
        try { if (playwright != null) playwright.close(); } catch (Exception ignored) {}

        logToUI("🛑 監控已手動停止，並關閉瀏覽器。");
    }

    // 目標票券區塊的 CSS Selector
    private static final String TICKET_LIST_SELECTOR = ".ticket-list-wrapper.ng-scope.with-seat";

    private void checkWebsite() {
        if (isTicketFound || scheduler.isShutdown()) return;

        try {
            page.reload();
            page.waitForLoadState();

            // 嘗試找到 class="ticket-list-wrapper ng-scope with-seat" 的元素
            ElementHandle ticketListElement = page.querySelector(TICKET_LIST_SELECTOR);

            if (ticketListElement != null) {
                // 找到元素，印出其完整文字內容
                String ticketContent = ticketListElement.innerText();
                logToUI("🎉 找到票券列表區塊！內容如下：");
                logToUI("──────────────────────────────");
                logToUI(ticketContent);
                logToUI("──────────────────────────────");

                // 同時也可用 innerHTML 取得原始 HTML 結構（選用）
                // String ticketHtml = ticketListElement.innerHTML();
                // logToUI("📄 HTML 結構：\n" + ticketHtml);

                isTicketFound = true;
                DatabaseManager.saveRecord(targetUrl, keyword, "搶票成功！");
                triggerSystemNotification("搶票通知", "偵測到目標票券，點擊前往購票！");
                openWebpage(targetUrl);
                stopMonitoring();
                return;
            } else {
                logToUI("⏳ 狀態更新：網頁已重整，未找到票券區塊 [.ticket-list-wrapper.ng-scope.with-seat]");
            }

        } catch (Exception e) {
            logToUI("⚠️ 頁面處理警告: " + e.getMessage());
        }

        int nextDelay = 3 + random.nextInt(5);
        logToUI("等待 " + nextDelay + " 秒後進行下一次刷新...");

        if (!scheduler.isShutdown()) {
            scheduler.schedule(this::checkWebsite, nextDelay, TimeUnit.SECONDS);
        }
    }

    private void triggerSystemNotification(String title, String message) {
        if (SystemTray.isSupported()) {
            try {
                SystemTray tray = SystemTray.getSystemTray();
                Image image;
                
                // ✅ 檢查圖片是否存在，避免 FileNotFound 或 NullPointer 導致異常
                File iconFile = new File("icon.png");
                if (iconFile.exists()) {
                    image = Toolkit.getDefaultToolkit().createImage("icon.png");
                } else {
                    image = new java.awt.image.BufferedImage(16, 16, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                }

                TrayIcon trayIcon = new TrayIcon(image, "Ticket Monitor");
                trayIcon.setImageAutoSize(true);
                tray.add(trayIcon);
                trayIcon.displayMessage(title, message, TrayIcon.MessageType.INFO);
            } catch (AWTException e) {
                System.err.println("系統通知錯誤: " + e.getMessage());
            }
        }
    }

    private void openWebpage(String url) {
        if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
            try {
                Desktop.getDesktop().browse(new URI(url));
            } catch (Exception e) {
                System.err.println("開啟瀏覽器錯誤: " + e.getMessage());
            }
        }
    }
}