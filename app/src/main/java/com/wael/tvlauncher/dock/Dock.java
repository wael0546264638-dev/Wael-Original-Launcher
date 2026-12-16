package com.wael.tvlauncher.dock;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * SaudiTV-style Dock: SharedPreferences csv of package names + default list.
 */
public class Dock {
    public static final String PREFS = "dock";
    public static final String KEY = "dock_apps";
    public static final int MAX_TILES = 10;
    public static final String KEY_MAX = "dock_max_tiles";

    // Curated default dock (SaudiTV-style): common TV apps.
    private static final String DEFAULT_CSV =
            "com.google.android.youtube.tv,com.netflix.ninja,com.amazon.avod.thirdpartyclient,com.disney.disneyplus";

    public static int maxTiles(Context ctx) {
        try {
            android.content.SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            int v = sp.getInt(KEY_MAX, MAX_TILES);
            if (v < 1) v = 1;
            if (v > 30) v = 30;
            return v;
        } catch (Throwable t) { return MAX_TILES; }
    }

    public static List<String> load(Context ctx) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        String csv = sp.getString(KEY, DEFAULT_CSV);
        List<String> out = new ArrayList<>();
        if (csv != null && !csv.trim().isEmpty()) {
            for (String p : csv.split(",")) {
                String t = p.trim();
                if (!t.isEmpty() && !out.contains(t)) out.add(t);
            }
        }
        int max = maxTiles(ctx);
        if (out.size() > max) out = out.subList(0, max);
        return out;
    }

    public static void save(Context ctx, List<String> pkgs) {
        SharedPreferences sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        StringBuilder sb = new StringBuilder();
        int n = 0;
        for (String p : pkgs) {
            if (n > 0) sb.append(",");
            sb.append(p);
            n++;
            if (n >= maxTiles(ctx)) break;
        }
        sp.edit().putString(KEY, sb.toString()).commit();
        try { com.wael.tvlauncher.shared.SettingsStore.INSTANCE.savePersistentState(ctx); } catch (Throwable ignored) { }
        ctx.sendBroadcast(new android.content.Intent("com.wael.tvlauncher.DOCK_CHANGED").setPackage(ctx.getPackageName()));
    }

    public static void add(Context ctx, String pkg) {
        List<String> cur = load(ctx);
        if (!cur.contains(pkg) && cur.size() < maxTiles(ctx)) {
            cur.add(pkg);
            save(ctx, cur);
        }
    }

    public static void remove(Context ctx, String pkg) {
        List<String> cur = load(ctx);
        cur.remove(pkg);
        save(ctx, cur);
    }
}
