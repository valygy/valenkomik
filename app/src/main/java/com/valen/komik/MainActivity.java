package com.valen.komik;
import android.app.Activity;
import android.os.Bundle;
import android.webkit.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.*;
public class MainActivity extends Activity {
    private WebView web;
    private final ExecutorService pool = Executors.newCachedThreadPool();
    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        web = new WebView(this);
        getWindow().setStatusBarColor(0xFF0057FF);
        getWindow().setNavigationBarColor(0xFFFFFFFF);
        web.setBackgroundColor(0xFFF4F6FB);
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        web.addJavascriptInterface(new Bridge(), "Android");
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        pool.execute(() -> {
            String html = null;
            try {
                HttpURLConnection c = (HttpURLConnection) new URL("https://raw.githubusercontent.com/valygy/valenkomik/main/app/src/main/assets/index.html").openConnection();
                c.setConnectTimeout(8000); c.setReadTimeout(8000);
                if (c.getResponseCode() == 200) {
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    InputStream in = c.getInputStream(); byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
                    html = bos.toString(StandardCharsets.UTF_8.name());
                }
            } catch (Exception ignored) {}
            final String remote = html;
            runOnUiThread(() -> {
                if (remote != null && remote.contains("ValenKomik")) web.loadDataWithBaseURL("https://valenkomik.local/", remote, "text/html", "UTF-8", null);
                else web.loadUrl("file:///android_asset/index.html");
            });
        });
    }
    public class Bridge {
        @JavascriptInterface public void fetch(final String id, final String url) {
            pool.execute(() -> {
                String out;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                    c.setConnectTimeout(20000); c.setReadTimeout(30000);
                    InputStream in = c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream();
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192]; int n;
                    while ((n = in.read(buf)) != -1) bos.write(buf, 0, n);
                    out = bos.toString(StandardCharsets.UTF_8.name());
                } catch (Exception e) { out = "{\"error\":\"" + e.getMessage() + "\"}"; }
                final String js = "window.__cb(" + JSONObject.quote(id) + "," + JSONObject.quote(out) + ")";
                runOnUiThread(() -> web.evaluateJavascript(js, null));
            });
        }
        @JavascriptInterface public void fetchH(final String id, final String url, final String headersJson) {
            pool.execute(() -> {
                String out;
                try {
                    HttpURLConnection c = (HttpURLConnection) new URL(url).openConnection();
                    c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10) AppleWebKit/537.36 Chrome/120 Mobile Safari/537.36");
                    org.json.JSONObject h = new org.json.JSONObject(headersJson);
                    java.util.Iterator<String> it = h.keys();
                    while (it.hasNext()) { String k = it.next(); c.setRequestProperty(k, h.getString(k)); }
                    c.setConnectTimeout(20000); c.setReadTimeout(60000);
                    InputStream in = c.getResponseCode() >= 400 ? c.getErrorStream() : c.getInputStream();
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    byte[] buf = new byte[8192]; int n;
                    while (in != null && (n = in.read(buf)) != -1) bos.write(buf, 0, n);
                    out = bos.toString(StandardCharsets.UTF_8.name());
                } catch (Exception e) { out = "{\"error\":\"" + e.getMessage() + "\"}"; }
                final String js = "window.__cb(" + JSONObject.quote(id) + "," + JSONObject.quote(out) + ")";
                runOnUiThread(() -> web.evaluateJavascript(js, null));
            });
        }
    }
    static class JSONObject { static String quote(String s){ return org.json.JSONObject.quote(s); } }
    @Override public void onBackPressed() { if (web.canGoBack()) web.goBack(); else super.onBackPressed(); }
}
