package com.liquidglass.launcher;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowManager;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

/**
 * Interactive Liquid Glass Theme, Clock, Wallpaper (3D/4D/5D + Lock Screen),
 * Motion/Sliding, and RAM Performance Studio.
 */
public class ThemeStudioDialog {
    public interface Callbacks {
        void onThemeChanged();
        void onClockChanged();
        void onWallpaperSelected(String wpId);
        void onPickCustomWallpaper();
        void onApplySystemWallpaper(int targetFlags); // 1=home, 2=lock, 3=both
        void onPreviewLockScreen();
        void onDepthChanged();
        void onLayoutChanged();
        void onRamModeChanged();
        void onClearCache();
        void onSetDefaultLauncher();
        void onToggleCleanView();
        void onUnhideAll();
    }

    private final Context ctx;
    private final Prefs prefs;
    private final RamOptimizer ram;
    private final IconCache iconCache;
    private final Callbacks cb;
    private final Dialog dialog;
    private final LinearLayout bodyContainer;
    private final TextView[] tabButtons = new TextView[5];
    private int activeTab = 0;

    public ThemeStudioDialog(Context ctx, Prefs prefs, RamOptimizer ram, IconCache iconCache, Callbacks cb) {
        this.ctx = ctx;
        this.prefs = prefs;
        this.ram = ram;
        this.iconCache = iconCache;
        this.cb = cb;

        dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
            WindowManager.LayoutParams lp = dialog.getWindow().getAttributes();
            lp.gravity = Gravity.BOTTOM;
            lp.width = WindowManager.LayoutParams.MATCH_PARENT;
            lp.height = WindowManager.LayoutParams.WRAP_CONTENT;
            lp.dimAmount = 0.28f;
            dialog.getWindow().setAttributes(lp);
        }

        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout root = new LinearLayout(ctx);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Math.round(14 * d), Math.round(12 * d), Math.round(14 * d), Math.round(18 * d));
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xE8131E30, 0xF00B1320});
        float[] radii = {28 * d, 28 * d, 28 * d, 28 * d, 0, 0, 0, 0};
        bg.setCornerRadii(radii);
        bg.setStroke(Math.round(1.2f * d), 0x66FFFFFF);
        root.setBackground(bg);

        // Header bar
        LinearLayout header = new LinearLayout(ctx);
        header.setOrientation(HORIZONTAL_ORIENT());
        header.setGravity(Gravity.CENTER_VERTICAL);
        TextView title = new TextView(ctx);
        title.setText("Liquid Glass Studio");
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        header.addView(title, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        TextView cleanBtn = chipBtn("Clean View", 0x33FFFFFF, Color.WHITE, cb::onToggleCleanView);
        header.addView(cleanBtn);

        TextView close = chipBtn("✕", 0x33FFFFFF, Color.WHITE, dialog::dismiss);
        LinearLayout.LayoutParams cLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cLp.leftMargin = Math.round(8 * d);
        header.addView(close, cLp);
        root.addView(header);

        // Tabs strip
        HorizontalScrollView tabScroll = new HorizontalScrollView(ctx);
        tabScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout tabs = new LinearLayout(ctx);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels = {"Themes", "Clock", "Wallpaper", "Motion", "Speed"};
        for (int i = 0; i < labels.length; i++) {
            final int idx = i;
            TextView tv = new TextView(ctx);
            tv.setText(labels[i]);
            tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
            tv.setPadding(Math.round(14 * d), Math.round(8 * d), Math.round(14 * d), Math.round(8 * d));
            LinearLayout.LayoutParams tLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            tLp.rightMargin = Math.round(6 * d);
            tv.setOnClickListener(v -> selectTab(idx));
            tabs.addView(tv, tLp);
            tabButtons[i] = tv;
        }
        tabScroll.addView(tabs);
        LinearLayout.LayoutParams tsLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        tsLp.topMargin = Math.round(10 * d);
        tsLp.bottomMargin = Math.round(10 * d);
        root.addView(tabScroll, tsLp);

        // Scrollable content body capped nicely so user sees live home screen above!
        ScrollView scroll = new ScrollView(ctx);
        int maxH = Math.round(ctx.getResources().getDisplayMetrics().heightPixels * 0.56f);
        bodyContainer = new LinearLayout(ctx);
        bodyContainer.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(bodyContainer);
        root.addView(scroll, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, maxH));

        dialog.setContentView(root);
        selectTab(0);
    }

    private int HORIZONTAL_ORIENT() { return LinearLayout.HORIZONTAL; }

    public void show() {
        dialog.show();
    }

    private void selectTab(int idx) {
        activeTab = idx;
        float d = ctx.getResources().getDisplayMetrics().density;
        for (int i = 0; i < tabButtons.length; i++) {
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(18 * d);
            if (i == idx) {
                gd.setColor(0xFF56D8FF);
                tabButtons[i].setTextColor(0xFF061623);
                tabButtons[i].setTypeface(Typeface.DEFAULT_BOLD);
            } else {
                gd.setColor(0x24FFFFFF);
                gd.setStroke(Math.round(1 * d), 0x40FFFFFF);
                tabButtons[i].setTextColor(0xEEFFFFFF);
                tabButtons[i].setTypeface(Typeface.DEFAULT);
            }
            tabButtons[i].setBackground(gd);
        }
        bodyContainer.removeAllViews();
        switch (idx) {
            case 0: buildThemesTab(); break;
            case 1: buildClockTab(); break;
            case 2: buildWallpaperTab(); break;
            case 3: buildMotionTab(); break;
            default: buildSpeedTab(); break;
        }
    }

    // =========================================================================
    // TAB 0: 9 PURE-CUTOUT ICON THEMES
    // =========================================================================
    private void buildThemesTab() {
        float d = ctx.getResources().getDisplayMetrics().density;
        bodyContainer.addView(sectionLabel("Select Icon Theme (Transparent, No Box Background)"));

        int selectedId = prefs.getThemeId();
        IconRenderer renderer = iconCache.getRenderer();
        for (IconTheme theme : IconTheme.ALL) {
            boolean active = theme.id == selectedId;
            LinearLayout card = new LinearLayout(ctx);
            card.setOrientation(LinearLayout.HORIZONTAL);
            card.setGravity(Gravity.CENTER_VERTICAL);
            card.setPadding(Math.round(12 * d), Math.round(10 * d), Math.round(12 * d), Math.round(10 * d));
            GradientDrawable bg = new GradientDrawable();
            bg.setCornerRadius(18 * d);
            bg.setColor(active ? 0x3340D8FF : 0x16FFFFFF);
            bg.setStroke(Math.round((active ? 1.8f : 1f) * d), active ? 0xFF56D8FF : 0x33FFFFFF);
            card.setBackground(bg);

            // Live swatch of 3 actual rendered icons for this theme (cached for instant tab switches on 2GB RAM!)
            LinearLayout previews = new LinearLayout(ctx);
            previews.setOrientation(LinearLayout.HORIZONTAL);
            String[] glyphs = {"chat", "mail", "google"};
            int pvSz = Math.round(40 * d);
            for (String g : glyphs) {
                ImageView iv = new ImageView(ctx);
                try {
                    String sk = "sw_" + theme.id + "_" + g + "_" + (prefs.isIconDrops() ? 1 : 0) + "_" + prefs.getIconGlassAlpha();
                    Bitmap b = iconCache.getCached(sk);
                    if (b == null || b.isRecycled()) {
                        b = renderer.renderSampleGlyph(g, theme.id, 96, prefs.isIconDrops(), prefs.getIconGlassAlpha());
                        iconCache.putCached(sk, b);
                    }
                    iv.setImageBitmap(b);
                } catch (Throwable ignored) {}
                LinearLayout.LayoutParams iLp = new LinearLayout.LayoutParams(pvSz, pvSz);
                iLp.rightMargin = Math.round(3 * d);
                previews.addView(iv, iLp);
            }
            card.addView(previews);

            LinearLayout meta = new LinearLayout(ctx);
            meta.setOrientation(LinearLayout.VERTICAL);
            meta.setPadding(Math.round(8 * d), 0, 0, 0);
            TextView name = new TextView(ctx);
            name.setText(theme.name);
            name.setTextColor(Color.WHITE);
            name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f);
            name.setTypeface(Typeface.DEFAULT_BOLD);
            TextView tag = new TextView(ctx);
            tag.setText(theme.tag + (active ? "  •  ACTIVE" : ""));
            tag.setTextColor(active ? 0xFF56D8FF : 0xBBFFFFFF);
            tag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            meta.addView(name);
            meta.addView(tag);
            card.addView(meta, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            TextView matchWp = chipBtn("Match", 0x2A56D8FF, 0xFFE6FAFF, () -> {
                prefs.setThemeId(theme.id);
                prefs.setWallpaperId(theme.recommendedWallpaper);
                iconCache.clearMemoryOnly();
                cb.onThemeChanged();
                cb.onWallpaperSelected(theme.recommendedWallpaper);
                selectTab(0);
            });
            matchWp.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
            matchWp.setPadding(Math.round(9 * d), Math.round(6 * d), Math.round(9 * d), Math.round(6 * d));
            card.addView(matchWp);

            card.setOnClickListener(v -> {
                prefs.setThemeId(theme.id);
                iconCache.clearMemoryOnly();
                cb.onThemeChanged();
                selectTab(0);
                Toast.makeText(ctx, "Theme: " + theme.name, Toast.LENGTH_SHORT).show();
            });

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            lp.bottomMargin = Math.round(8 * d);
            bodyContainer.addView(card, lp);
        }

        bodyContainer.addView(sectionLabel("Icon Glass Fine-Tuning"));
        bodyContainer.addView(toggleRow("Strip White/Square Icon Backgrounds", prefs.isStripIconBg(), v -> {
            prefs.setStripIconBg(v);
            iconCache.clearMemoryOnly();
            cb.onThemeChanged();
        }));
        bodyContainer.addView(toggleRow("Water Droplets on Icons", prefs.isIconDrops(), v -> {
            prefs.setIconDrops(v);
            iconCache.clearMemoryOnly();
            cb.onThemeChanged();
        }));
        bodyContainer.addView(sliderRow("Glass Opacity / Gloss", 35, 100, prefs.getIconGlassAlpha(), val -> {
            prefs.setIconGlassAlpha(val);
            iconCache.clearMemoryOnly();
            cb.onThemeChanged();
        }));
    }

    // =========================================================================
    // TAB 1: LIQUID GLASS CLOCK & TRANSPARENT BLUR
    // =========================================================================
    private void buildClockTab() {
        bodyContainer.addView(sectionLabel("Clock Style"));
        String[] styles = {"Waterdrop Glass", "Frosted Blur Pill", "Minimal Hollow", "3D Chrome", "Hidden"};
        bodyContainer.addView(optionGrid(styles, prefs.getClockStyle(), idx -> {
            prefs.setClockStyle(idx);
            cb.onClockChanged();
            selectTab(1);
        }));

        bodyContainer.addView(sectionLabel("Clock Blur & Depth Options"));
        bodyContainer.addView(toggleRow("24-Hour Time Format", prefs.isClock24h(), v -> {
            prefs.setClock24h(v);
            cb.onClockChanged();
        }));
        bodyContainer.addView(toggleRow("Water Droplets on Clock Digits", prefs.isClockDrops(), v -> {
            prefs.setClockDrops(v);
            cb.onClockChanged();
        }));
        bodyContainer.addView(sliderRow("Frosted Glass Blur Radius", 0, 25, prefs.getClockBlur(), v -> {
            prefs.setClockBlur(v);
            cb.onClockChanged();
        }));
        bodyContainer.addView(sliderRow("Clock Transparency", 25, 100, prefs.getClockOpacity(), v -> {
            prefs.setClockOpacity(v);
            cb.onClockChanged();
        }));
        bodyContainer.addView(sliderRow("Clock Size (%)", 70, 135, prefs.getClockScale(), v -> {
            prefs.setClockScale(v);
            cb.onClockChanged();
        }));
        bodyContainer.addView(sliderRow("Clock Vertical Position", -20, 100, prefs.getClockYOffsetDp(), v -> {
            prefs.setClockYOffsetDp(v);
            cb.onClockChanged();
        }));
    }

    // =========================================================================
    // TAB 2: CUSTOM WALLPAPER, 3D/4D/5D DEPTH & LOCK SCREEN WALLPAPER
    // =========================================================================
    private void buildWallpaperTab() {
        float d = ctx.getResources().getDisplayMetrics().density;
        bodyContainer.addView(sectionLabel("Custom Photo & Lock Screen Wallpaper"));

        LinearLayout actionRow1 = new LinearLayout(ctx);
        actionRow1.setOrientation(LinearLayout.HORIZONTAL);
        TextView pickBtn = chipBtn("Pick Gallery Photo", 0xFF56D8FF, 0xFF061623, cb::onPickCustomWallpaper);
        TextView previewLock = chipBtn("Lock Screen Preview", 0xFF28E09B, 0xFF061F17, () -> {
            dialog.dismiss();
            cb.onPreviewLockScreen();
        });
        LinearLayout.LayoutParams bLp1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        bLp1.rightMargin = Math.round(6 * d);
        actionRow1.addView(pickBtn, bLp1);
        actionRow1.addView(previewLock, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bodyContainer.addView(actionRow1);

        LinearLayout actionRow2 = new LinearLayout(ctx);
        actionRow2.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams r2Lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        r2Lp.topMargin = Math.round(8 * d);
        TextView setHome = chipBtn("Set Home WP", 0x28FFFFFF, Color.WHITE, () -> cb.onApplySystemWallpaper(1));
        TextView setLock = chipBtn("Set Lock WP", 0x28FFFFFF, Color.WHITE, () -> cb.onApplySystemWallpaper(2));
        TextView setBoth = chipBtn("Set Both", 0x3856D8FF, Color.WHITE, () -> cb.onApplySystemWallpaper(3));
        LinearLayout.LayoutParams sLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp.rightMargin = Math.round(6 * d);
        actionRow2.addView(setHome, sLp);
        LinearLayout.LayoutParams sLp2 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        sLp2.rightMargin = Math.round(6 * d);
        actionRow2.addView(setLock, sLp2);
        actionRow2.addView(setBoth, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bodyContainer.addView(actionRow2, r2Lp);

        bodyContainer.addView(sectionLabel("Built-in Glass Wallpapers"));
        String[] wpNames = {"Sakura Glass", "Emerald Aurora", "Sapphire Chrome", "Crystal Prism", "Obsidian Rose", "System Live"};
        String[] wpIds = {
                WallpaperManagerHelper.WP_SAKURA,
                WallpaperManagerHelper.WP_EMERALD,
                WallpaperManagerHelper.WP_SAPPHIRE,
                WallpaperManagerHelper.WP_AURORA,
                WallpaperManagerHelper.WP_OBSIDIAN,
                WallpaperManagerHelper.WP_SYSTEM
        };
        int curIdx = 0;
        String curWp = prefs.getWallpaperId();
        for (int i = 0; i < wpIds.length; i++) if (wpIds[i].equals(curWp)) curIdx = i;
        bodyContainer.addView(optionGrid(wpNames, curIdx, idx -> {
            prefs.setWallpaperId(wpIds[idx]);
            cb.onWallpaperSelected(wpIds[idx]);
            selectTab(2);
        }));
        if (WallpaperManagerHelper.hasCustomWallpaper(ctx)) {
            TextView useCustom = chipBtn("Use Saved Custom Gallery Photo",
                    WallpaperManagerHelper.WP_CUSTOM.equals(curWp) ? 0xFF56D8FF : 0x28FFFFFF,
                    WallpaperManagerHelper.WP_CUSTOM.equals(curWp) ? 0xFF061623 : Color.WHITE, () -> {
                        prefs.setWallpaperId(WallpaperManagerHelper.WP_CUSTOM);
                        cb.onWallpaperSelected(WallpaperManagerHelper.WP_CUSTOM);
                        selectTab(2);
                    });
            LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            uLp.topMargin = Math.round(6 * d);
            bodyContainer.addView(useCustom, uLp);
        }

        bodyContainer.addView(sectionLabel("Wallpaper Depth Effect (3D / 4D / 5D)"));
        String[] depths = {"Off", "3D Parallax", "4D Bokeh Depth", "5D Glass Ripple"};
        bodyContainer.addView(optionGrid(depths, prefs.getDepthMode(), idx -> {
            prefs.setDepthMode(idx);
            cb.onDepthChanged();
            selectTab(2);
        }));
        bodyContainer.addView(sliderRow("Depth Intensity", 15, 100, prefs.getDepthStrength(), v -> {
            prefs.setDepthStrength(v);
            cb.onDepthChanged();
        }));
    }

    // =========================================================================
    // TAB 3: SLIDING ANIMATIONS & GRID
    // =========================================================================
    private void buildMotionTab() {
        bodyContainer.addView(sectionLabel("Page Sliding & Scrolling Animation"));
        String[] slides = {"Smooth Glass", "3D Cube", "Depth Zoom", "Liquid Stack", "Tilt Cascade", "Classic Flat"};
        bodyContainer.addView(optionGrid(slides, prefs.getSlideAnim(), idx -> {
            prefs.setSlideAnim(idx);
            cb.onLayoutChanged();
            selectTab(3);
        }));

        bodyContainer.addView(sectionLabel("Home Screen Grid"));
        String[] grids = {"4 × 5", "4 × 6", "5 × 5", "5 × 6"};
        int gIdx = 0;
        if (prefs.getGridCols() == 4 && prefs.getGridRows() == 6) gIdx = 1;
        else if (prefs.getGridCols() == 5 && prefs.getGridRows() == 5) gIdx = 2;
        else if (prefs.getGridCols() == 5 && prefs.getGridRows() == 6) gIdx = 3;
        bodyContainer.addView(optionGrid(grids, gIdx, idx -> {
            if (idx == 0) { prefs.setGridCols(4); prefs.setGridRows(5); }
            else if (idx == 1) { prefs.setGridCols(4); prefs.setGridRows(6); }
            else if (idx == 2) { prefs.setGridCols(5); prefs.setGridRows(5); }
            else { prefs.setGridCols(5); prefs.setGridRows(6); }
            cb.onLayoutChanged();
            selectTab(3);
        }));

        bodyContainer.addView(sliderRow("Icon Size (dp)", 42, 72, prefs.getIconSizeDp(), v -> {
            prefs.setIconSizeDp(v);
            cb.onLayoutChanged();
        }));
        bodyContainer.addView(toggleRow("Show App Labels", prefs.isShowLabels(), v -> {
            prefs.setShowLabels(v);
            cb.onLayoutChanged();
        }));
        bodyContainer.addView(toggleRow("Show Bottom Floating Dock", prefs.isShowDock(), v -> {
            prefs.setShowDock(v);
            cb.onLayoutChanged();
        }));
    }

    // =========================================================================
    // TAB 4: 2GB-8GB RAM OPTIMIZER, LAG FIX, CRASH SHIELD & DEFAULT LAUNCHER
    // =========================================================================
    private void buildSpeedTab() {
        float d = ctx.getResources().getDisplayMetrics().density;
        bodyContainer.addView(sectionLabel("Universal Performance & RAM Tuner"));

        TextView infoCard = new TextView(ctx);
        String cpuArch = "Universal 32-bit & 64-bit Pure DEX";
        String text = "Detected: " + ram.getDetectedTierLabel()
                + "\nArchitecture: " + cpuArch
                + "\nAndroid API: " + android.os.Build.VERSION.RELEASE + " (API " + android.os.Build.VERSION.SDK_INT + ")"
                + "\nIcon Cache: " + iconCache.getUsedKb() + " KB used";
        infoCard.setText(text);
        infoCard.setTextColor(0xEEFFFFFF);
        infoCard.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        infoCard.setLineSpacing(4f * d, 1f);
        infoCard.setPadding(Math.round(14 * d), Math.round(12 * d), Math.round(14 * d), Math.round(12 * d));
        GradientDrawable icBg = new GradientDrawable();
        icBg.setCornerRadius(16 * d);
        icBg.setColor(0x1E56D8FF);
        icBg.setStroke(Math.round(1 * d), 0x5556D8FF);
        infoCard.setBackground(icBg);
        bodyContainer.addView(infoCard);

        bodyContainer.addView(sectionLabel("Performance Profile (Lag Fix)"));
        String[] ramModes = {"Auto Detect", "2GB Smooth", "4GB Balanced", "6GB High", "8GB+ Ultra"};
        bodyContainer.addView(optionGrid(ramModes, prefs.getRamMode(), idx -> {
            prefs.setRamMode(idx);
            iconCache.clearMemoryOnly();
            cb.onRamModeChanged();
            selectTab(4);
        }));

        LinearLayout sysRow = new LinearLayout(ctx);
        sysRow.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams srLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        srLp.topMargin = Math.round(10 * d);
        TextView defBtn = chipBtn("Set Default Launcher", 0xFF56D8FF, 0xFF061623, () -> {
            dialog.dismiss();
            cb.onSetDefaultLauncher();
        });
        TextView clearBtn = chipBtn("Clear Cache / Fix Lag", 0xFF28E09B, 0xFF061F17, () -> {
            cb.onClearCache();
            selectTab(4);
        });
        LinearLayout.LayoutParams l1 = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
        l1.rightMargin = Math.round(6 * d);
        sysRow.addView(defBtn, l1);
        sysRow.addView(clearBtn, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        bodyContainer.addView(sysRow, srLp);

        int hiddenCount = prefs.getHiddenApps().size();
        if (hiddenCount > 0) {
            TextView unhide = chipBtn("Unhide " + hiddenCount + " Hidden App(s)", 0x33FFE082, Color.WHITE, () -> {
                cb.onUnhideAll();
                selectTab(4);
            });
            LinearLayout.LayoutParams uLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            uLp.topMargin = Math.round(8 * d);
            bodyContainer.addView(unhide, uLp);
        }

        String crash = LauncherApp.getLastCrash(ctx);
        bodyContainer.addView(sectionLabel("Crash Shield Diagnostics"));
        TextView diag = new TextView(ctx);
        diag.setText(crash.isEmpty() ? "✓ No crashes recorded. Launcher running cleanly." : crash);
        diag.setTextColor(crash.isEmpty() ? 0xFF6EF7BE : 0xFFFFB2B8);
        diag.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        diag.setPadding(Math.round(12 * d), Math.round(10 * d), Math.round(12 * d), Math.round(10 * d));
        GradientDrawable dBg = new GradientDrawable();
        dBg.setCornerRadius(14 * d);
        dBg.setColor(0x18FFFFFF);
        diag.setBackground(dBg);
        bodyContainer.addView(diag);
        if (!crash.isEmpty()) {
            TextView clrCrash = chipBtn("Clear Crash Log", 0x33FFFFFF, Color.WHITE, () -> {
                LauncherApp.clearLastCrash(ctx);
                selectTab(4);
            });
            LinearLayout.LayoutParams ccLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            ccLp.topMargin = Math.round(6 * d);
            bodyContainer.addView(clrCrash, ccLp);
        }
    }

    // =========================================================================
    // UI HELPERS
    // =========================================================================
    private TextView sectionLabel(String text) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(0xCC9ADFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setPadding(0, Math.round(12 * d), 0, Math.round(6 * d));
        return tv;
    }

    private TextView chipBtn(String text, int bgColor, int fgColor, Runnable onClick) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView tv = new TextView(ctx);
        tv.setText(text);
        tv.setTextColor(fgColor);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        tv.setTypeface(Typeface.DEFAULT_BOLD);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Math.round(12 * d), Math.round(9 * d), Math.round(12 * d), Math.round(9 * d));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(16 * d);
        gd.setColor(bgColor);
        if (bgColor == 0x28FFFFFF || bgColor == 0x33FFFFFF) {
            gd.setStroke(Math.round(1 * d), 0x44FFFFFF);
        }
        tv.setBackground(gd);
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private View toggleRow(String label, boolean initial, BoolConsumer onChange) {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(ctx);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(Math.round(12 * d), Math.round(6 * d), Math.round(8 * d), Math.round(6 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(14 * d);
        bg.setColor(0x16FFFFFF);
        row.setBackground(bg);

        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(Color.WHITE);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        row.addView(tv, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Switch sw = new Switch(ctx);
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> onChange.accept(isChecked));
        row.addView(sw);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(6 * d);
        row.setLayoutParams(lp);
        return row;
    }

    private View sliderRow(String label, int min, int max, int current, IntConsumer onChange) {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Math.round(12 * d), Math.round(8 * d), Math.round(12 * d), Math.round(8 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(14 * d);
        bg.setColor(0x16FFFFFF);
        box.setBackground(bg);

        LinearLayout top = new LinearLayout(ctx);
        top.setOrientation(LinearLayout.HORIZONTAL);
        TextView name = new TextView(ctx);
        name.setText(label);
        name.setTextColor(Color.WHITE);
        name.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        final TextView valTxt = new TextView(ctx);
        valTxt.setText(String.valueOf(current));
        valTxt.setTextColor(0xFF56D8FF);
        valTxt.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
        top.addView(name, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        top.addView(valTxt);
        box.addView(top);

        SeekBar sb = new SeekBar(ctx);
        sb.setMax(max - min);
        sb.setProgress(Math.max(0, Math.min(max - min, current - min)));
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                valTxt.setText(String.valueOf(min + progress));
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {
                onChange.accept(min + seekBar.getProgress());
            }
        });
        box.addView(sb);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = Math.round(6 * d);
        box.setLayoutParams(lp);
        return box;
    }

    private View optionGrid(String[] options, int selectedIdx, IntConsumer onPick) {
        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout col = new LinearLayout(ctx);
        col.setOrientation(LinearLayout.VERTICAL);
        int perRow = 2;
        for (int i = 0; i < options.length; i += perRow) {
            LinearLayout row = new LinearLayout(ctx);
            row.setOrientation(LinearLayout.HORIZONTAL);
            for (int j = 0; j < perRow; j++) {
                int idx = i + j;
                if (idx >= options.length) {
                    row.addView(new View(ctx), new LinearLayout.LayoutParams(0, 1, 1f));
                    continue;
                }
                boolean sel = idx == selectedIdx;
                TextView btn = new TextView(ctx);
                btn.setText(options[idx]);
                btn.setTextColor(sel ? 0xFF061623 : 0xEEFFFFFF);
                btn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f);
                btn.setTypeface(sel ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
                btn.setGravity(Gravity.CENTER);
                btn.setPadding(Math.round(8 * d), Math.round(9 * d), Math.round(8 * d), Math.round(9 * d));
                GradientDrawable gd = new GradientDrawable();
                gd.setCornerRadius(14 * d);
                gd.setColor(sel ? 0xFF56D8FF : 0x1EFFFFFF);
                if (!sel) gd.setStroke(Math.round(1 * d), 0x33FFFFFF);
                btn.setBackground(gd);
                btn.setOnClickListener(v -> onPick.accept(idx));
                LinearLayout.LayoutParams bLp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                if (j == 0) bLp.rightMargin = Math.round(6 * d);
                row.addView(btn, bLp);
            }
            LinearLayout.LayoutParams rLp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rLp.bottomMargin = Math.round(6 * d);
            col.addView(row, rLp);
        }
        return col;
    }

    private interface BoolConsumer { void accept(boolean v); }
    private interface IntConsumer { void accept(int v); }
}
