package com.liquidglass.launcher;

import android.app.WallpaperManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.net.Uri;
import android.os.Build;
import android.util.DisplayMetrics;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

/**
 * Loads built-in HD wallpapers, procedural gradient wallpapers, custom gallery photos,
 * and applies Home Screen / Lock Screen wallpapers safely across Android 5.0 - 16.
 */
public class WallpaperManagerHelper {
    public static final String WP_SAKURA = "sakura";
    public static final String WP_EMERALD = "emerald";
    public static final String WP_SAPPHIRE = "sapphire";
    public static final String WP_AURORA = "aurora";
    public static final String WP_OBSIDIAN = "obsidian";
    public static final String WP_SYSTEM = "system";
    public static final String WP_CUSTOM = "custom";

    private static final String CUSTOM_FILE = "custom_wallpaper.jpg";

    public static File getCustomFile(Context ctx) {
        return new File(ctx.getFilesDir(), CUSTOM_FILE);
    }

    public static boolean hasCustomWallpaper(Context ctx) {
        File f = getCustomFile(ctx);
        return f.exists() && f.length() > 1024;
    }

    public static boolean importCustomWallpaper(Context ctx, Uri uri, RamOptimizer ram, Prefs prefs) {
        if (uri == null) return false;
        int maxDim = ram.getMaxWallpaperDim(prefs);
        InputStream in1 = null, in2 = null;
        FileOutputStream fos = null;
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            in1 = ctx.getContentResolver().openInputStream(uri);
            if (in1 == null) return false;
            BitmapFactory.decodeStream(in1, null, bounds);
            in1.close();
            in1 = null;

            int sample = 1;
            while (bounds.outWidth / sample > maxDim * 1.4f || bounds.outHeight / sample > maxDim * 1.4f) {
                sample *= 2;
            }
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inSampleSize = sample;
            opts.inPreferredConfig = Bitmap.Config.RGB_565;

            in2 = ctx.getContentResolver().openInputStream(uri);
            if (in2 == null) return false;
            Bitmap bmp = BitmapFactory.decodeStream(in2, null, opts);
            if (bmp == null) return false;

            File out = getCustomFile(ctx);
            fos = new FileOutputStream(out);
            bmp.compress(Bitmap.CompressFormat.JPEG, 88, fos);
            fos.flush();
            bmp.recycle();
            return true;
        } catch (Throwable t) {
            return false;
        } finally {
            try { if (in1 != null) in1.close(); } catch (Throwable ignored) {}
            try { if (in2 != null) in2.close(); } catch (Throwable ignored) {}
            try { if (fos != null) fos.close(); } catch (Throwable ignored) {}
        }
    }

    public static Bitmap loadWallpaperBitmap(Context ctx, String wpId, RamOptimizer ram, Prefs prefs) {
        if (WP_SYSTEM.equals(wpId)) {
            return null; // Let Android's real live wallpaper shine transparently underneath!
        }
        int maxDim = ram.getMaxWallpaperDim(prefs);
        try {
            if (WP_CUSTOM.equals(wpId) && hasCustomWallpaper(ctx)) {
                return decodeFileSafe(getCustomFile(ctx), maxDim);
            }
            if (WP_EMERALD.equals(wpId)) {
                return decodeResSafe(ctx, R.drawable.wp_emerald_aurora, maxDim);
            }
            if (WP_SAPPHIRE.equals(wpId)) {
                return decodeResSafe(ctx, R.drawable.wp_sapphire_chrome, maxDim);
            }
            if (WP_AURORA.equals(wpId)) {
                return createProceduralAurora(ctx, maxDim);
            }
            if (WP_OBSIDIAN.equals(wpId)) {
                return createProceduralObsidian(ctx, maxDim);
            }
            return decodeResSafe(ctx, R.drawable.wp_sakura_glass, maxDim);
        } catch (Throwable t) {
            return createProceduralObsidian(ctx, 720);
        }
    }

    private static Bitmap decodeResSafe(Context ctx, int resId, int maxDim) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeResource(ctx.getResources(), resId, bounds);
        int sample = 1;
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeResource(ctx.getResources(), resId, opts);
    }

    private static Bitmap decodeFileSafe(File file, int maxDim) {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        BitmapFactory.decodeFile(file.getAbsolutePath(), bounds);
        int sample = 1;
        while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
            sample *= 2;
        }
        BitmapFactory.Options opts = new BitmapFactory.Options();
        opts.inSampleSize = sample;
        opts.inPreferredConfig = Bitmap.Config.RGB_565;
        return BitmapFactory.decodeFile(file.getAbsolutePath(), opts);
    }

    private static Bitmap createProceduralAurora(Context ctx, int maxDim) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int h = Math.min(maxDim, Math.max(960, dm.heightPixels));
        int w = Math.max(540, (int) (h * 0.5625f));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFF0A1128, 0xFF1A1446, 0xFF0E2A47, 0xFF091426},
                new float[]{0f, 0.35f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);

        p.setShader(new RadialGradient(w * 0.22f, h * 0.58f, w * 0.85f,
                new int[]{0x883CF0FF, 0x336C4BFF, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new RadialGradient(w * 0.82f, h * 0.42f, w * 0.75f,
                new int[]{0x88FF6CC6, 0x22FFB86C, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new RadialGradient(w * 0.50f, h * 0.86f, w * 0.72f,
                new int[]{0x6640E5A5, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        return bmp;
    }

    private static Bitmap createProceduralObsidian(Context ctx, int maxDim) {
        DisplayMetrics dm = ctx.getResources().getDisplayMetrics();
        int h = Math.min(maxDim, Math.max(960, dm.heightPixels));
        int w = Math.max(540, (int) (h * 0.5625f));
        Bitmap bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setShader(new LinearGradient(0, 0, w, h,
                new int[]{0xFF140D16, 0xFF28121E, 0xFF12101A, 0xFF0A0A0E},
                new float[]{0f, 0.4f, 0.75f, 1f}, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new RadialGradient(w * 0.72f, h * 0.62f, w * 0.78f,
                new int[]{0x55E8B4A0, 0x22802B48, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        p.setShader(new RadialGradient(w * 0.18f, h * 0.25f, w * 0.62f,
                new int[]{0x337CE0FF, 0x00000000}, null, Shader.TileMode.CLAMP));
        c.drawRect(0, 0, w, h, p);
        return bmp;
    }

    /**
     * Applies wallpaper to Home Screen, Lock Screen, or Both!
     * Target flags: 1 = Home, 2 = Lock, 3 = Both.
     */
    public static String applySystemWallpaper(Context ctx, Bitmap bmp, int target) {
        if (bmp == null || bmp.isRecycled()) return "No wallpaper selected";
        try {
            WallpaperManager wm = WallpaperManager.getInstance(ctx.getApplicationContext());
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                int flags = 0;
                if ((target & 1) != 0) flags |= WallpaperManager.FLAG_SYSTEM;
                if ((target & 2) != 0) flags |= WallpaperManager.FLAG_LOCK;
                wm.setBitmap(bmp, null, true, flags);
                if (target == 2) return "Lock screen wallpaper applied!";
                if (target == 1) return "Home screen wallpaper applied!";
                return "Home & Lock screen wallpaper applied!";
            } else {
                wm.setBitmap(bmp);
                return "Wallpaper applied! (Android 5/6 applies globally)";
            }
        } catch (Throwable t) {
            // OEM fallback chooser (MIUI / Vivo / Oppo / Samsung restrict direct lock writes on some ROMs)
            try {
                Intent intent = new Intent(Intent.ACTION_SET_WALLPAPER);
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                ctx.startActivity(Intent.createChooser(intent, "Set Wallpaper"));
                return "Opened system wallpaper chooser for your device.";
            } catch (Throwable ignored) {
                return "Could not apply directly on this ROM.";
            }
        }
    }
}
