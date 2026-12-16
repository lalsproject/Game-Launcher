package com.gamelauncher.hub;

import android.content.res.AssetFileDescriptor;
import android.content.res.AssetManager;
import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Menyajikan isi assets/www/ ke WebView lewat https://<game>.appassets.androidplatform.net/...
 * - tiap game mendapat origin sendiri (localStorage/IndexedDB tidak saling bertabrakan)
 * - MIME type benar (termasuk .wasm), dukungan HTTP Range untuk audio/video
 * - menyisipkan bridge.js (objek window.Android) ke setiap halaman HTML
 */
final class AssetServer {
    static final String HOST_SUFFIX = ".appassets.androidplatform.net";

    private static final Charset UTF8 = Charset.forName("UTF-8");
    private static final Map<String, String> MIME = new HashMap<>();
    private static final Pattern HEAD = Pattern.compile("<head(\\s[^>]*)?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern HTML = Pattern.compile("<html(\\s[^>]*)?>", Pattern.CASE_INSENSITIVE);
    private static final Pattern DOCTYPE = Pattern.compile("<!doctype[^>]*>", Pattern.CASE_INSENSITIVE);

    static {
        MIME.put("html", "text/html");
        MIME.put("htm", "text/html");
        MIME.put("js", "text/javascript");
        MIME.put("mjs", "text/javascript");
        MIME.put("css", "text/css");
        MIME.put("json", "application/json");
        MIME.put("webmanifest", "application/manifest+json");
        MIME.put("wasm", "application/wasm");
        MIME.put("txt", "text/plain");
        MIME.put("xml", "text/xml");
        MIME.put("svg", "image/svg+xml");
        MIME.put("png", "image/png");
        MIME.put("jpg", "image/jpeg");
        MIME.put("jpeg", "image/jpeg");
        MIME.put("gif", "image/gif");
        MIME.put("webp", "image/webp");
        MIME.put("ico", "image/x-icon");
        MIME.put("webm", "video/webm");
        MIME.put("mp4", "video/mp4");
        MIME.put("mp3", "audio/mpeg");
        MIME.put("ogg", "audio/ogg");
        MIME.put("m4a", "audio/mp4");
        MIME.put("wav", "audio/wav");
        MIME.put("woff", "font/woff");
        MIME.put("woff2", "font/woff2");
        MIME.put("ttf", "font/ttf");
        MIME.put("otf", "font/otf");
    }

    private final AssetManager am;
    private final String bridgeJs;

    AssetServer(AssetManager am, String bridgeJs) {
        this.am = am;
        this.bridgeJs = bridgeJs;
    }

    /** Host unik per game, mis. "link_2248" -> "g-link-2248.appassets.androidplatform.net". */
    static String hostFor(String gameId) {
        String slug = gameId.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.length() > 50) slug = slug.substring(0, 50);
        return "g-" + slug + HOST_SUFFIX;
    }

    static boolean isOurHost(String host) {
        return host != null && host.endsWith(HOST_SUFFIX);
    }

    /** Mengembalikan null bila request bukan untuk host kita (biarkan WebView menanganinya). */
    WebResourceResponse handle(WebResourceRequest req) {
        Uri uri = req.getUrl();
        if (!isOurHost(uri.getHost())) return null;

        String method = req.getMethod();
        if (method != null && !"GET".equalsIgnoreCase(method) && !"HEAD".equalsIgnoreCase(method)) {
            return empty(405, "Method Not Allowed");
        }

        String path = uri.getPath();
        if (path == null) path = "/";
        if (path.contains("..")) return empty(403, "Forbidden");
        while (path.startsWith("/")) path = path.substring(1);
        if (path.isEmpty() || path.endsWith("/")) path = path + "index.html";

        // Service worker tidak dipakai: semua file sudah lokal di dalam APK.
        if (path.equals("sw.js") || path.endsWith("/sw.js")) return empty(404, "Not Found");

        String assetPath = "www/" + path;
        String mime = mimeFor(path);
        try {
            if ("text/html".equals(mime)) return html(assetPath);
            return file(assetPath, mime, req.getRequestHeaders());
        } catch (FileNotFoundException e) {
            // Banyak game aslinya dibuat/diuji di Windows/mac (case-insensitive); nama file di
            // <script>/<link>/<img> kadang beda huruf besar-kecil dari file aslinya. Aset Android
            // bersifat case-sensitive, jadi coba sekali lagi dengan pencarian tanpa peduli huruf
            // besar-kecil sebelum benar-benar menyerah (404).
            String real = findCaseInsensitive(assetPath);
            if (real != null) {
                try {
                    if ("text/html".equals(mime)) return html(real);
                    return file(real, mime, req.getRequestHeaders());
                } catch (IOException ignored) {
                    // jatuh ke 404 di bawah
                }
            }
            return empty(404, "Not Found");
        } catch (IOException e) {
            return empty(500, "Internal Error");
        }
    }

