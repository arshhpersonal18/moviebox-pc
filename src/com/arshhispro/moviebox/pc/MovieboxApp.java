package com.arshhispro.moviebox.pc;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Graphics2D;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.concurrent.Executors;

public class MovieboxApp {

    private static final Path DATA_DIR = resolveDataDir();
    private static final Path STORE_FILE = DATA_DIR.resolve("store.json");
    private static volatile long lastHeartbeatMs = System.currentTimeMillis();

    public static void main(String[] args) throws Exception {
        Files.createDirectories(DATA_DIR);

        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        int port = server.getAddress().getPort();

        server.createContext("/api/ping", exchange -> {
            lastHeartbeatMs = System.currentTimeMillis();
            send(exchange, 200, "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
        });
        server.createContext("/api/store", MovieboxApp::handleStore);
        server.createContext("/", MovieboxApp::handleStatic);
        server.setExecutor(Executors.newCachedThreadPool());
        server.start();

        String appUrl = "http://127.0.0.1:" + port + "/";
        TrayIcon trayIcon = attachTrayIcon(appUrl, server);
        long launchedAt = System.currentTimeMillis();
        Process browserProc = launchDesktopWindow(appUrl);

        if (browserProc != null) {
            browserProc.waitFor();
            long elapsed = System.currentTimeMillis() - launchedAt;
            if (elapsed > 3000) {
                if (trayIcon != null) SystemTray.getSystemTray().remove(trayIcon);
                server.stop(0);
                return;
            }
        } else if (Desktop.isDesktopSupported()) {
            Desktop.getDesktop().browse(URI.create(appUrl));
        }

        // Edge/Chrome handed off to an existing browser process; keep server alive via heartbeat
        lastHeartbeatMs = System.currentTimeMillis();
        while (System.currentTimeMillis() - lastHeartbeatMs < 15_000) {
            Thread.sleep(2000);
        }
        if (trayIcon != null) SystemTray.getSystemTray().remove(trayIcon);
        server.stop(0);
    }

    private static Path resolveDataDir() {
        String appData = System.getenv("APPDATA");
        if (appData != null && !appData.isBlank()) {
            return Paths.get(appData, "MovieboxJava");
        }
        return Paths.get(System.getProperty("user.home"), ".moviebox-java");
    }

    private static void handleStore(HttpExchange exchange) throws IOException {
        String method = exchange.getRequestMethod();
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");

        if ("GET".equalsIgnoreCase(method)) {
            byte[] data = Files.exists(STORE_FILE)
                ? Files.readAllBytes(STORE_FILE)
                : "{}".getBytes(StandardCharsets.UTF_8);
            send(exchange, 200, data);
            return;
        }

        if ("POST".equalsIgnoreCase(method)) {
            byte[] body = exchange.getRequestBody().readAllBytes();
            Files.write(STORE_FILE, body);
            send(exchange, 200, "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
            return;
        }

        if ("DELETE".equalsIgnoreCase(method)) {
            Files.deleteIfExists(STORE_FILE);
            send(exchange, 200, "{\"ok\":true}".getBytes(StandardCharsets.UTF_8));
            return;
        }

        send(exchange, 405, "{\"error\":\"Method not allowed\"}".getBytes(StandardCharsets.UTF_8));
    }

    private static void handleStatic(HttpExchange exchange) throws IOException {
        lastHeartbeatMs = System.currentTimeMillis();
        String reqPath = exchange.getRequestURI().getPath();
        if (reqPath == null || "/".equals(reqPath)) {
            reqPath = "/index.html";
        }
        if (reqPath.contains("..")) {
            send(exchange, 403, "Forbidden".getBytes(StandardCharsets.UTF_8));
            return;
        }

        String resourcePath = "/ui" + reqPath;
        try (InputStream is = MovieboxApp.class.getResourceAsStream(resourcePath)) {
            if (is == null) {
                send(exchange, 404, "Not Found".getBytes(StandardCharsets.UTF_8));
                return;
            }
            byte[] bytes = is.readAllBytes();
            exchange.getResponseHeaders().set("Content-Type", mimeType(reqPath));
            send(exchange, 200, bytes);
        }
    }

    private static String mimeType(String path) {
        if (path.endsWith(".html")) return "text/html; charset=utf-8";
        if (path.endsWith(".css")) return "text/css; charset=utf-8";
        if (path.endsWith(".js")) return "application/javascript; charset=utf-8";
        if (path.endsWith(".svg")) return "image/svg+xml";
        if (path.endsWith(".json")) return "application/json; charset=utf-8";
        return "application/octet-stream";
    }

    private static void send(HttpExchange exchange, int status, byte[] body) throws IOException {
        exchange.sendResponseHeaders(status, body.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(body);
        }
    }

    private static Process launchDesktopWindow(String url) {
        List<String> candidates = List.of(
            "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
            "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
            "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe"
        );

        String profileDir = DATA_DIR.resolve("BrowserProfile").toAbsolutePath().toString();
        for (String exe : candidates) {
            if (Files.exists(Paths.get(exe))) {
                try {
                    return new ProcessBuilder(
                        exe,
                        "--app=" + url,
                        "--window-size=1420,860",
                        "--user-data-dir=" + profileDir,
                        "--no-first-run",
                        "--no-default-browser-check",
                        "--disable-extensions"
                    ).start();
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }

    private static TrayIcon attachTrayIcon(String appUrl, HttpServer server) {
        if (!SystemTray.isSupported()) return null;
        try {
            BufferedImage img = new BufferedImage(32, 32, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(new Color(7, 8, 10));
            g.fillRoundRect(2, 2, 28, 28, 8, 8);
            g.setColor(new Color(0, 210, 255));
            g.setStroke(new BasicStroke(2.2f));
            g.drawRoundRect(2, 2, 28, 28, 8, 8);
            g.setColor(new Color(232, 233, 237));
            g.drawPolyline(new int[]{9, 9, 16, 23, 23}, new int[]{22, 11, 18, 11, 22}, 5);
            g.dispose();

            PopupMenu menu = new PopupMenu();
            MenuItem openItem = new MenuItem("Open Moviebox");
            openItem.addActionListener(e -> launchDesktopWindow(appUrl));
            MenuItem exitItem = new MenuItem("Exit Moviebox");
            exitItem.addActionListener(e -> {
                server.stop(0);
                System.exit(0);
            });
            menu.add(openItem);
            menu.addSeparator();
            menu.add(exitItem);

            TrayIcon icon = new TrayIcon(img, "Moviebox Desktop", menu);
            icon.setImageAutoSize(true);
            icon.addActionListener(e -> launchDesktopWindow(appUrl));
            SystemTray.getSystemTray().add(icon);
            return icon;
        } catch (Exception ignored) {
            return null;
        }
    }
}
