package com.liquidglass.launcher;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.HashSet;
import java.util.Set;

/**
 * Persistent preferences for Liquid Glass Launcher.
 */
public class Prefs {
    private static final String NAME = "liquid_glass_prefs";

    private static final String K_THEME = "icon_theme";
    private static final String K_CLOCK_STYLE = "clock_style";
    private static final String K_CLOCK_24H = "clock_24h";
    private static final String K_CLOCK_DROPS = "clock_drops";
    private static final String K_CLOCK_BLUR = "clock_blur";
    private static final String K_CLOCK_OPACITY = "clock_opacity";
    private static final String K_CLOCK_SCALE = "clock_scale";
    private static final String K_CLOCK_Y = "clock_y_dp";
    private static final String K_WALLPAPER_ID = "wallpaper_id";
    private static final String K_DEPTH_MODE = "depth_mode";
    private static final String K_DEPTH_STRENGTH = "depth_strength";
    private static final String K_SLIDE_ANIM = "slide_anim";
    private static final String K_COLS = "grid_cols";
    private static final String K_ROWS = "grid_rows";
    private static final String K_ICON_SIZE = "icon_size_dp";
    private static final String K_ICON_ALPHA = "icon_glass_alpha";
    private static final String K_SHOW_LABELS = "show_labels";
    private static final String K_SHOW_DOCK = "show_dock";
    private static final String K_DROPS_ON_ICONS = "icon_drops";
    private static final String K_RAM_MODE = "ram_mode";
    private static final String K_STRIP_BG = "strip_icon_bg";
    private static final String K_HIDDEN = "hidden_apps";
    private static final String K_DOCK_PKGS = "dock_apps";
    private static final String K_FIRST_RUN = "first_run_done";
    private static final String K_VERSION = "config_version";

    public static final int DEPTH_OFF = 0;
    public static final int DEPTH_3D = 1;
    public static final int DEPTH_4D = 2;
    public static final int DEPTH_5D = 3;

    public static final int SLIDE_GLASS = 0;
    public static final int SLIDE_CUBE_3D = 1;
    public static final int SLIDE_DEPTH_ZOOM = 2;
    public static final int SLIDE_STACK = 3;
    public static final int SLIDE_TILT = 4;
    public static final int SLIDE_FLAT = 5;

    public static final int CLOCK_WATERDROP = 0;
    public static final int CLOCK_FROST_PILL = 1;
    public static final int CLOCK_MINIMAL = 2;
    public static final int CLOCK_CHROME_3D = 3;
    public static final int CLOCK_HIDDEN = 4;

    private final SharedPreferences sp;

    public Prefs(Context ctx) {
        this.sp = ctx.getApplicationContext().getSharedPreferences(NAME, Context.MODE_PRIVATE);
    }

    private void bump() {
        sp.edit().putInt(K_VERSION, sp.getInt(K_VERSION, 0) + 1).apply();
    }

    public int getThemeId() { return sp.getInt(K_THEME, IconTheme.ID_LIQUID_WATERDROP); }
    public void setThemeId(int v) { sp.edit().putInt(K_THEME, v).apply(); bump(); }

    public int getClockStyle() { return sp.getInt(K_CLOCK_STYLE, CLOCK_WATERDROP); }
    public void setClockStyle(int v) { sp.edit().putInt(K_CLOCK_STYLE, v).apply(); }

    public boolean isClock24h() { return sp.getBoolean(K_CLOCK_24H, false); }
    public void setClock24h(boolean v) { sp.edit().putBoolean(K_CLOCK_24H, v).apply(); }

    public boolean isClockDrops() { return sp.getBoolean(K_CLOCK_DROPS, true); }
    public void setClockDrops(boolean v) { sp.edit().putBoolean(K_CLOCK_DROPS, v).apply(); }

    public int getClockBlur() { return sp.getInt(K_CLOCK_BLUR, 16); } // 0..25
    public void setClockBlur(int v) { sp.edit().putInt(K_CLOCK_BLUR, Math.max(0, Math.min(25, v))).apply(); }

    public int getClockOpacity() { return sp.getInt(K_CLOCK_OPACITY, 86); } // 25..100
    public void setClockOpacity(int v) { sp.edit().putInt(K_CLOCK_OPACITY, Math.max(25, Math.min(100, v))).apply(); }

    public int getClockScale() { return sp.getInt(K_CLOCK_SCALE, 100); } // 70..135
    public void setClockScale(int v) { sp.edit().putInt(K_CLOCK_SCALE, Math.max(70, Math.min(135, v))).apply(); }

