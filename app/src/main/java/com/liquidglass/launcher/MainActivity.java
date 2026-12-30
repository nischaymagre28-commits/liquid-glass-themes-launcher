package com.liquidglass.launcher;

import android.app.Activity;
import android.app.ActivityOptions;
import android.app.role.RoleManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.view.WindowInsetsController;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Main transparent Liquid Glass Android HOME launcher Activity.
 * - Pure cutout icons over full wallpaper (no boxes behind icons!)
 * - Liquid Glass Clock with real frosted wallpaper blur & 3D depth parallax
 * - 3D / 4D / 5D wallpaper depth effects + custom gallery + lock screen wallpaper
 * - 6 smooth horizontal sliding page transitions + frosted swipe-up App Drawer
 * - Adaptive 2GB-8GB RAM engine + Android 5.0 - 16 universal 32/64-bit compatibility
 */
public class MainActivity extends Activity implements DepthSensorController.Listener {
    private static final int REQ_PICK_WALLPAPER = 401;
    private static final int REQ_HOME_ROLE = 402;
    public static final String EXTRA_OPEN_THEMES = "open_themes";

    private Prefs prefs;
    private RamOptimizer ram;
    private IconCache iconCache;
    private DepthSensorController depthController;
    private final ExecutorService bgExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private FrameLayout rootLayout;
    private WallpaperCanvasView wallpaperView;
    private LinearLayout homeColumn;
    private LiquidGlassClockView clockView;
    private LauncherPagerView pagerView;
    private LinearLayout pageDots;
    private LinearLayout dockBar;
    private LinearLayout quickPillRow;
    private AppDrawerView drawerView;
    private LockPreviewOverlay lockPreviewOverlay;

    private final List<AppInfo> installedApps = new ArrayList<>();
    private final List<AppInfo> homeApps = new ArrayList<>();
    private final List<AppInfo> dockApps = new ArrayList<>();
    private Bitmap currentWallpaperBmp;
    private Bitmap currentBlurredPatch;
    private boolean cleanViewMode = false;
    private float lastTiltX = 0f, lastTiltY = 0f, lastScrollNorm = 0f;
    private int lastBatteryPct = 100;
    private boolean lastCharging = false;

    private BroadcastReceiver systemReceiver;
    private BroadcastReceiver pkgReceiver;
    private boolean receiversRegistered = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setupTransparentEdgeToEdge();

        prefs = new Prefs(this);
        ram = LauncherApp.get().getRamOptimizer();
        iconCache = LauncherApp.get().getIconCache();
        depthController = new DepthSensorController(this, this);

        buildUiHierarchy();
        registerSystemReceivers();

        loadWallpaperAsync(prefs.getWallpaperId(), false);
        loadAppsAsync();

        if (!prefs.isFirstRunDone()) {
            prefs.setFirstRunDone(true);
            mainHandler.postDelayed(() ->
                    Toast.makeText(this, "Swipe ↑ Apps • Double-tap Clean View • Long-press Themes", Toast.LENGTH_LONG).show(), 900);
        }

        handleIntentExtras(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        setIntent(intent);
        if (drawerView != null && drawerView.getVisibility() == View.VISIBLE) {
            drawerView.hideAnimated();
        }
        if (lockPreviewOverlay != null) {
            rootLayout.removeView(lockPreviewOverlay);
            lockPreviewOverlay = null;
        }
        if (cleanViewMode) {
            setCleanView(false);
        }
        if (pagerView != null && pagerView.getPageCount() > 0 && intent != null
                && intent.hasCategory(Intent.CATEGORY_HOME)) {
            pagerView.snapToPage(0, true);
        }
        handleIntentExtras(intent);
    }

    private void handleIntentExtras(Intent intent) {
        if (intent != null && intent.getBooleanExtra(EXTRA_OPEN_THEMES, false)) {
            intent.removeExtra(EXTRA_OPEN_THEMES);
            mainHandler.postDelayed(this::openThemeStudio, 260);
        }
    }

