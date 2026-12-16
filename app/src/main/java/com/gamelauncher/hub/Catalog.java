package com.gamelauncher.hub;

import android.content.res.AssetManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public final class Catalog {
    private static final Set<String> SMALL_WORDS = new HashSet<>(Arrays.asList("and", "of", "the", "to", "in", "on"));

    private Catalog() {}

    public static List<Game> load(AssetManager am) {
        List<Game> out = new ArrayList<>();
        try (InputStream in = am.open("games.json")) {
            String raw = readStream(in);
            JSONArray arr = new JSONObject(raw).getJSONArray("games");
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                String id = o.getString("id");
                String title = o.optString("title", id);
                String thumb = o.isNull("thumb") ? null : o.optString("thumb", null);
                String ori = o.optString("orientation", "any");
                out.add(new Game(id, title, thumb, ori));
            }
        } catch (Exception e) {
            Log.e("Catalog", "Gagal membaca games.json", e);
        }

        if (out.isEmpty()) {
            out.addAll(scanWwwFallback(am));
        }

        Collections.sort(out, new Comparator<Game>() {
            @Override
            public int compare(Game a, Game b) {
                return a.title.toLowerCase(Locale.ROOT).compareTo(b.title.toLowerCase(Locale.ROOT));
            }
        });
        return out;
    }

    private static List<Game> scanWwwFallback(AssetManager am) {
        List<Game> found = new ArrayList<>();
        try {
            String[] entries = am.list("www");
            if (entries == null) return found;
            for (String id : entries) {
                if ("fonts".equals(id) || id.endsWith(".js")) continue;
                String[] children = am.list("www/" + id);
                if (children == null || children.length == 0) continue;
                boolean hasIndex = false;
                boolean hasManifest = false;
                for (String c : children) {
                    if ("index.html".equals(c)) hasIndex = true;
                    if ("appmanifest.json".equals(c)) hasManifest = true;
                }
                if (!hasIndex) continue;
                String ori = "any";
                if (hasManifest) {
                    try (InputStream mf = am.open("www/" + id + "/appmanifest.json")) {
                        String rawOri = new JSONObject(readStream(mf)).optString("orientation", "").toLowerCase(Locale.ROOT);
                        if (rawOri.startsWith("portrait")) ori = "portrait";
                        else if (rawOri.startsWith("landscape")) ori = "landscape";
                    } catch (Exception ignored) {}
                }
                found.add(new Game(id, prettyTitle(id), null, ori));
            }
        } catch (Exception e) {
            Log.e("Catalog", "Fallback scan www gagal", e);
        }
        return found;
    }

    private static String prettyTitle(String id) {
        String[] parts = id.replaceAll("[_\\-]+", " ").trim().split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.length; i++) {
            String w = parts[i];
            if (w.isEmpty()) continue;
            if (sb.length() > 0) sb.append(' ');
            if (w.matches("\\d+")) {
                sb.append(w);
            } else if (i > 0 && SMALL_WORDS.contains(w.toLowerCase(Locale.ROOT))) {
                sb.append(w.toLowerCase(Locale.ROOT));
            } else {
                sb.append(Character.toUpperCase(w.charAt(0))).append(w.substring(1));
            }
        }
        return sb.length() > 0 ? sb.toString() : id;
    }

    private static String readStream(InputStream in) throws Exception {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        return bos.toString("UTF-8");
    }
}
