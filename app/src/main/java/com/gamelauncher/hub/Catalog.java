package com.gamelauncher.hub;

import android.content.res.AssetManager;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

final class Catalog {
    private Catalog() {}

    static List<Game> load(AssetManager am) {
        List<Game> out = new ArrayList<>();
        try (InputStream in = am.open("games.json")) {
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            JSONArray arr = new JSONObject(bos.toString("UTF-8")).getJSONArray("games");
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
        Collections.sort(out, new Comparator<Game>() {
            @Override
            public int compare(Game a, Game b) {
                return a.title.toLowerCase(Locale.ROOT).compareTo(b.title.toLowerCase(Locale.ROOT));
            }
        });
        return out;
    }
}
