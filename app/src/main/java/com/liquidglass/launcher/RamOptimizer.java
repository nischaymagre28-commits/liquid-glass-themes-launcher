package com.liquidglass.launcher;

import android.app.ActivityManager;
import android.content.Context;
import android.os.Build;

/**
 * Automatically tunes caches, icon resolution, blur radius, and particle density
 * for 2GB, 4GB, 6GB, and 8GB+ RAM Android phones (32-bit and 64-bit).
 */
public class RamOptimizer {
    public static final int MODE_AUTO = 0;
    public static final int MODE_2GB = 1;
    public static final int MODE_4GB = 2;
    public static final int MODE_6GB = 3;
    public static final int MODE_8GB = 4;

    private final Context appContext;
    private final long totalRamMb;
    private final boolean lowRamDevice;

    public RamOptimizer(Context context) {
        this.appContext = context.getApplicationContext();
        long mb = 3072;
        boolean low = false;
        try {
            ActivityManager am = (ActivityManager) appContext.getSystemService(Context.ACTIVITY_SERVICE);
            if (am != null) {
                ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
                am.getMemoryInfo(mi);
                mb = Math.max(512, mi.totalMem / (1024L * 1024L));
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.KITKAT) {
                    low = am.isLowRamDevice();
                }
            }
        } catch (Throwable ignored) {
        }
        this.totalRamMb = mb;
        this.lowRamDevice = low;
    }

    public long getTotalRamMb() {
        return totalRamMb;
    }

    public boolean isLowRamDevice() {
        return lowRamDevice;
    }

    public int getDetectedTier() {
        if (lowRamDevice || totalRamMb <= 2600) return MODE_2GB;
        if (totalRamMb <= 4800) return MODE_4GB;
        if (totalRamMb <= 6800) return MODE_6GB;
        return MODE_8GB;
    }

    public int getEffectiveTier(Prefs prefs) {
        int m = prefs.getRamMode();
        if (m == MODE_AUTO) return getDetectedTier();
        return Math.max(MODE_2GB, Math.min(MODE_8GB, m));
    }

    public String getDetectedTierLabel() {
        int gb = (int) Math.max(1, Math.round(totalRamMb / 1024.0));
        switch (getDetectedTier()) {
            case MODE_2GB: return gb + " GB RAM • Smooth Lite";
            case MODE_4GB: return gb + " GB RAM • Balanced";
            case MODE_6GB: return gb + " GB RAM • High Quality";
            default: return gb + " GB RAM • Ultra Fluid";
        }
    }

    public int getIconRenderPx(Prefs prefs) {
        switch (getEffectiveTier(prefs)) {
            case MODE_2GB: return 112;
            case MODE_4GB: return 136;
            case MODE_6GB: return 160;
            default: return 184;
        }
    }

    public int getIconCacheBytes(Prefs prefs) {
        long maxHeap = Runtime.getRuntime().maxMemory();
        int desiredMb;
        switch (getEffectiveTier(prefs)) {
            case MODE_2GB: desiredMb = 10; break;
            case MODE_4GB: desiredMb = 20; break;
            case MODE_6GB: desiredMb = 32; break;
            default: desiredMb = 44; break;
        }
        int safeCap = (int) Math.max(6L * 1024L * 1024L, maxHeap / 6L);
        return Math.min(desiredMb * 1024 * 1024, safeCap);
    }

    public int getWorkerThreads(Prefs prefs) {
        int cores = Math.max(1, Runtime.getRuntime().availableProcessors());
        switch (getEffectiveTier(prefs)) {
            case MODE_2GB: return 1;
            case MODE_4GB: return Math.min(2, cores);
            case MODE_6GB: return Math.min(3, cores);
            default: return Math.min(4, cores);
        }
    }

    public int getOrbCount(Prefs prefs) {
        switch (getEffectiveTier(prefs)) {
            case MODE_2GB: return 7;
            case MODE_4GB: return 12;
            case MODE_6GB: return 16;
            default: return 22;
        }
    }

    public int getBlurDownsample(Prefs prefs) {
        switch (getEffectiveTier(prefs)) {
            case MODE_2GB: return 8;
            case MODE_4GB: return 6;
            case MODE_6GB: return 5;
            default: return 4;
        }
    }

    public int getMaxWallpaperDim(Prefs prefs) {
        switch (getEffectiveTier(prefs)) {
            case MODE_2GB: return 1080;
            case MODE_4GB: return 1440;
            case MODE_6GB: return 1680;
            default: return 1920;
        }
    }
}