    private void setupTransparentEdgeToEdge() {
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        Window w = getWindow();
        if (w == null) return;
        w.addFlags(WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            w.clearFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION);
            w.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
            w.setStatusBarColor(Color.TRANSPARENT);
            w.setNavigationBarColor(Color.TRANSPARENT);
        }
        View decor = w.getDecorView();
        decor.setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                w.setDecorFitsSystemWindows(false);
                WindowInsetsController c = w.getInsetsController();
                if (c != null) {
                    c.setSystemBarsAppearance(0, WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS);
                }
            } catch (Throwable ignored) {}
        }
    }

    private void buildUiHierarchy() {
        float d = getResources().getDisplayMetrics().density;
        rootLayout = new FrameLayout(this);
        rootLayout.setBackgroundColor(Color.TRANSPARENT);

        // Layer 0: Parallax Wallpaper + 4D Bokeh Orbs + 5D Caustic Ripples
        wallpaperView = new WallpaperCanvasView(this);
        wallpaperView.setDepthConfig(prefs.getDepthMode(), prefs.getDepthStrength(), ram.getOrbCount(prefs));
        rootLayout.addView(wallpaperView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Layer 1: Home Content Column (Clock + Pager + Page Dots + Floating Dock)
        homeColumn = new LinearLayout(this);
        homeColumn.setOrientation(LinearLayout.VERTICAL);
        homeColumn.setClipChildren(false);
        homeColumn.setClipToPadding(false);
        int topInset = getStatusBarHeight() + Math.round(12 * d);
        int botInset = getNavBarHeight() + Math.round(10 * d);
        homeColumn.setPadding(0, topInset, 0, botInset);
        rootLayout.addView(homeColumn, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        // Transparent Liquid Glass Clock with Depth Effect
        clockView = new LiquidGlassClockView(this);
        clockView.configure(prefs);
        clockView.setOnClickListener(v -> openClockApp());
        clockView.setOnLongClickListener(v -> { openThemeStudio(); return true; });
        LinearLayout.LayoutParams clockLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clockLp.topMargin = Math.round(prefs.getClockYOffsetDp() * d);
        homeColumn.addView(clockView, clockLp);

        // Subtle horizontal pager containing pure cutout icon grids
        pagerView = new LauncherPagerView(this);
        pagerView.setSlideAnimMode(prefs.getSlideAnim());
        pagerView.setOnPageListener(new LauncherPagerView.OnPageListener() {
            @Override public void onPageScrolled(float scrollNorm, int currentPage) {
                lastScrollNorm = scrollNorm;
                wallpaperView.setParallax(lastTiltX, lastTiltY, lastScrollNorm);
            }
            @Override public void onPageSelected(int page) {
                updatePageDots(page);
            }
            @Override public void onSwipeUp() {
                if (cleanViewMode) setCleanView(false);
                else if (drawerView.getVisibility() != View.VISIBLE) drawerView.showAnimated();
            }
            @Override public void onSwipeDown() {
                if (cleanViewMode) setCleanView(false);
                else expandNotificationShade();
            }
            @Override public void onDoubleTapEmpty() {
                setCleanView(!cleanViewMode);
            }
            @Override public void onLongPressEmpty() {
                openThemeStudio();
            }
            @Override public void onBackgroundTouch(float x, float y) {
                wallpaperView.triggerRipple(x, y);
            }
        });
        homeColumn.addView(pagerView, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        // Page indicator dots + subtle glass Themes shortcut pill
        pageDots = new LinearLayout(this);
        pageDots.setOrientation(LinearLayout.HORIZONTAL);
        pageDots.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams dotsLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, Math.round(20 * d));
        dotsLp.bottomMargin = Math.round(4 * d);
        homeColumn.addView(pageDots, dotsLp);

        // Quick unobtrusive floating action pill row (Themes • Drawer)
        quickPillRow = new LinearLayout(this);
        quickPillRow.setOrientation(LinearLayout.HORIZONTAL);
        quickPillRow.setGravity(Gravity.CENTER);
        TextView themeChip = makeMiniGlassChip("✦ Themes", this::openThemeStudio);
        TextView drawerChip = makeMiniGlassChip("▲ Apps", () -> drawerView.showAnimated());
        LinearLayout.LayoutParams qLp1 = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qLp1.rightMargin = Math.round(8 * d);
        quickPillRow.addView(themeChip, qLp1);
        quickPillRow.addView(drawerChip);
        LinearLayout.LayoutParams qpRowLp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        qpRowLp.bottomMargin = Math.round(6 * d);
        homeColumn.addView(quickPillRow, qpRowLp);

        // Bottom 4-Icon Pure Floating Dock (NO heavy box behind icons!)
        dockBar = new LinearLayout(this);
        dockBar.setOrientation(LinearLayout.HORIZONTAL);
        dockBar.setGravity(Gravity.CENTER);
        dockBar.setBackgroundColor(Color.TRANSPARENT);
        dockBar.setPadding(Math.round(14 * d), Math.round(2 * d), Math.round(14 * d), Math.round(2 * d));
        dockBar.setVisibility(prefs.isShowDock() ? View.VISIBLE : View.GONE);
        homeColumn.addView(dockBar, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        // Layer 2: Frosted Liquid Glass App Drawer (hidden until swipe-up)
        drawerView = new AppDrawerView(this, prefs, iconCache, new AppDrawerView.Listener() {
            @Override public void onAppClick(AppInfo app, View anchor) { launchApp(app, anchor); }
            @Override public void onAppLongClick(AppInfo app, View anchor) { showAppMenu(app); }
            @Override public void onOpenThemes() {
                drawerView.hideAnimated();
                openThemeStudio();
            }
            @Override public void onClose() { drawerView.hideAnimated(); }
        });
        drawerView.setVisibility(View.GONE);
        rootLayout.addView(drawerView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        setContentView(rootLayout);
    }

    private TextView makeMiniGlassChip(String label, Runnable onClick) {
        float d = getResources().getDisplayMetrics().density;
        TextView tv = new TextView(this);
        tv.setText(label);
        tv.setTextColor(0xEEFFFFFF);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        tv.setPadding(Math.round(12 * d), Math.round(4 * d), Math.round(12 * d), Math.round(4 * d));
        tv.setShadowLayer(2f * d, 0, 1f * d, 0x66000000);
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(16 * d);
        gd.setColor(0x28101A28);
        gd.setStroke(Math.round(0.9f * d), 0x48FFFFFF);
        tv.setBackground(gd);
        tv.setOnClickListener(v -> onClick.run());
        return tv;
    }

    private void setCleanView(boolean clean) {
        this.cleanViewMode = clean;
        float alpha = clean ? 0.0f : 1.0f;
        pagerView.animate().alpha(alpha).setDuration(220).start();
        pageDots.animate().alpha(alpha).setDuration(200).start();
        quickPillRow.animate().alpha(alpha).setDuration(200).start();
        dockBar.animate().alpha(alpha).setDuration(220).start();
        if (clean) {
            Toast.makeText(this, "Clean Wallpaper View — double-tap to restore icons", Toast.LENGTH_SHORT).show();
        }
    }

    private void loadAppsAsync() {
        bgExecutor.execute(() -> {
            List<AppInfo> found = new ArrayList<>();
            try {
                PackageManager pm = getPackageManager();
                Intent mainIntent = new Intent(Intent.ACTION_MAIN, null);
                mainIntent.addCategory(Intent.CATEGORY_LAUNCHER);
                List<ResolveInfo> ris = pm.queryIntentActivities(mainIntent, 0);
                String selfPkg = getPackageName();
                Set<String> seen = new HashSet<>();
                for (ResolveInfo ri : ris) {
                    if (ri == null || ri.activityInfo == null) continue;
                    String pkg = ri.activityInfo.packageName;
                    String cls = ri.activityInfo.name;
                    if (selfPkg.equals(pkg)) continue;
                    String key = pkg + "/" + cls;
                    if (seen.contains(key)) continue;
                    seen.add(key);
                    CharSequence labelCs = ri.loadLabel(pm);
                    String label = labelCs == null ? pkg : labelCs.toString();
                    found.add(new AppInfo(label, pkg, cls));
                }
                Collections.sort(found, Comparator.comparing(a -> a.labelLower));
            } catch (Throwable ignored) {
            }

            mainHandler.post(() -> {
                installedApps.clear();
                installedApps.addAll(found);
                rebuildHomeAndDock();
                drawerView.setApps(installedApps);
            });
        });
    }

    private void rebuildHomeAndDock() {
        Set<String> hidden = prefs.getHiddenApps();
        List<AppInfo> visible = new ArrayList<>();
        for (AppInfo a : installedApps) {
            if (!hidden.contains(a.componentKey)) visible.add(a);
        }

        // Resolve dock apps (up to 4 pinned, auto-seeded with Phone/Contacts/Messages/WhatsApp/Chrome/Camera!)
        dockApps.clear();
        String savedCsv = prefs.getDockAppsCsv();
        if (!savedCsv.isEmpty()) {
            String[] keys = savedCsv.split(",");
            for (String k : keys) {
                for (AppInfo a : visible) {
                    if (a.componentKey.equals(k) && dockApps.size() < 4) {
                        dockApps.add(a);
                        break;
                    }
                }
            }
        } else {
            String[] preferred = {"dialer", "phone", "contacts", "messaging", "mms", "whatsapp", "chrome", "camera"};
            for (String kw : preferred) {
                if (dockApps.size() >= 4) break;
                for (AppInfo a : visible) {
                    if (!dockApps.contains(a) && (a.packageName.toLowerCase().contains(kw) || a.labelLower.contains(kw))) {
                        dockApps.add(a);
                        break;
                    }
                }
            }
            for (AppInfo a : visible) {
                if (dockApps.size() >= 4) break;
                if (!dockApps.contains(a)) dockApps.add(a);
            }
        }

        Set<String> dockKeys = new HashSet<>();
        for (AppInfo dApp : dockApps) dockKeys.add(dApp.componentKey);

        homeApps.clear();
        for (AppInfo a : visible) {
            if (!dockKeys.contains(a.componentKey)) {
                homeApps.add(a);
            }
        }

        populatePagerPages();
        populateDock();
    }

    private void populatePagerPages() {
        int prevPage = pagerView.getCurrentPage();
        pagerView.removeAllViews();
        pagerView.setSlideAnimMode(prefs.getSlideAnim());

        int cols = prefs.getGridCols();
        int rows = prefs.getGridRows();
        int perPage = Math.max(6, cols * rows);
        int iconSz = prefs.getIconSizeDp();
        boolean showLbl = prefs.isShowLabels();
        float d = getResources().getDisplayMetrics().density;

        int pageCount = Math.max(1, (int) Math.ceil(homeApps.size() / (float) perPage));
        for (int p = 0; p < pageCount; p++) {
            LinearLayout page = new LinearLayout(this);
            page.setOrientation(LinearLayout.VERTICAL);
            page.setBackgroundColor(Color.TRANSPARENT);
            page.setPadding(Math.round(10 * d), Math.round(4 * d), Math.round(10 * d), Math.round(2 * d));
            page.setClipChildren(false);
            page.setClipToPadding(false);

            int start = p * perPage;
            int end = Math.min(homeApps.size(), start + perPage);

            for (int r = 0; r < rows; r++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setBackgroundColor(Color.TRANSPARENT);
                row.setClipChildren(false);
                row.setClipToPadding(false);

                for (int c = 0; c < cols; c++) {
                    int idx = start + r * cols + c;
                    LinearLayout.LayoutParams cellLp = new LinearLayout.LayoutParams(
                            0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
                    if (idx < end) {
                        final AppInfo app = homeApps.get(idx);
                        final AppTileView tile = new AppTileView(this, app, iconSz, showLbl);
                        tile.setTag(app.componentKey);
                        tile.setOnClickListener(v -> launchApp(app, v));
                        tile.setOnLongClickListener(v -> { showAppMenu(app); return true; });
                        row.addView(tile, cellLp);
                        iconCache.loadIcon(app, prefs, (k, bmp) -> {
                            if (app.componentKey.equals(tile.getTag())) tile.setIconBitmap(bmp);
                        });
                    } else {
                        row.addView(new View(this), cellLp);
                    }
                }
                page.addView(row, new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
            }
            pagerView.addView(page);
        }

        pagerView.snapToPage(Math.min(prevPage, pageCount - 1), false);
        updatePageDots(pagerView.getCurrentPage());
    }

    private void populateDock() {
        dockBar.removeAllViews();
        dockBar.setVisibility(prefs.isShowDock() ? View.VISIBLE : View.GONE);
        int iconSz = Math.min(62, prefs.getIconSizeDp() + 2);
        for (final AppInfo app : dockApps) {
            final AppTileView tile = new AppTileView(this, app, iconSz, false);
            tile.setTag(app.componentKey);
            tile.setOnClickListener(v -> launchApp(app, v));
            tile.setOnLongClickListener(v -> { showAppMenu(app); return true; });
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f);
            dockBar.addView(tile, lp);
            iconCache.loadIcon(app, prefs, (k, bmp) -> {
                if (app.componentKey.equals(tile.getTag())) tile.setIconBitmap(bmp);
            });
        }
    }

    private void updatePageDots(int current) {
        pageDots.removeAllViews();
        int count = pagerView.getPageCount();
        if (count <= 1) return;
        float d = getResources().getDisplayMetrics().density;
        for (int i = 0; i < count; i++) {
            View dot = new View(this);
            boolean active = i == current;
            GradientDrawable gd = new GradientDrawable();
            gd.setCornerRadius(4 * d);
            gd.setColor(active ? 0xEEFFFFFF : 0x66FFFFFF);
            dot.setBackground(gd);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    Math.round((active ? 18 : 6) * d), Math.round(6 * d));
            lp.leftMargin = Math.round(3.5f * d);
            lp.rightMargin = Math.round(3.5f * d);
            pageDots.addView(dot, lp);
        }
    }

    private void loadWallpaperAsync(final String wpId, final boolean toastOnFinish) {
        final int blurRad = prefs.getClockBlur();
        final int downsample = ram.getBlurDownsample(prefs);
        bgExecutor.execute(() -> {
            Bitmap wp = WallpaperManagerHelper.loadWallpaperBitmap(MainActivity.this, wpId, ram, prefs);
            Bitmap patch = null;
            if (wp != null && !wp.isRecycled()) {
                try {
                    int patchW = Math.max(48, wp.getWidth() / downsample);
                    int patchH = Math.max(48, (wp.getHeight() / 3) / downsample);
                    Bitmap crop = Bitmap.createBitmap(wp, 0, 0, wp.getWidth(), Math.max(10, wp.getHeight() / 3));
                    Bitmap scaled = Bitmap.createScaledBitmap(crop, patchW, patchH, true);
                    if (crop != wp && crop != scaled) crop.recycle();
                    patch = blurRad > 0 ? StackBlur.blur(scaled, Math.max(2, blurRad / 2)) : scaled;
                    if (patch != scaled && !scaled.isRecycled()) scaled.recycle();
                } catch (Throwable ignored) {}
            }
            final Bitmap finalWp = wp;
            final Bitmap finalPatch = patch;
            mainHandler.post(() -> {
                currentWallpaperBmp = finalWp;
                currentBlurredPatch = finalPatch;
                wallpaperView.setWallpaperBitmap(finalWp, finalPatch);
                wallpaperView.setDepthConfig(prefs.getDepthMode(), prefs.getDepthStrength(), ram.getOrbCount(prefs));
                clockView.setBlurredWallpaperPatch(finalPatch);
                if (toastOnFinish) {
                    Toast.makeText(MainActivity.this, "Wallpaper updated!", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void reblurClockPatchAsync(final Bitmap wp) {
        if (wp == null || wp.isRecycled()) return;
        final int blurRad = prefs.getClockBlur();
        final int downsample = ram.getBlurDownsample(prefs);
        bgExecutor.execute(() -> {
            Bitmap patch = null;
            try {
                int patchW = Math.max(48, wp.getWidth() / downsample);
                int patchH = Math.max(48, (wp.getHeight() / 3) / downsample);
                Bitmap crop = Bitmap.createBitmap(wp, 0, 0, wp.getWidth(), Math.max(10, wp.getHeight() / 3));
                Bitmap scaled = Bitmap.createScaledBitmap(crop, patchW, patchH, true);
                if (crop != wp && crop != scaled) crop.recycle();
                patch = blurRad > 0 ? StackBlur.blur(scaled, Math.max(2, blurRad / 2)) : scaled;
                if (patch != scaled && !scaled.isRecycled()) scaled.recycle();
            } catch (Throwable ignored) {}
            final Bitmap finalPatch = patch;
            mainHandler.post(() -> {
                currentBlurredPatch = finalPatch;
                wallpaperView.setWallpaperBitmap(wp, finalPatch);
                clockView.setBlurredWallpaperPatch(finalPatch);
            });
        });
    }

    private void launchApp(AppInfo app, View anchor) {
        try {
            Intent intent = new Intent(Intent.ACTION_MAIN);
            intent.addCategory(Intent.CATEGORY_LAUNCHER);
            intent.setComponent(app.componentName);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED);
            if (anchor != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                ActivityOptions opts = ActivityOptions.makeScaleUpAnimation(
                        anchor, anchor.getWidth() / 2, anchor.getHeight() / 2,
                        Math.max(1, anchor.getWidth()), Math.max(1, anchor.getHeight()));
                startActivity(intent, opts.toBundle());
            } else {
                startActivity(intent);
            }
            if (drawerView.getVisibility() == View.VISIBLE) {
                drawerView.hideAnimated();
            }
        } catch (Throwable t) {
            Toast.makeText(this, "Cannot open " + app.label, Toast.LENGTH_SHORT).show();
        }
    }

    private void showAppMenu(AppInfo app) {
        boolean inDock = dockApps.contains(app);
        boolean isHidden = prefs.getHiddenApps().contains(app.componentKey);
        AppContextMenu.show(this, app, inDock, isHidden, new AppContextMenu.Actions() {
            @Override public void onAppInfo(AppInfo a) {
                try {
                    Intent i = new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + a.packageName));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Throwable ignored) {}
            }
            @Override public void onUninstall(AppInfo a) {
                try {
                    Intent i = new Intent(Intent.ACTION_DELETE, Uri.parse("package:" + a.packageName));
                    startActivity(i);
                } catch (Throwable t) {
                    Toast.makeText(MainActivity.this, "System app cannot be uninstalled", Toast.LENGTH_SHORT).show();
                }
            }
            @Override public void onToggleDock(AppInfo a) {
                if (dockApps.contains(a)) {
                    dockApps.remove(a);
                } else {
                    if (dockApps.size() >= 4) dockApps.remove(0);
                    dockApps.add(a);
                }
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i < dockApps.size(); i++) {
                    if (i > 0) sb.append(',');
                    sb.append(dockApps.get(i).componentKey);
                }
                prefs.setDockAppsCsv(sb.toString());
                rebuildHomeAndDock();
            }
            @Override public void onToggleHide(AppInfo a) {
                prefs.toggleHiddenApp(a.componentKey);
                rebuildHomeAndDock();
            }
        });
    }

    private void openThemeStudio() {
        ThemeStudioDialog studio = new ThemeStudioDialog(this, prefs, ram, iconCache, new ThemeStudioDialog.Callbacks() {
            @Override public void onThemeChanged() {
                populatePagerPages();
                populateDock();
                drawerView.refreshIcons();
            }
            @Override public void onClockChanged() {
                clockView.configure(prefs);
                LinearLayout.LayoutParams lp = (LinearLayout.LayoutParams) clockView.getLayoutParams();
                lp.topMargin = Math.round(prefs.getClockYOffsetDp() * getResources().getDisplayMetrics().density);
                clockView.setLayoutParams(lp);
                if (currentWallpaperBmp != null && !currentWallpaperBmp.isRecycled()) {
                    reblurClockPatchAsync(currentWallpaperBmp);
                } else {
                    loadWallpaperAsync(prefs.getWallpaperId(), false);
                }
            }
            @Override public void onWallpaperSelected(String wpId) {
                loadWallpaperAsync(wpId, true);
            }
            @Override public void onPickCustomWallpaper() {
                openGalleryPicker();
            }
            @Override public void onApplySystemWallpaper(int targetFlags) {
                applyCurrentWallpaperToSystem(targetFlags);
            }
            @Override public void onPreviewLockScreen() {
                showLockScreenPreview();
            }
            @Override public void onDepthChanged() {
                wallpaperView.setDepthConfig(prefs.getDepthMode(), prefs.getDepthStrength(), ram.getOrbCount(prefs));
                if (prefs.getDepthMode() != Prefs.DEPTH_OFF) depthController.start();
                else depthController.stop();
            }
            @Override public void onLayoutChanged() {
                populatePagerPages();
                populateDock();
                drawerView.refreshIcons();
            }
            @Override public void onRamModeChanged() {
                wallpaperView.setDepthConfig(prefs.getDepthMode(), prefs.getDepthStrength(), ram.getOrbCount(prefs));
                populatePagerPages();
                populateDock();
                Toast.makeText(MainActivity.this, "Performance profile applied!", Toast.LENGTH_SHORT).show();
            }
            @Override public void onClearCache() {
                iconCache.clearAll();
                System.gc();
                populatePagerPages();
                populateDock();
                Toast.makeText(MainActivity.this, "Cache cleared & RAM optimized!", Toast.LENGTH_SHORT).show();
            }
            @Override public void onSetDefaultLauncher() {
                requestDefaultLauncher();
            }
            @Override public void onToggleCleanView() {
                setCleanView(!cleanViewMode);
            }
            @Override public void onUnhideAll() {
                for (String k : new HashSet<>(prefs.getHiddenApps())) prefs.toggleHiddenApp(k);
                rebuildHomeAndDock();
            }
        });
        studio.show();
    }

    private void showLockScreenPreview() {
        if (lockPreviewOverlay != null) rootLayout.removeView(lockPreviewOverlay);
        lockPreviewOverlay = new LockPreviewOverlay(this, prefs, currentWallpaperBmp, currentBlurredPatch,
                lastBatteryPct, lastCharging, new LockPreviewOverlay.Listener() {
            @Override public void onApplyLockOnly() { applyCurrentWallpaperToSystem(2); }
            @Override public void onApplyBoth() { applyCurrentWallpaperToSystem(3); }
            @Override public void onClose() {
                if (lockPreviewOverlay != null) {
                    rootLayout.removeView(lockPreviewOverlay);
                    lockPreviewOverlay = null;
                }
            }
        });
        rootLayout.addView(lockPreviewOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void openGalleryPicker() {
        try {
            Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
            intent.addCategory(Intent.CATEGORY_OPENABLE);
            intent.setType("image/*");
            startActivityForResult(intent, REQ_PICK_WALLPAPER);
        } catch (Throwable t) {
            try {
                Intent fallback = new Intent(Intent.ACTION_GET_CONTENT);
                fallback.setType("image/*");
                startActivityForResult(Intent.createChooser(fallback, "Choose Wallpaper"), REQ_PICK_WALLPAPER);
            } catch (Throwable ignored) {
                Toast.makeText(this, "No gallery app available", Toast.LENGTH_SHORT).show();
            }
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_WALLPAPER && resultCode == RESULT_OK && data != null && data.getData() != null) {
            final Uri uri = data.getData();
            bgExecutor.execute(() -> {
                boolean ok = WallpaperManagerHelper.importCustomWallpaper(MainActivity.this, uri, ram, prefs);
                mainHandler.post(() -> {
                    if (ok) {
                        prefs.setWallpaperId(WallpaperManagerHelper.WP_CUSTOM);
                        loadWallpaperAsync(WallpaperManagerHelper.WP_CUSTOM, true);
                    } else {
                        Toast.makeText(MainActivity.this, "Could not load selected image", Toast.LENGTH_SHORT).show();
                    }
                });
            });
        }
    }

    private void applyCurrentWallpaperToSystem(final int targetFlags) {
        if (currentWallpaperBmp == null || currentWallpaperBmp.isRecycled()) {
            Toast.makeText(this, "Choose a non-system wallpaper first", Toast.LENGTH_SHORT).show();
            return;
        }
        Toast.makeText(this, "Applying wallpaper…", Toast.LENGTH_SHORT).show();
        bgExecutor.execute(() -> {
            String msg = WallpaperManagerHelper.applySystemWallpaper(MainActivity.this, currentWallpaperBmp, targetFlags);
            mainHandler.post(() -> Toast.makeText(MainActivity.this, msg, Toast.LENGTH_LONG).show());
        });
    }

    private void requestDefaultLauncher() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                RoleManager rm = (RoleManager) getSystemService(Context.ROLE_SERVICE);
                if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_HOME) && !rm.isRoleHeld(RoleManager.ROLE_HOME)) {
                    startActivityForResult(rm.createRequestRoleIntent(RoleManager.ROLE_HOME), REQ_HOME_ROLE);
                    return;
                }
            }
            startActivity(new Intent(Settings.ACTION_HOME_SETTINGS));
        } catch (Throwable t) {
            try {
                Intent i = new Intent(Intent.ACTION_MAIN);
                i.addCategory(Intent.CATEGORY_HOME);
                startActivity(Intent.createChooser(i, "Select Default Launcher"));
            } catch (Throwable ignored) {}
        }
    }

    private void openClockApp() {
        try {
            Intent i = new Intent(android.provider.AlarmClock.ACTION_SHOW_ALARMS);
            startActivity(i);
        } catch (Throwable t) {
            openThemeStudio();
        }
    }

    private void expandNotificationShade() {
        try {
            Object service = getSystemService("statusbar");
            if (service == null) return;
            Class<?> statusBarMgr = Class.forName("android.app.StatusBarManager");
            Method expand = Build.VERSION.SDK_INT >= 17
                    ? statusBarMgr.getMethod("expandNotificationsPanel")
                    : statusBarMgr.getMethod("expand");
            expand.invoke(service);
        } catch (Throwable ignored) {
        }
    }

    private void registerSystemReceivers() {
        if (receiversRegistered) return;
        systemReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                if (intent == null) return;
                String action = intent.getAction();
                if (Intent.ACTION_BATTERY_CHANGED.equals(action)) {
                    int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    int status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                    if (level >= 0 && scale > 0) {
                        lastBatteryPct = Math.round(level * 100f / scale);
                        lastCharging = status == BatteryManager.BATTERY_STATUS_CHARGING
                                || status == BatteryManager.BATTERY_STATUS_FULL;
                        clockView.setBattery(lastBatteryPct, lastCharging);
                    }
                } else {
                    clockView.refreshTime();
                }
            }
        };
        IntentFilter sysFilter = new IntentFilter();
        sysFilter.addAction(Intent.ACTION_TIME_TICK);
        sysFilter.addAction(Intent.ACTION_TIME_CHANGED);
        sysFilter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        sysFilter.addAction(Intent.ACTION_BATTERY_CHANGED);
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(systemReceiver, sysFilter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(systemReceiver, sysFilter);
        }

        pkgReceiver = new BroadcastReceiver() {
            @Override public void onReceive(Context context, Intent intent) {
                iconCache.clearMemoryOnly();
                loadAppsAsync();
            }
        };
        IntentFilter pkgFilter = new IntentFilter();
        pkgFilter.addAction(Intent.ACTION_PACKAGE_ADDED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_REMOVED);
        pkgFilter.addAction(Intent.ACTION_PACKAGE_CHANGED);
        pkgFilter.addDataScheme("package");
        if (Build.VERSION.SDK_INT >= 33) {
            registerReceiver(pkgReceiver, pkgFilter, Context.RECEIVER_EXPORTED);
        } else {
            registerReceiver(pkgReceiver, pkgFilter);
        }
        receiversRegistered = true;
    }

    @Override
    public void onTiltUpdated(float tiltX, float tiltY) {
        lastTiltX = tiltX;
        lastTiltY = tiltY;
        if (prefs.getDepthMode() != Prefs.DEPTH_OFF) {
            wallpaperView.setParallax(tiltX, tiltY, lastScrollNorm);
            clockView.setDepthTilt(tiltX, tiltY);
            float d = getResources().getDisplayMetrics().density;
            float s = prefs.getDepthStrength() / 100f;
            pagerView.setTranslationX(tiltX * 5.5f * d * s);
            pagerView.setTranslationY(tiltY * 3.5f * d * s);
        }
    }

    private int getStatusBarHeight() {
        int resId = getResources().getIdentifier("status_bar_height", "dimen", "android");
        return resId > 0 ? getResources().getDimensionPixelSize(resId) : 0;
    }

    private int getNavBarHeight() {
        int resId = getResources().getIdentifier("navigation_bar_height", "dimen", "android");
        return resId > 0 ? getResources().getDimensionPixelSize(resId) : 0;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (clockView != null) clockView.refreshTime();
        if (wallpaperView != null) wallpaperView.setRunning(true);
        if (depthController != null && prefs.getDepthMode() != Prefs.DEPTH_OFF) {
            depthController.recalibrate();
            depthController.start();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (wallpaperView != null) wallpaperView.setRunning(false);
        if (depthController != null) depthController.stop();
    }

    @Override
    public void onBackPressed() {
        if (lockPreviewOverlay != null) {
            rootLayout.removeView(lockPreviewOverlay);
            lockPreviewOverlay = null;
        } else if (drawerView != null && drawerView.getVisibility() == View.VISIBLE) {
            drawerView.hideAnimated();
        } else if (cleanViewMode) {
            setCleanView(false);
        } else if (pagerView != null && pagerView.getCurrentPage() != 0) {
            pagerView.snapToPage(0, true);
        }
        // As a HOME launcher, pressing Back on page 0 stays safely on home!
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (receiversRegistered) {
            try { unregisterReceiver(systemReceiver); } catch (Throwable ignored) {}
            try { unregisterReceiver(pkgReceiver); } catch (Throwable ignored) {}
            receiversRegistered = false;
        }
        bgExecutor.shutdown();
    }
}
