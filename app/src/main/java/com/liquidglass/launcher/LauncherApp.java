package com.liquidglass.launcher;

import android.app.Application;
import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import java.io.PrintWriter;
import java.io.StringWriter;

/**
 * Application entry point with global crash shield so the default launcher
 * records unexpected errors gracefully instead of looping crashes on any device.
 */
public class LauncherApp extends Application {
    private static final String TAG = "LiquidGlassLauncher";
    private static final String CRASH_PREF = "lg_crash_log";
    private static final String KEY_LAST_CRASH = "last_crash";
    private static final String KEY_CRASH_TIME = "crash_time";

    private static LauncherApp instance;
    private RamOptimizer ramOptimizer;
    private IconCache iconCache;

    @Override
    public void onCreate() {
        super.onCreate();
        instance = this;
        installCrashShield();
        ramOptimizer = new RamOptimizer(this);
        iconCache = new IconCache(this, ramOptimizer);
    }

    public static LauncherApp get() {
        return instance;
    }

    public RamOptimizer getRamOptimizer() {
        return ramOptimizer;
    }

    public IconCache getIconCache() {
        return iconCache;
    }

    private void installCrashShield() {
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                StringWriter sw = new StringWriter();
                throwable.printStackTrace(new PrintWriter(sw));
                String trace = sw.toString();
                if (trace.length() > 1600) {
                    trace = trace.substring(0, 1600);
                }
                SharedPreferences sp = getSharedPreferences(CRASH_PREF, Context.MODE_PRIVATE);
                sp.edit()
                        .putString(KEY_LAST_CRASH, thread.getName() + ": " + trace)
                        .putLong(KEY_CRASH_TIME, System.currentTimeMillis())
                        .commit();
                Log.e(TAG, "Captured crash safely", throwable);
            } catch (Throwable ignored) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    public static String getLastCrash(Context ctx) {
        try {
            return ctx.getSharedPreferences(CRASH_PREF, Context.MODE_PRIVATE)
                    .getString(KEY_LAST_CRASH, "");
        } catch (Throwable t) {
            return "";
        }
    }

    public static void clearLastCrash(Context ctx) {
        try {
            ctx.getSharedPreferences(CRASH_PREF, Context.MODE_PRIVATE).edit().clear().apply();
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void onTrimMemory(int level) {
        super.onTrimMemory(level);
        if (iconCache != null) {
            iconCache.onTrimMemory(level);
        }
    }

    @Override
    public void onLowMemory() {
        super.onLowMemory();
        if (iconCache != null) {
            iconCache.clearMemoryOnly();
        }
    }
}
