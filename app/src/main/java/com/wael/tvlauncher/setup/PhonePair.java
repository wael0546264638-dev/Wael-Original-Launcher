package com.wael.tvlauncher.setup;

import android.net.Uri;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Lightweight local LAN HTTP server letting a user's phone browser submit the TV's
 * 6-digit Wireless Debugging pairing code (plus optional IP/port) during SetupActivity.
 */
public final class PhonePair {

    public interface Callback {
        void onPairingCodeReceived(String code, int pairPort, String host);
    }

    private final int port;
    private final Callback callback;
    private ServerSocket serverSocket;
    private ExecutorService executor;
    private volatile boolean running;

    public PhonePair(int preferredPort, Callback callback) throws IOException {
        this.callback = callback;
        this.serverSocket = new ServerSocket(preferredPort);
        this.port = this.serverSocket.getLocalPort();
    }

    public int getPort() {
        return port;
    }

    public void start() {
        if (running) return;
        running = true;
        executor = Executors.newCachedThreadPool();
        executor.execute(() -> {
            while (running && serverSocket != null && !serverSocket.isClosed()) {
                try {
                    Socket s = serverSocket.accept();
                    executor.execute(() -> handle(s));
                } catch (IOException e) {
                    if (running) break;
                }
            }
        });
    }

    private void handle(Socket s) {
        try (Socket sock = s;
             BufferedReader br = new BufferedReader(new InputStreamReader(sock.getInputStream(), StandardCharsets.UTF_8));
             OutputStream out = sock.getOutputStream()) {
            sock.setSoTimeout(5000);
            String reqLine = br.readLine();
            if (reqLine == null) return;
            int contentLen = 0;
            String line;
            while ((line = br.readLine()) != null && !line.isEmpty()) {
                String lower = line.toLowerCase();
                if (lower.startsWith("content-length:")) {
                    try {
                        contentLen = Integer.parseInt(line.substring(15).trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
            }

            if (reqLine.startsWith("POST ") && contentLen > 0 && contentLen < 4096) {
                char[] buf = new char[contentLen];
                int read = 0;
                while (read < contentLen) {
                    int n = br.read(buf, read, contentLen - read);
                    if (n < 0) break;
                    read += n;
                }
                String body = new String(buf, 0, read);
                Uri parsed = Uri.parse("http://local/?" + body);
                String code = safeDecode(parsed.getQueryParameter("code"));
                String portStr = safeDecode(parsed.getQueryParameter("port"));
                String hostStr = safeDecode(parsed.getQueryParameter("host"));
                int pairPort = 0;
                if (portStr != null && !portStr.trim().isEmpty()) {
                    try {
                        pairPort = Integer.parseInt(portStr.trim());
                    } catch (NumberFormatException ignored) {
                    }
                }
                if (code != null && !code.trim().isEmpty() && callback != null) {
                    callback.onPairingCodeReceived(code.trim(), pairPort, hostStr != null ? hostStr.trim() : "");
                }
                respondHtml(out, "<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'><meta name='viewport' content='width=device-width,initial-scale=1'></head><body style='font-family:sans-serif;background:#0B0E14;color:#E6ECF7;padding:32px;text-align:center'><h2>تم إرسال رمز الإقران للتلفاز ✓</h2><p>يمكنك متابعة التثبيت على شاشة التلفاز الآن.</p></body></html>");
            } else {
                respondHtml(out, buildFormHtml());
            }
        } catch (IOException ignored) {
        }
    }

    private String safeDecode(String raw) {
        if (raw == null) return null;
        try {
            return URLDecoder.decode(raw, "UTF-8");
        } catch (Exception e) {
            return raw;
        }
    }

    private void respondHtml(OutputStream out, String html) throws IOException {
        byte[] body = html.getBytes(StandardCharsets.UTF_8);
        String hdr = "HTTP/1.1 200 OK\r\nContent-Type: text/html; charset=utf-8\r\nContent-Length: "
                + body.length + "\r\nConnection: close\r\n\r\n";
        out.write(hdr.getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private String buildFormHtml() {
        return "<!DOCTYPE html><html lang='ar' dir='rtl'><head><meta charset='utf-8'>"
                + "<meta name='viewport' content='width=device-width,initial-scale=1'>"
                + "<title>مِحور TV — الربط اللاسلكي</title>"
                + "<style>body{font-family:sans-serif;background:#0B0E14;color:#E6ECF7;margin:0;padding:24px}"
                + ".card{max-width:420px;margin:20px auto;background:#161C2A;border:1px solid #2E374A;border-radius:16px;padding:24px}"
                + "h2{margin:0 0 10px;color:#38bdf8}p{color:#9aa6b2;font-size:14px;line-height:1.5}"
                + "label{display:block;font-size:13px;color:#c7d2dc;margin-top:10px}"
                + "input{width:100%;box-sizing:border-box;padding:12px;margin:6px 0 10px;border-radius:10px;border:1px solid #2E374A;background:#0B0E14;color:#E6ECF7;font-size:18px;text-align:center}"
                + "button{width:100%;margin-top:12px;padding:14px;border:0;border-radius:12px;background:#38bdf8;color:#0b1220;font-weight:bold;font-size:16px}</style>"
                + "</head><body><div class='card'><h2>ربط تلفاز مِحور TV</h2>"
                + "<p>أدخل رمز الإقران الظاهر في إعدادات التلفاز (خيارات المطور ← تصحيح الأخطاء اللاسلكي ← إقران جهاز بالرمز):</p>"
                + "<form method='POST'>"
                + "<label>رمز الإقران (6 أرقام)</label><input name='code' inputmode='numeric' maxlength='6' pattern='[0-9]{6}' required placeholder='123456'>"
                + "<label>منفذ الإقران (اختياري — يُكتشف تلقائياً عبر mDNS)</label><input name='port' inputmode='numeric' placeholder='تلقائي'>"
                + "<label>عنوان IP للتلفاز (اختياري)</label><input name='host' placeholder='127.0.0.1'>"
                + "<button type='submit'>إقران وتثبيت الشاشة الرئيسية</button></form></div></body></html>";
    }

    public void stop() {
        running = false;
        if (serverSocket != null) {
            try {
                serverSocket.close();
            } catch (IOException ignored) {
            }
        }
        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