    // ---------------------------------------------------------------- HTML

    private WebResourceResponse html(String assetPath) throws IOException {
        byte[] raw = readAll(am.open(assetPath));
        String s = new String(raw, UTF8);
        String tag = "<script>" + bridgeJs + "</script>";
        Matcher m;
        if ((m = HEAD.matcher(s)).find() || (m = HTML.matcher(s)).find() || (m = DOCTYPE.matcher(s)).find()) {
            s = s.substring(0, m.end()) + tag + s.substring(m.end());
        } else {
            s = tag + s;
        }
        return new WebResourceResponse("text/html", "utf-8", 200, "OK", baseHeaders(),
                new ByteArrayInputStream(s.getBytes(UTF8)));
    }

    // ---------------------------------------------------------------- File biasa + Range

    private WebResourceResponse file(String assetPath, String mime, Map<String, String> reqHeaders)
            throws IOException {
        String enc = isText(mime) ? "utf-8" : null;
        Map<String, String> h = baseHeaders();
        h.put("Accept-Ranges", "bytes");

        String range = headerIgnoreCase(reqHeaders, "Range");
        if (range != null && range.startsWith("bytes=")) {
            AssetFileDescriptor fd = null;
            try {
                fd = am.openFd(assetPath); // hanya berhasil untuk file yang tidak dikompres
            } catch (FileNotFoundException ignored) {
                // terkompres atau tidak ada -> jatuh ke jalur 200 di bawah
            }
            if (fd != null) {
                long total = fd.getLength();
                long[] r = parseRange(range.substring(6), total);
                if (r == null) {
                    fd.close();
                    h.put("Content-Range", "bytes */" + total);
                    return new WebResourceResponse(mime, enc, 416, "Range Not Satisfiable", h,
                            new ByteArrayInputStream(new byte[0]));
                }
                long start = r[0], end = r[1], len = end - start + 1;
                FileInputStream in = fd.createInputStream();
                skipFully(in, start);
                h.put("Content-Range", "bytes " + start + "-" + end + "/" + total);
                h.put("Content-Length", String.valueOf(len));
                return new WebResourceResponse(mime, enc, 206, "Partial Content", h, new Limited(in, len));
            }
        }
        InputStream in = am.open(assetPath, AssetManager.ACCESS_STREAMING);
        return new WebResourceResponse(mime, enc, 200, "OK", h, in);
    }