    public int getClockYOffsetDp() { return sp.getInt(K_CLOCK_Y, 0); } // -20..100
    public void setClockYOffsetDp(int v) { sp.edit().putInt(K_CLOCK_Y, Math.max(-20, Math.min(100, v))).apply(); }

    /**
     * Built-ins: "sakura", "emerald", "sapphire", "aurora", "obsidian", "system", "custom"
     */
    public String getWallpaperId() { return sp.getString(K_WALLPAPER_ID, "sakura"); }
    public void setWallpaperId(String id) { sp.edit().putString(K_WALLPAPER_ID, id).apply(); }

    public int getDepthMode() { return sp.getInt(K_DEPTH_MODE, DEPTH_4D); }
    public void setDepthMode(int v) { sp.edit().putInt(K_DEPTH_MODE, v).apply(); }

    public int getDepthStrength() { return sp.getInt(K_DEPTH_STRENGTH, 72); } // 15..100
    public void setDepthStrength(int v) { sp.edit().putInt(K_DEPTH_STRENGTH, Math.max(15, Math.min(100, v))).apply(); }

    public int getSlideAnim() { return sp.getInt(K_SLIDE_ANIM, SLIDE_GLASS); }
    public void setSlideAnim(int v) { sp.edit().putInt(K_SLIDE_ANIM, v).apply(); }

    public int getGridCols() { return sp.getInt(K_COLS, 4); }
    public void setGridCols(int v) { sp.edit().putInt(K_COLS, Math.max(3, Math.min(5, v))).apply(); }

    public int getGridRows() { return sp.getInt(K_ROWS, 5); }
    public void setGridRows(int v) { sp.edit().putInt(K_ROWS, Math.max(3, Math.min(6, v))).apply(); }

    public int getIconSizeDp() { return sp.getInt(K_ICON_SIZE, 56); }
    public void setIconSizeDp(int v) { sp.edit().putInt(K_ICON_SIZE, Math.max(42, Math.min(72, v))).apply(); }

    public int getIconGlassAlpha() { return sp.getInt(K_ICON_ALPHA, 82); } // 35..100
    public void setIconGlassAlpha(int v) { sp.edit().putInt(K_ICON_ALPHA, Math.max(35, Math.min(100, v))).apply(); }

    public boolean isShowLabels() { return sp.getBoolean(K_SHOW_LABELS, true); }
    public void setShowLabels(boolean v) { sp.edit().putBoolean(K_SHOW_LABELS, v).apply(); }

    public boolean isShowDock() { return sp.getBoolean(K_SHOW_DOCK, true); }
    public void setShowDock(boolean v) { sp.edit().putBoolean(K_SHOW_DOCK, v).apply(); }

    public boolean isIconDrops() { return sp.getBoolean(K_DROPS_ON_ICONS, true); }
    public void setIconDrops(boolean v) { sp.edit().putBoolean(K_DROPS_ON_ICONS, v).apply(); }

    public boolean isStripIconBg() { return sp.getBoolean(K_STRIP_BG, true); }
    public void setStripIconBg(boolean v) { sp.edit().putBoolean(K_STRIP_BG, v).apply(); }

    public int getRamMode() { return sp.getInt(K_RAM_MODE, RamOptimizer.MODE_AUTO); }
    public void setRamMode(int v) { sp.edit().putInt(K_RAM_MODE, v).apply(); }

    public boolean isFirstRunDone() { return sp.getBoolean(K_FIRST_RUN, false); }
    public void setFirstRunDone(boolean v) { sp.edit().putBoolean(K_FIRST_RUN, v).apply(); }

    public Set<String> getHiddenApps() {
        return new HashSet<>(sp.getStringSet(K_HIDDEN, new HashSet<String>()));
    }

    public void toggleHiddenApp(String componentKey) {
        Set<String> s = getHiddenApps();
        if (s.contains(componentKey)) s.remove(componentKey);
        else s.add(componentKey);
        sp.edit().putStringSet(K_HIDDEN, s).apply();
    }

    public String getDockAppsCsv() { return sp.getString(K_DOCK_PKGS, ""); }
    public void setDockAppsCsv(String csv) { sp.edit().putString(K_DOCK_PKGS, csv).apply(); }

    public int getConfigVersion() { return sp.getInt(K_VERSION, 0); }

    public String getIconSignature(int px) {
        return getThemeId() + "_" + px + "_" + (isIconDrops() ? 1 : 0) + "_"
                + (isStripIconBg() ? 1 : 0) + "_" + getIconGlassAlpha();
    }
}
