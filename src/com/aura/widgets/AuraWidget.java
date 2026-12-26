package com.aura.widgets;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Bundle;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

public class AuraWidget extends AppWidgetProvider {
    static final String[] TYPES = {"Clock", "Date", "Countdown", "Battery", "Note or quote", "Daily counter"};
    static final String[] THEMES = {"Obsidian", "Deep teal", "Jade", "Champagne", "Porcelain", "Slate"};
    private static final int[][] COLORS = { // top, bottom, text
            {0xFF101419, 0xFF222B34, 0xFFF4F5F2}, {0xFF123C40, 0xFF0C2528, 0xFF9FE8D3},
            {0xFF39C6A3, 0xFF1F8F76, 0xFF06201A}, {0xFFDCC6A0, 0xFFC3A87A, 0xFF2A2012},
            {0xFFF4F5F2, 0xFFE1E4DF, 0xFF101419}, {0xFF687683, 0xFF48535E, 0xFFFFFFFF}};
    static final String[] FONTS = {"Sans", "Serif", "Mono"};
    private static final int[] LAYOUTS = {R.layout.widget_sans, R.layout.widget_serif, R.layout.widget_mono};

    /** Everything a user can customise for one widget. */
    static final class Design {
        int type, theme, font, size = 40, opacity = 100, corner = 20, goal = 8;
        String text = "";
        long target = Days.today() + 30;

        static Design load(Context c, int id) {
            SharedPreferences p = prefs(c);
            Design d = new Design();
            d.type = p.getInt(id + ".type", d.type);
            d.theme = p.getInt(id + ".theme", d.theme);
            d.font = p.getInt(id + ".font", d.font);
            d.size = p.getInt(id + ".size", d.size);
            d.opacity = p.getInt(id + ".opacity", d.opacity);
            d.corner = p.getInt(id + ".corner", d.corner);
            d.goal = p.getInt(id + ".goal", d.goal);
            d.text = p.getString(id + ".text", d.text);
            d.target = p.getLong(id + ".target", d.target);
            return d;
        }

        void save(Context c, int id) {
            prefs(c).edit().putInt(id + ".type", type).putInt(id + ".theme", theme).putInt(id + ".font", font)
                    .putInt(id + ".size", size).putInt(id + ".opacity", opacity).putInt(id + ".corner", corner)
                    .putInt(id + ".goal", goal).putString(id + ".text", text).putLong(id + ".target", target).apply();
        }
    }

    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("widgets", 0); }

    static int[] ids(Context c) {
        return AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c, AuraWidget.class));
    }

    /** Builds the widget; the editor uses the same method for its preview. */
    static RemoteViews views(Context c, int id, Design d, int widthDp, int heightDp) {
        RemoteViews v = new RemoteViews(c.getPackageName(), LAYOUTS[d.font]);
        int[] colors = COLORS[d.theme];
        v.setImageViewBitmap(R.id.bg, background(c, d, widthDp, heightDp));
        for (int view : new int[]{R.id.clock, R.id.main, R.id.subclock, R.id.sub}) {
            v.setViewVisibility(view, View.GONE);
            v.setTextColor(view, colors[2]);
            v.setTextViewTextSize(view, TypedValue.COMPLEX_UNIT_SP,
                    view == R.id.clock || view == R.id.main ? d.size : 14);
        }
        if (d.type == 0) {
            clock(v, R.id.clock, "h:mm", "HH:mm");
            clock(v, R.id.subclock, "EEE, d MMM", "EEE, d MMM");
        } else if (d.type == 1) {
            clock(v, R.id.clock, "d", "d");
            clock(v, R.id.subclock, "EEEE, MMMM", "EEEE, MMMM");
        } else if (d.type == 2) {
            long left = d.target - Days.today();
            line(v, R.id.main, left == 0 ? "Today" : String.valueOf(Math.abs(left)));
            String name = d.text.length() == 0 ? "the big day" : d.text;
            line(v, R.id.sub, left == 0 ? name : (Math.abs(left) == 1 ? "day " : "days ") + (left > 0 ? "until " : "since ") + name);
        } else if (d.type == 3) {
            Intent b = c.getApplicationContext().registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            int pct = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0) * 100
                    / Math.max(1, b.getIntExtra(BatteryManager.EXTRA_SCALE, 100));
            line(v, R.id.main, pct + "%");
            line(v, R.id.sub, b != null && b.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0 ? "Charging" : "Battery");
        } else if (d.type == 4) {
            line(v, R.id.main, d.text.length() == 0 ? "Make today count." : d.text);
        } else {
            SharedPreferences p = prefs(c);
            int n = Days.countFor(p.getInt(id + ".count", 0), p.getLong(id + ".day", 0), Days.today());
            line(v, R.id.main, n + " / " + d.goal);
            line(v, R.id.sub, (d.text.length() == 0 ? "Glasses of water" : d.text) + (n >= d.goal ? " ✓" : " · tap to add"));
        }
        return v;
    }

    private static void clock(RemoteViews v, int view, String h12, String h24) {
        v.setViewVisibility(view, View.VISIBLE);
        v.setCharSequence(view, "setFormat12Hour", h12);
        v.setCharSequence(view, "setFormat24Hour", h24);
    }

    private static void line(RemoteViews v, int view, String text) {
        v.setViewVisibility(view, View.VISIBLE);
        v.setTextViewText(view, text);
    }

    private static Bitmap background(Context c, Design d, int widthDp, int heightDp) {
        float density = c.getResources().getDisplayMetrics().density;
        // capped: a RemoteViews bitmap that is too large makes the system reject the update
        float scale = Math.min(density, 600f / Math.max(widthDp, heightDp));
        int w = Math.max(1, Math.round(widthDp * scale)), h = Math.max(1, Math.round(heightDp * scale));
        Bitmap bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, w, h, COLORS[d.theme][0], COLORS[d.theme][1], Shader.TileMode.CLAMP));
        p.setAlpha(d.opacity * 255 / 100);
        float r = d.corner * scale;
        new Canvas(bitmap).drawRoundRect(new RectF(0, 0, w, h), r, r, p);
        return bitmap;
    }

    static void update(Context c, int id) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        Bundle o = m.getAppWidgetOptions(id);
        Design d = Design.load(c, id);
        RemoteViews v = views(c, id, d, o.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 180),
                o.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 70));
        Uri key = Uri.parse("aura://widget/" + id); // keeps each widget's PendingIntent distinct
        PendingIntent tap = d.type == 5
                ? PendingIntent.getBroadcast(c, 0, new Intent(c, TapReceiver.class).setData(key), 0x04000000)
                : PendingIntent.getActivity(c, 0, new Intent(c, EditorActivity.class).setData(key)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id), 0x04000000 /* FLAG_IMMUTABLE */);
        v.setOnClickPendingIntent(R.id.root, tap);
        m.updateAppWidget(id, v);
    }

    @Override public void onUpdate(Context c, AppWidgetManager m, int[] ids) {
        for (int id : ids) update(c, id);
    }

    @Override public void onAppWidgetOptionsChanged(Context c, AppWidgetManager m, int id, Bundle o) { update(c, id); }

    @Override public void onDeleted(Context c, int[] ids) {
        SharedPreferences.Editor e = prefs(c).edit();
        for (String key : prefs(c).getAll().keySet())
            for (int id : ids) if (key.startsWith(id + ".")) e.remove(key);
        e.apply();
    }
}
