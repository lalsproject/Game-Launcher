package com.gamelauncher.hub;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Outline;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.util.LruCache;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.AbsListView;
import android.widget.AdapterView;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Menu utama: grid daftar game + kolom pencarian. */
public class MainActivity extends Activity {
    private static final int BG = 0xFF12141C;

    private final List<Game> all = new ArrayList<>();
    private final List<Game> shown = new ArrayList<>();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService pool = Executors.newFixedThreadPool(2);

    private LruCache<String, Bitmap> cache;
    private GameAdapter adapter;
    private float density;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        density = getResources().getDisplayMetrics().density;
        cache = new LruCache<String, Bitmap>((int) Math.min(Runtime.getRuntime().maxMemory() / 8, 48L * 1024 * 1024)) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value.getByteCount();
            }
        };

        all.addAll(Catalog.load(getAssets()));
        shown.addAll(all);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        // ---- Header: gradient lembut + judul + jumlah game -----------------
        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        GradientDrawable headerBg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xFF1B1F33, BG});
        header.setBackground(headerBg);
        header.setPadding(dp(18), dp(22), dp(18), dp(14));

        TextView title = new TextView(this);
        title.setText("Game Launcher");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 24);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        title.setLetterSpacing(0.01f);
        header.addView(title);

        TextView subtitle = new TextView(this);
        subtitle.setText(all.size() + " game offline \u2022 tanpa internet");
        subtitle.setTextColor(0xFF8A90A6);
        subtitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        subtitle.setPadding(0, dp(2), 0, 0);
        header.addView(subtitle);

        // ---- Kolom pencarian dengan ikon kaca pembesar ----------------------
        LinearLayout searchBar = new LinearLayout(this);
        searchBar.setOrientation(LinearLayout.HORIZONTAL);
        searchBar.setGravity(Gravity.CENTER_VERTICAL);
        GradientDrawable sbg = new GradientDrawable();
        sbg.setColor(0xFF1E2230);
        sbg.setCornerRadius(dp(14));
        sbg.setStroke(Math.max(1, Math.round(density)), 0xFF2E3348);
        searchBar.setBackground(sbg);
        searchBar.setPadding(dp(14), 0, dp(14), 0);

        TextView searchIcon = new TextView(this);
        searchIcon.setText("\uD83D\uDD0D");
        searchIcon.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        searchIcon.setAlpha(0.8f);
        searchBar.addView(searchIcon, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final EditText search = new EditText(this);
        search.setHint("Cari game\u2026");
        search.setHintTextColor(0xFF8A90A6);
        search.setTextColor(Color.WHITE);
        search.setSingleLine(true);
        search.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15);
        search.setPadding(dp(10), dp(12), 0, dp(12));
        search.setBackground(null);
        searchBar.addView(search, new LinearLayout.LayoutParams(
                0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, dp(14), 0, 0);
        header.addView(searchBar, slp);

        root.addView(header);

        GridView grid = new GridView(this);
        grid.setNumColumns(GridView.AUTO_FIT);
        grid.setColumnWidth(dp(104));
        grid.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        grid.setHorizontalSpacing(dp(12));
        grid.setVerticalSpacing(dp(14));
        grid.setPadding(dp(12), dp(4), dp(12), dp(16));
        grid.setClipToPadding(false);
        grid.setSelector(new ColorDrawable(Color.TRANSPARENT));
        grid.setOverScrollMode(View.OVER_SCROLL_NEVER);
        adapter = new GameAdapter();
        grid.setAdapter(adapter);
        root.addView(grid, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        TextView empty = new TextView(this);
        empty.setText("Game tidak ditemukan");
        empty.setTextColor(0xFF8A90A6);
        empty.setGravity(Gravity.CENTER);
        empty.setVisibility(View.GONE);
        root.addView(empty, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        grid.setEmptyView(empty);

        grid.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            @Override
            public void onItemClick(AdapterView<?> parent, View view, int position, long id) {
                startGame(shown.get(position));
            }
        });

        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int a, int b, int c) {}
            @Override public void onTextChanged(CharSequence s, int a, int b, int c) {}
            @Override
            public void afterTextChanged(Editable s) {
                filter(s.toString());
            }
        });

        setContentView(root);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        pool.shutdownNow();
    }

    private void filter(String q) {
        String needle = q.trim().toLowerCase(Locale.ROOT);
        shown.clear();
        for (Game g : all) {
            if (needle.isEmpty() || g.title.toLowerCase(Locale.ROOT).contains(needle)
                    || g.id.toLowerCase(Locale.ROOT).contains(needle)) {
                shown.add(g);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private void startGame(Game g) {
        Intent i = new Intent(this, GameActivity.class);
        i.putExtra(GameActivity.EXTRA_ID, g.id);
        i.putExtra(GameActivity.EXTRA_TITLE, g.title);
        i.putExtra(GameActivity.EXTRA_ORIENTATION, g.orientation);
        startActivity(i);
    }

    private int dp(int v) {
        return Math.round(v * density);
    }

    // ------------------------------------------------------------------ thumbnail

    private static int colorFor(String id) {
        float hue = Math.abs(id.hashCode()) % 360;
        return Color.HSVToColor(new float[]{hue, 0.50f, 0.55f});
    }

    private Bitmap loadThumb(Game g) {
        if (g.thumb != null) {
            try (InputStream in = getAssets().open(g.thumb)) {
                Bitmap b = BitmapFactory.decodeStream(in);
                if (b != null) return b;
            } catch (Exception ignored) {
                // jatuh ke thumbnail huruf
            }
        }
        return letterTile(g);
    }

    private Bitmap letterTile(Game g) {
        int size = 256;
        Bitmap b = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(b);
        c.drawColor(colorFor(g.id));
        String[] words = g.title.trim().split("\\s+");
        String text = words.length > 1
                ? ("" + words[0].charAt(0) + words[1].charAt(0))
                : (g.title.length() > 1 ? g.title.substring(0, 2) : g.title);
        text = text.toUpperCase(Locale.ROOT);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setColor(Color.WHITE);
        p.setTypeface(Typeface.DEFAULT_BOLD);
        p.setTextSize(110);
        p.setTextAlign(Paint.Align.CENTER);
        Rect r = new Rect();
        p.getTextBounds(text, 0, text.length(), r);
        c.drawText(text, size / 2f, size / 2f + r.height() / 2f, p);
        return b;
    }

    private void bindThumb(final ImageView iv, final Game g) {
        iv.setTag(g.id);
        Bitmap cached = cache.get(g.id);
        if (cached != null) {
            iv.setImageBitmap(cached);
            return;
        }
        iv.setImageDrawable(new ColorDrawable(colorFor(g.id)));
        try {
            pool.execute(new Runnable() {
                @Override
                public void run() {
                    final Bitmap b = loadThumb(g);
                    cache.put(g.id, b);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (g.id.equals(iv.getTag())) iv.setImageBitmap(b);
                        }
                    });
                }
            });
        } catch (Exception ignored) {
            // pool sudah ditutup (activity ditutup)
        }
    }

    // ------------------------------------------------------------------ adapter

    private final class GameAdapter extends BaseAdapter {
        @Override public int getCount() { return shown.size(); }
        @Override public Object getItem(int position) { return shown.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            LinearLayout cell;
            ImageView iv;
            TextView tv;
            if (convertView == null) {
                cell = new LinearLayout(MainActivity.this);
                cell.setOrientation(LinearLayout.VERTICAL);
                cell.setGravity(Gravity.CENTER_HORIZONTAL);

                iv = new ImageView(MainActivity.this);
                iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                iv.setClipToOutline(true);
                iv.setOutlineProvider(new ViewOutlineProvider() {
                    @Override
                    public void getOutline(View v, Outline o) {
                        o.setRoundRect(0, 0, v.getWidth(), v.getHeight(), dp(14));
                    }
                });
                // Bayangan tipis supaya kartu terasa "terangkat", bukan datar menempel di latar.
                iv.setElevation(dp(3));
                cell.addView(iv);

                tv = new TextView(MainActivity.this);
                tv.setTextColor(Color.WHITE);
                tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
                tv.setGravity(Gravity.CENTER_HORIZONTAL);
                tv.setMaxLines(2);
                tv.setEllipsize(TextUtils.TruncateAt.END);
                tv.setPadding(0, dp(8), 0, 0);
                cell.addView(tv, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
                cell.setTag(new View[]{iv, tv});
            } else {
                cell = (LinearLayout) convertView;
                View[] parts = (View[]) cell.getTag();
                iv = (ImageView) parts[0];
                tv = (TextView) parts[1];
            }

            int w = ((GridView) parent).getColumnWidth();
            if (w <= 0) w = dp(104);
            iv.setLayoutParams(new LinearLayout.LayoutParams(w, w));
            cell.setLayoutParams(new AbsListView.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

            Game g = shown.get(position);
            tv.setText(g.title);
            bindThumb(iv, g);
            return cell;
        }
    }
}
