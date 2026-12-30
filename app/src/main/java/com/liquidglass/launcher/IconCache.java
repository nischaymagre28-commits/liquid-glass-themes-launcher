package com.liquidglass.launcher;

import android.content.ComponentCallbacks2;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.os.Handler;
import android.os.Looper;
import android.util.LruCache;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Memory-safe async icon cache tuned dynamically for 2GB / 4GB / 6GB / 8GB+ RAM.
 */
public class IconCache {
    public interface Callback {
        void onIconLoaded(String key, Bitmap bitmap);
    }

    private final Context appContext;
    private final RamOptimizer ramOptimizer;
    private final IconRenderer renderer;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private LruCache<String, Bitmap> cache;
    private ExecutorService executor;
    private int currentPoolSize = 0;

    public IconCache(Context context, RamOptimizer ramOptimizer) {
        this.appContext = context.getApplicationContext();
        this.ramOptimizer = ramOptimizer;
        this.renderer = new IconRenderer(appContext);
        Prefs prefs = new Prefs(appContext);
        rebuildCache(ramOptimizer.getIconCacheBytes(prefs));
        ensureExecutor(ramOptimizer.getWorkerThreads(prefs));
    }

    private void rebuildCache(int maxBytes) {
        cache = new LruCache<String, Bitmap>(maxBytes) {
            @Override
            protected int sizeOf(String key, Bitmap value) {
                return value == null ? 1 : value.getByteCount();
            }
        };
    }

    private synchronized void ensureExecutor(int threads) {
        int want = Math.max(1, Math.min(4, threads));
        if (executor == null || executor.isShutdown() || currentPoolSize != want) {
            if (executor != null && !executor.isShutdown()) {
                executor.shutdown();
            }
            currentPoolSize = want;
            executor = Executors.newFixedThreadPool(want);
        }
    }

    public IconRenderer getRenderer() {
        return renderer;
    }

    public Bitmap getCached(String cacheKey) {
        return cache.get(cacheKey);
    }

    public void putCached(String cacheKey, Bitmap bmp) {
        if (cacheKey != null && bmp != null && !bmp.isRecycled()) {
            cache.put(cacheKey, bmp);
        }
    }

    public void loadIcon(final AppInfo info, final Prefs prefs, final Callback cb) {
        final int px = ramOptimizer.getIconRenderPx(prefs);
        final int themeId = prefs.getThemeId();
        final boolean drops = prefs.isIconDrops();
        final boolean stripBg = prefs.isStripIconBg();
        final int glassAlpha = prefs.getIconGlassAlpha();
        final String key = info.componentKey + "|" + themeId + "|" + px + "|" + (drops ? 1 : 0) + "|" + (stripBg ? 1 : 0) + "|" + glassAlpha;

        Bitmap hit = cache.get(key);
        if (hit != null && !hit.isRecycled()) {
            cb.onIconLoaded(info.componentKey, hit);
            return;
        }

        ensureExecutor(ramOptimizer.getWorkerThreads(prefs));
        executor.execute(() -> {
            try {
                Bitmap again = cache.get(key);
                if (again != null && !again.isRecycled()) {
                    mainHandler.post(() -> cb.onIconLoaded(info.componentKey, again));
                    return;
                }
                PackageManager pm = appContext.getPackageManager();
                Bitmap rendered = renderer.renderAppIcon(pm, info, themeId, px, drops, stripBg, glassAlpha);
                if (rendered != null) {
                    cache.put(key, rendered);
                    mainHandler.post(() -> cb.onIconLoaded(info.componentKey, rendered));
                }
            } catch (Throwable ignored) {
            }
        });
    }

    public void clearAll() {
        try {
            cache.evictAll();
            renderer.releaseTextures();
        } catch (Throwable ignored) {
        }
    }

    public void clearMemoryOnly() {
        try {
            cache.evictAll();
        } catch (Throwable ignored) {
        }
    }

    public void onTrimMemory(int level) {
        try {
            if (level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_CRITICAL
                    || level >= ComponentCallbacks2.TRIM_MEMORY_COMPLETE) {
                cache.evictAll();
                renderer.releaseTextures();
            } else if (level >= ComponentCallbacks2.TRIM_MEMORY_MODERATE) {
                cache.trimToSize(cache.maxSize() / 3);
            }
        } catch (Throwable ignored) {
        }
    }

    public int getUsedKb() {
        try {
            return cache.size() / 1024;
        } catch (Throwable t) {
            return 0;
        }
    }
}