    /** "0-99", "100-", "-500" -> {start, end} atau null bila tidak valid. */
    private static long[] parseRange(String spec, long total) {
        try {
            int comma = spec.indexOf(',');
            if (comma >= 0) spec = spec.substring(0, comma); // hanya range pertama
            int dash = spec.indexOf('-');
            if (dash < 0 || total <= 0) return null;
            String a = spec.substring(0, dash).trim();
            String b = spec.substring(dash + 1).trim();
            long start, end;
            if (a.isEmpty()) {                       // suffix: 500 byte terakhir
                long suffix = Long.parseLong(b);
                if (suffix <= 0) return null;
                start = Math.max(0, total - suffix);
                end = total - 1;
            } else {
                start = Long.parseLong(a);
                end = b.isEmpty() ? total - 1 : Math.min(Long.parseLong(b), total - 1);
            }
            if (start < 0 || start >= total || end < start) return null;
            return new long[]{start, end};
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ---------------------------------------------------------------- Pencarian tanpa peduli huruf besar/kecil

    private final Map<String, String[]> dirListCache = new HashMap<>();

    /** Mencari assetPath (mis. "www/chess/TouchSheet.css") dengan nama folder/berkas yang mungkin
     *  beda huruf besar-kecil, segmen demi segmen. Mengembalikan path asli yang benar-benar ada di
     *  APK, atau null bila tetap tidak ditemukan. */
    private synchronized String findCaseInsensitive(String assetPath) {
        String[] parts = assetPath.split("/");
        StringBuilder real = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String want = parts[i];
            String dir = real.toString();
            String[] names = listCached(dir);
            String match = null;
            for (String n : names) {
                if (n.equalsIgnoreCase(want)) {
                    match = n;
                    if (n.equals(want)) break; // exact case match diprioritaskan
                }
            }
            if (match == null) return null;
            if (real.length() > 0) real.append('/');
            real.append(match);
        }
        String result = real.toString();
        return result.equals(assetPath) ? null : result; // tidak ada gunanya mengulang path yang sama
    }

    private String[] listCached(String dir) {
        String[] cached = dirListCache.get(dir);
        if (cached != null) return cached;
        String[] names;
        try {
            names = am.list(dir);
            if (names == null) names = new String[0];
        } catch (IOException e) {
            names = new String[0];
        }
        dirListCache.put(dir, names);
        return names;
    }

    // ---------------------------------------------------------------- Util

    private static Map<String, String> baseHeaders() {
        Map<String, String> h = new HashMap<>();
        h.put("Access-Control-Allow-Origin", "*");
        h.put("Cache-Control", "no-cache");
        return h;
    }

    private static WebResourceResponse empty(int code, String reason) {
        return new WebResourceResponse("text/plain", "utf-8", code, reason, baseHeaders(),
                new ByteArrayInputStream(new byte[0]));
    }

    private static String mimeFor(String path) {
        int dot = path.lastIndexOf('.');
        if (dot < 0 || dot == path.length() - 1) return "application/octet-stream";
        String m = MIME.get(path.substring(dot + 1).toLowerCase(Locale.ROOT));
        return m != null ? m : "application/octet-stream";
    }

    private static boolean isText(String mime) {
        return mime.startsWith("text/") || mime.equals("application/json")
                || mime.equals("application/manifest+json") || mime.equals("image/svg+xml");
    }

    private static String headerIgnoreCase(Map<String, String> headers, String name) {
        if (headers == null) return null;
        for (Map.Entry<String, String> e : headers.entrySet()) {
            if (e.getKey().equalsIgnoreCase(name)) return e.getValue();
        }
        return null;
    }

    private static byte[] readAll(InputStream in) throws IOException {
        try {
            ByteArrayOutputStream bos = new ByteArrayOutputStream(32 * 1024);
            byte[] buf = new byte[16 * 1024];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            return bos.toByteArray();
        } finally {
            in.close();
        }
    }

    private static void skipFully(InputStream in, long n) throws IOException {
        while (n > 0) {
            long s = in.skip(n);
            if (s <= 0) {
                if (in.read() < 0) break;
                s = 1;
            }
            n -= s;
        }
    }

    /** Membatasi jumlah byte yang dibaca dari stream. */
    private static final class Limited extends FilterInputStream {
        private long left;

        Limited(InputStream in, long limit) {
            super(in);
            this.left = limit;
        }

        @Override
        public int read() throws IOException {
            if (left <= 0) return -1;
            int b = super.read();
            if (b >= 0) left--;
            return b;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            if (left <= 0) return -1;
            int n = super.read(b, off, (int) Math.min(len, left));
            if (n > 0) left -= n;
            return n;
        }
    }
}
