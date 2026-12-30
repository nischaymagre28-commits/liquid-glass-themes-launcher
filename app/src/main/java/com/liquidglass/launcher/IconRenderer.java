package com.liquidglass.launcher;

import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffColorFilter;
import android.graphics.PorterDuffXfermode;
import android.graphics.RadialGradient;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.SweepGradient;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.os.Build;

import java.util.ArrayDeque;
import java.util.Random;

/**
 * Pure transparent-cutout icon renderer for ALL 9 themes.
 * Guarantees zero opaque square/white backdrop box behind icons so the wallpaper
 * shines cleanly around every icon across every installed app.
 */
public class IconRenderer {
    private final Context appContext;
    private Bitmap emeraldMarbleTex;
    private Bitmap roseGoldMarbleTex;
    private final Object texLock = new Object();

    public IconRenderer(Context context) {
        this.appContext = context.getApplicationContext();
    }

    private Bitmap getEmeraldTexture() {
        synchronized (texLock) {
            if (emeraldMarbleTex == null || emeraldMarbleTex.isRecycled()) {
                try {
                    emeraldMarbleTex = BitmapFactory.decodeResource(appContext.getResources(), R.drawable.tex_emerald_marble);
                } catch (Throwable ignored) {
                }
            }
            return emeraldMarbleTex;
        }
    }

    private Bitmap getRoseGoldTexture() {
        synchronized (texLock) {
            if (roseGoldMarbleTex == null || roseGoldMarbleTex.isRecycled()) {
                try {
                    roseGoldMarbleTex = BitmapFactory.decodeResource(appContext.getResources(), R.drawable.tex_rosegold_marble);
                } catch (Throwable ignored) {
                }
            }
            return roseGoldMarbleTex;
        }
    }

    public void releaseTextures() {
        synchronized (texLock) {
            if (emeraldMarbleTex != null && !emeraldMarbleTex.isRecycled()) {
                emeraldMarbleTex.recycle();
                emeraldMarbleTex = null;
            }
            if (roseGoldMarbleTex != null && !roseGoldMarbleTex.isRecycled()) {
                roseGoldMarbleTex.recycle();
                roseGoldMarbleTex = null;
            }
        }
    }

    public Bitmap renderAppIcon(PackageManager pm, AppInfo info, int themeId, int sizePx,
                                boolean waterDrops, boolean stripBg, int glassAlphaPct) {
        Drawable raw = loadBestDrawable(pm, info);
        return renderDrawable(raw, info.packageName, themeId, sizePx, waterDrops, stripBg, glassAlphaPct);
    }

    /**
     * Also used by ThemeStudioDialog to render crisp preview swatches of every theme.
     */
    public Bitmap renderSampleGlyph(String glyphType, int themeId, int sizePx, boolean waterDrops, int glassAlphaPct) {
        int rawSz = Math.max(96, sizePx);
        Bitmap bmp = Bitmap.createBitmap(rawSz, rawSz, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        float s = rawSz;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        p.setStyle(Paint.Style.FILL);
        if ("chat".equals(glyphType)) {
            p.setShader(new LinearGradient(0, s * 0.1f, s, s * 0.9f, 0xFF39E879, 0xFF0E9F4A, Shader.TileMode.CLAMP));
            RectF oval = new RectF(s * 0.17f, s * 0.19f, s * 0.83f, s * 0.77f);
            c.drawOval(oval, p);
            Path tail = new Path();
            tail.moveTo(s * 0.25f, s * 0.65f);
            tail.lineTo(s * 0.16f, s * 0.84f);
            tail.lineTo(s * 0.40f, s * 0.73f);
            tail.close();
            c.drawPath(tail, p);
            p.setShader(null);
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.065f);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawArc(new RectF(s * 0.31f, s * 0.33f, s * 0.69f, s * 0.65f), 25, 130, false, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(s * 0.39f, s * 0.42f, s * 0.04f, p);
            c.drawCircle(s * 0.61f, s * 0.42f, s * 0.04f, p);
        } else if ("mail".equals(glyphType)) {
            p.setShader(new LinearGradient(0, s * 0.2f, s, s * 0.8f, 0xFF47C5FF, 0xFF0B6DE8, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(s * 0.14f, s * 0.25f, s * 0.86f, s * 0.75f), s * 0.10f, s * 0.10f, p);
            p.setShader(null);
            p.setColor(0xEEFFFFFF);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.055f);
            p.setStrokeJoin(Paint.Join.ROUND);
            Path env = new Path();
            env.moveTo(s * 0.19f, s * 0.31f);
            env.lineTo(s * 0.50f, s * 0.54f);
            env.lineTo(s * 0.81f, s * 0.31f);
            c.drawPath(env, p);
        } else if ("cam".equals(glyphType)) {
            p.setShader(new LinearGradient(0, s * 0.2f, s, s * 0.85f, 0xFFFF7A59, 0xFFD92698, Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(s * 0.18f, s * 0.18f, s * 0.82f, s * 0.82f), s * 0.20f, s * 0.20f, p);
            p.setShader(null);
            p.setColor(Color.WHITE);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.06f);
            c.drawCircle(s * 0.5f, s * 0.5f, s * 0.16f, p);
            p.setStyle(Paint.Style.FILL);
            c.drawCircle(s * 0.69f, s * 0.32f, s * 0.04f, p);
        } else {
            p.setShader(new SweepGradient(s * 0.5f, s * 0.5f,
                    new int[]{0xFFEA4335, 0xFFFBBC05, 0xFF34A853, 0xFF4285F4, 0xFFEA4335}, null));
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.13f);
            p.setStrokeCap(Paint.Cap.ROUND);
            c.drawArc(new RectF(s * 0.23f, s * 0.23f, s * 0.77f, s * 0.77f), 25, 305, false, p);
            p.setStyle(Paint.Style.STROKE);
            p.setStrokeWidth(s * 0.12f);
            p.setShader(null);
            p.setColor(0xFF4285F4);
            c.drawLine(s * 0.52f, s * 0.50f, s * 0.79f, s * 0.50f, p);
        }
        Drawable d = new BitmapDrawable(appContext.getResources(), bmp);
        Bitmap out = renderDrawable(d, glyphType, themeId, sizePx, waterDrops, false, glassAlphaPct);
        if (bmp != out && !bmp.isRecycled()) bmp.recycle();
        return out;
    }

    private Drawable loadBestDrawable(PackageManager pm, AppInfo info) {
        try {
            return pm.getActivityIcon(info.componentName);
        } catch (Throwable ignored) {
        }
        try {
            return pm.getApplicationIcon(info.packageName);
        } catch (Throwable ignored) {
        }
        try {
            return appContext.getPackageManager().getDefaultActivityIcon();
        } catch (Throwable ignored) {
            return null;
        }
    }

    private Bitmap renderDrawable(Drawable raw, String seedKey, int themeId, int sizePx,
                                  boolean waterDrops, boolean stripBg, int glassAlphaPct) {
        int px = Math.max(72, Math.min(224, sizePx));
        Bitmap glyph = extractPureGlyph(raw, px, stripBg);
        int dominant = extractDominantColor(glyph, IconTheme.byId(themeId).accentColor);
        long seed = seedKey == null ? 42L : seedKey.hashCode();
        float glassAlpha = Math.max(0.32f, Math.min(1.0f, glassAlphaPct / 100f));

        Bitmap out;
        switch (themeId) {
            case IconTheme.ID_RAINDROP_CUTOUT:
                out = renderRaindropPureCutout(glyph, px, seed, waterDrops, glassAlpha);
                break;
            case IconTheme.ID_EMERALD_MARBLE:
                out = renderMarbleChrome(glyph, px, dominant, getEmeraldTexture(),
                        0xFF0E5238, 0xFF042418, 0xFFCFD8DC, 0xFFFFFFFF, 0xFF607078, seed, waterDrops, false);
                break;
            case IconTheme.ID_ROSEGOLD_MARBLE:
                out = renderMarbleChrome(glyph, px, dominant, getRoseGoldTexture(),
                        0xFF471B2A, 0xFF1F0A12, 0xFFF2C6B6, 0xFFFFEFE8, 0xFF8B5749, seed, waterDrops, true);
                break;
            case IconTheme.ID_CHROME_3D_COIN:
                out = renderChrome3DCoin(glyph, px, dominant, seed);
                break;
            case IconTheme.ID_OBSIDIAN_GLASS:
                out = renderObsidianGlass(glyph, px, dominant, seed, waterDrops, glassAlpha);
                break;
            case IconTheme.ID_AURORA_PRISM:
                out = renderAuroraPrism(glyph, px, dominant, seed, waterDrops, glassAlpha);
                break;
            case IconTheme.ID_NEON_HOLLOW:
                out = renderNeonHollow(glyph, px, dominant, seed);
                break;
            case IconTheme.ID_ORIGINAL_PURE:
                out = renderOriginalPure(glyph, px);
                break;
            case IconTheme.ID_LIQUID_WATERDROP:
            default:
                out = renderLiquidWaterdrop(glyph, px, dominant, seed, waterDrops, glassAlpha);
                break;
        }
        if (glyph != out && !glyph.isRecycled()) {
            glyph.recycle();
        }
        return out;
    }

    /**
     * Strips square opaque backgrounds where possible:
     * 1) For Android 8+ AdaptiveIconDrawable, extracts ONLY the foreground layer if visible!
     * 2) For legacy flat-box icons, performs careful outer border flood-fill removal if uniform.
     */
    private Bitmap extractPureGlyph(Drawable drawable, int px, boolean stripBg) {
        Bitmap bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(bmp);
        if (drawable == null) {
            Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
            p.setColor(0xFF56D8FF);
            c.drawCircle(px / 2f, px / 2f, px * 0.30f, p);
            return bmp;
        }

        boolean usedAdaptiveFg = false;
        if (stripBg && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && drawable instanceof AdaptiveIconDrawable) {
            try {
                Drawable fg = ((AdaptiveIconDrawable) drawable).getForeground();
                if (fg != null) {
                    // Adaptive foregrounds live in a 108dp canvas with safe 66-72dp inner zone
                    int pad = (int) (-px * 0.19f);
                    fg.setBounds(pad, pad, px - pad, px - pad);
                    fg.draw(c);
                    if (hasMeaningfulPixels(bmp)) {
                        usedAdaptiveFg = true;
                    } else {
                        c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
                    }
                }
            } catch (Throwable ignored) {
                c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR);
            }
        }

        if (!usedAdaptiveFg) {
            try {
                drawable.setBounds(0, 0, px, px);
                drawable.draw(c);
            } catch (Throwable ignored) {
            }
            if (stripBg) {
                stripUniformOuterBorder(bmp);
            }
        }
        return trimAndCenter(bmp, px);
    }

    private boolean hasMeaningfulPixels(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int opaque = 0;
        int total = 0;
        for (int y = h / 8; y < h * 7 / 8; y += 4) {
            for (int x = w / 8; x < w * 7 / 8; x += 4) {
                total++;
                if (Color.alpha(bmp.getPixel(x, y)) > 40) opaque++;
            }
        }
        float ratio = total == 0 ? 0f : (float) opaque / total;
        return ratio > 0.04f && ratio < 0.96f;
    }

    /**
     * Flood-fills away solid flat square backgrounds (white or uniform flat color)
     * strictly from outer edges, keeping inner whites (e.g., WhatsApp phone glyph) intact!
     */
    private void stripUniformOuterBorder(Bitmap bmp) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] samples = new int[]{
                bmp.getPixel(2, 2), bmp.getPixel(w - 3, 2),
                bmp.getPixel(2, h - 3), bmp.getPixel(w - 3, h - 3)
        };
        int cornerOpaque = 0;
        for (int s : samples) {
            if (Color.alpha(s) > 220) cornerOpaque++;
        }
        if (cornerOpaque < 4) return; // Already rounded/transparent!

        // Check if corners share a similar solid color
        int ref = samples[0];
        int maxDist = 0;
        for (int s : samples) {
            int d = colorDist(ref, s);
            if (d > maxDist) maxDist = d;
        }
        if (maxDist > 28) return; // Complex gradient background — leave intact, shape-mask later

        int[] px = new int[w * h];
        bmp.getPixels(px, 0, w, 0, 0, w, h);
        boolean[] visited = new boolean[w * h];
        ArrayDeque<Integer> q = new ArrayDeque<>();
        for (int x = 0; x < w; x++) {
            q.add(x);
            q.add((h - 1) * w + x);
        }
        for (int y = 0; y < h; y++) {
            q.add(y * w);
            q.add(y * w + (w - 1));
        }

        int removed = 0;
        int tol = isNearWhite(ref) ? 40 : 30;
        while (!q.isEmpty()) {
            int idx = q.poll();
            if (visited[idx]) continue;
            visited[idx] = true;
            int col = px[idx];
            int a = (col >>> 24) & 0xFF;
            if (a < 20 || colorDist(ref, col) <= tol) {
                px[idx] = 0x00000000;
                removed++;
                int x = idx % w;
                int y = idx / w;
                if (x > 0 && !visited[idx - 1]) q.add(idx - 1);
                if (x < w - 1 && !visited[idx + 1]) q.add(idx + 1);
                if (y > 0 && !visited[idx - w]) q.add(idx - w);
                if (y < h - 1 && !visited[idx + w]) q.add(idx + w);
            }
        }
        // Only apply if we stripped a background border (not the whole icon!)
        float pct = removed / (float) (w * h);
        if (pct > 0.06f && pct < 0.85f) {
            bmp.setPixels(px, 0, w, 0, 0, w, h);
        }
    }

    private Bitmap trimAndCenter(Bitmap src, int outSize) {
        int w = src.getWidth();
        int h = src.getHeight();
        int minX = w, minY = h, maxX = -1, maxY = -1;
        int[] row = new int[w];
        for (int y = 0; y < h; y++) {
            src.getPixels(row, 0, w, 0, y, w, 1);
            for (int x = 0; x < w; x++) {
                if ((row[x] >>> 24) > 24) {
                    if (x < minX) minX = x;
                    if (x > maxX) maxX = x;
                    if (y < minY) minY = y;
                    if (y > maxY) maxY = y;
                }
            }
        }
        if (maxX <= minX || maxY <= minY) return src;
        int bw = maxX - minX + 1;
        int bh = maxY - minY + 1;
        // Avoid scaling tiny specks abnormally
        int side = Math.max(bw, bh);
        Bitmap out = Bitmap.createBitmap(outSize, outSize, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float target = outSize * 0.82f;
        float scale = target / side;
        float dw = bw * scale;
        float dh = bh * scale;
        float left = (outSize - dw) * 0.5f;
        float top = (outSize - dh) * 0.5f;
        Rect srcRect = new Rect(minX, minY, maxX + 1, maxY + 1);
        RectF dstRect = new RectF(left, top, left + dw, top + dh);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        c.drawBitmap(src, srcRect, dstRect, p);
        src.recycle();
        return out;
    }

    private boolean isNearWhite(int c) {
        return Color.red(c) > 225 && Color.green(c) > 225 && Color.blue(c) > 225;
    }

    private int colorDist(int a, int b) {
        int dr = Color.red(a) - Color.red(b);
        int dg = Color.green(a) - Color.green(b);
        int db = Color.blue(a) - Color.blue(b);
        return (int) Math.sqrt(dr * dr + dg * dg + db * db);
    }

    private int extractDominantColor(Bitmap bmp, int fallback) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        long rSum = 0, gSum = 0, bSum = 0;
        int count = 0;
        float[] hsv = new float[3];
        for (int y = h / 6; y < h * 5 / 6; y += 6) {
            for (int x = w / 6; x < w * 5 / 6; x += 6) {
                int c = bmp.getPixel(x, y);
                if (Color.alpha(c) < 160) continue;
                Color.colorToHSV(c, hsv);
                if (hsv[1] > 0.28f && hsv[2] > 0.24f) {
                    rSum += Color.red(c);
                    gSum += Color.green(c);
                    bSum += Color.blue(c);
                    count++;
                }
            }
        }
        if (count == 0) return fallback;
        int avg = Color.rgb((int) (rSum / count), (int) (gSum / count), (int) (bSum / count));
        Color.colorToHSV(avg, hsv);
        hsv[1] = Math.max(0.55f, Math.min(0.95f, hsv[1]));
        hsv[2] = Math.max(0.75f, Math.min(0.98f, hsv[2]));
        return Color.HSVToColor(hsv);
    }

    private int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.max(0, Math.min(255, alpha)) << 24);
    }

    // =========================================================================
    // THEME 1: LIQUID GLASS WATERDROP (Reference Images 1 & 2)
    // =========================================================================
    private Bitmap renderLiquidWaterdrop(Bitmap glyph, int px, int dom, long seed,
                                         boolean drops, float alphaF) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float cx = px * 0.5f;
        float cy = px * 0.5f;
        float r = px * 0.42f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        // Soft outer shadow below glass lens
        p.setShader(new RadialGradient(cx, cy + px * 0.045f, r * 1.12f,
                new int[]{0x44000000, 0x18000000, 0x00000000},
                new float[]{0.6f, 0.85f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy + px * 0.04f, r * 1.12f, p);

        // Translucent crystal glass disc with dominant refraction tint
        int glassA = (int) (alphaF * 78);
        p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                new int[]{withAlpha(0xFFFFFFFF, (int) (glassA * 1.35f)),
                        withAlpha(dom, (int) (glassA * 0.65f)),
                        withAlpha(0xFFD6F3FF, (int) (glassA * 0.55f)),
                        withAlpha(dom, (int) (glassA * 1.05f))},
                new float[]{0f, 0.35f, 0.68f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);

        // Subtle inner caustic rim glow
        p.setShader(new RadialGradient(cx, cy, r,
                new int[]{0x00FFFFFF, 0x0CFFFFFF, withAlpha(0xFFFFFFFF, (int) (alphaF * 115))},
                new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);

        // Crisp app glyph centered cleanly inside the crystal lens
        float gScale = 0.72f;
        float gSz = px * gScale;
        float gOff = (px - gSz) * 0.5f;
        Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        // Subtle shadow behind glyph for floating 3D glass depth
        gp.setColorFilter(new PorterDuffColorFilter(0x36000000, PorterDuff.Mode.SRC_IN));
        c.drawBitmap(glyph, new Rect(0, 0, glyph.getWidth(), glyph.getHeight()),
                new RectF(gOff, gOff + px * 0.028f, gOff + gSz, gOff + gSz + px * 0.028f), gp);
        gp.setColorFilter(null);
        gp.setAlpha(242);
        c.drawBitmap(glyph, new Rect(0, 0, glyph.getWidth(), glyph.getHeight()),
                new RectF(gOff, gOff, gOff + gSz, gOff + gSz), gp);

        // Curved liquid glass specular dome crescent (top-left)
        p.setShader(new LinearGradient(cx, cy - r, cx, cy - r * 0.05f,
                new int[]{withAlpha(0xFFFFFFFF, (int) (alphaF * 195)), 0x10FFFFFF},
                null, Shader.TileMode.CLAMP));
        RectF dome = new RectF(cx - r * 0.76f, cy - r * 0.88f, cx + r * 0.76f, cy - r * 0.05f);
        c.drawOval(dome, p);

        // Double refractive glass rim stroke
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.8f, px * 0.024f));
        p.setShader(new SweepGradient(cx, cy,
                new int[]{0xE6FFFFFF, 0x38C6ECFF, withAlpha(dom, 180), 0xB8FFFFFF, 0x30FFFFFF, 0xE6FFFFFF}, null));
        c.drawCircle(cx, cy, r - px * 0.012f, p);

        // Thin bright bottom bounce arc
        p.setShader(null);
        p.setStrokeWidth(Math.max(1.2f, px * 0.013f));
        p.setColor(0xA6FFFFFF);
        c.drawArc(new RectF(cx - r * 0.88f, cy - r * 0.88f, cx + r * 0.88f, cy + r * 0.88f),
                32, 110, false, p);

        // Sparkling realistic water droplets on glass surface & edge
        if (drops) {
            drawWaterDroplets(c, cx, cy, r, px, seed, 7, false);
        }
        return out;
    }

    // =========================================================================
    // THEME 2: RAINDROP PURE CUTOUT (Reference Image 2 — ZERO frame/box!)
    // =========================================================================
    private Bitmap renderRaindropPureCutout(Bitmap glyph, int px, long seed,
                                            boolean drops, float alphaF) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float gSz = px * 0.86f;
        float off = (px - gSz) * 0.5f;
        Rect srcR = new Rect(0, 0, glyph.getWidth(), glyph.getHeight());
        RectF dstR = new RectF(off, off, off + gSz, off + gSz);

        // Soft floating drop shadow directly under raw silhouette
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        sp.setColorFilter(new PorterDuffColorFilter(0x52000000, PorterDuff.Mode.SRC_IN));
        c.drawBitmap(glyph, srcR, new RectF(off, off + px * 0.036f, off + gSz, off + gSz + px * 0.036f), sp);

        // Draw glyph itself inside a temporary layer so glossy liquid highlight clips strictly to glyph alpha!
        Bitmap layer = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas lc = new Canvas(layer);
        Paint gp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        lc.drawBitmap(glyph, srcR, dstR, gp);

        // Liquid glass sheen clipped inside glyph silhouette via SRC_ATOP
        Paint shine = new Paint(Paint.ANTI_ALIAS_FLAG);
        shine.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
        shine.setShader(new LinearGradient(0, off, px * 0.4f, off + gSz * 0.62f,
                new int[]{withAlpha(0xFFFFFFFF, (int) (alphaF * 185)),
                        withAlpha(0xFFFFFFFF, (int) (alphaF * 45)), 0x00FFFFFF},
                new float[]{0f, 0.48f, 1f}, Shader.TileMode.CLAMP));
        lc.drawOval(new RectF(off - px * 0.08f, off - px * 0.06f, off + gSz * 0.96f, off + gSz * 0.55f), shine);

        // Subtle cool bottom rim reflection inside glyph
        shine.setShader(new LinearGradient(0, off + gSz * 0.72f, 0, off + gSz,
                new int[]{0x00FFFFFF, withAlpha(0xFFDDF6FF, (int) (alphaF * 120))},
                null, Shader.TileMode.CLAMP));
        lc.drawRect(dstR, shine);
        shine.setXfermode(null);

        c.drawBitmap(layer, 0, 0, null);
        layer.recycle();

        // Crisp translucent top-left specular crescent bubble floating lightly on icon
        if (drops) {
            drawWaterDroplets(c, px * 0.5f, px * 0.5f, px * 0.34f, px, seed, 5, true);
        }
        return out;
    }

    // =========================================================================
    // THEME 3 & 7: EMERALD MARBLE & ROSE GOLD MARBLE (Reference Image 3)
    // =========================================================================
    private Bitmap renderMarbleChrome(Bitmap glyph, int px, int dom, Bitmap marbleTex,
                                      int fallbackA, int fallbackB,
                                      int bezelMid, int bezelHi, int bezelDark,
                                      long seed, boolean drops, boolean warmBezel) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float cx = px * 0.5f;
        float cy = px * 0.5f;
        float outerR = px * 0.44f;
        float rimW = px * 0.052f;
        float innerR = outerR - rimW * 0.65f;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        // Outer ambient grounding shadow
        p.setShader(new RadialGradient(cx, cy + px * 0.036f, outerR * 1.12f,
                new int[]{0x70000000, 0x28000000, 0x00000000},
                new float[]{0.68f, 0.88f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy + px * 0.032f, outerR * 1.12f, p);

        // Marble gemstone circle fill (uses photorealistic generated marble texture!)
        if (marbleTex != null && !marbleTex.isRecycled()) {
            BitmapShader bs = new BitmapShader(marbleTex, Shader.TileMode.REPEAT, Shader.TileMode.REPEAT);
            Matrix m = new Matrix();
            Random rnd = new Random(seed * 31L + 7L);
            float scale = (innerR * 2.5f) / marbleTex.getWidth();
            m.setScale(scale, scale);
            m.postRotate(rnd.nextInt(360), marbleTex.getWidth() * scale * 0.5f, marbleTex.getHeight() * scale * 0.5f);
            m.postTranslate(-rnd.nextInt(Math.max(1, (int) (px * 0.4f))), -rnd.nextInt(Math.max(1, (int) (px * 0.4f))));
            bs.setLocalMatrix(m);
            p.setShader(bs);
        } else {
            p.setShader(new RadialGradient(cx - innerR * 0.25f, cy - innerR * 0.25f, innerR * 1.3f,
                    fallbackA, fallbackB, Shader.TileMode.CLAMP));
        }
        c.drawCircle(cx, cy, innerR, p);

        // Deep gemstone concave vignette
        p.setShader(new RadialGradient(cx, cy, innerR,
                new int[]{0x08000000, 0x28000000, 0x99000000},
                new float[]{0.0f, 0.65f, 1.0f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, innerR, p);

        // Center glyph styled as raised brushed silver/rose-gold metallic emblem (just like ref image 3!)
        float gSz = px * 0.58f;
        float gOff = (px - gSz) * 0.5f;
        Rect srcR = new Rect(0, 0, glyph.getWidth(), glyph.getHeight());
        RectF dstR = new RectF(gOff, gOff, gOff + gSz, gOff + gSz);

        // Dark etched shadow behind metallic glyph
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        sp.setColorFilter(new PorterDuffColorFilter(0xAA000000, PorterDuff.Mode.SRC_IN));
        c.drawBitmap(glyph, srcR, new RectF(gOff + px * 0.014f, gOff + px * 0.026f,
                gOff + gSz + px * 0.014f, gOff + gSz + px * 0.026f), sp);

        // Slightly keep subtle original color blended with bright brushed chrome metallic luster
        Bitmap metal = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas mc = new Canvas(metal);
        Paint mp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(warmBezel ? 0.35f : 0.25f);
        float[] boost = {
                1.05f, 0f, 0f, 0f, warmBezel ? 62f : 56f,
                0f, 1.05f, 0f, 0f, warmBezel ? 48f : 60f,
                0f, 0f, 1.05f, 0f, warmBezel ? 44f : 62f,
                0f, 0f, 0f, 1.0f, 0f
        };
        cm.postConcat(new ColorMatrix(boost));
        mp.setColorFilter(new ColorMatrixColorFilter(cm));
        mc.drawBitmap(glyph, srcR, dstR, mp);

        // Metallic top-to-bottom specular sheen across glyph
        mp.setColorFilter(null);
        mp.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP));
        mp.setShader(new LinearGradient(0, gOff, 0, gOff + gSz,
                new int[]{warmBezel ? 0xB8FFF0E8 : 0xB8FFFFFF, 0x10FFFFFF, 0x60000000},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        mc.drawRect(dstR, mp);
        mp.setXfermode(null);
        c.drawBitmap(metal, 0, 0, null);
        metal.recycle();

        // High-gloss curved studio window reflection over gemstone dome
        p.setShader(new LinearGradient(cx - innerR * 0.5f, cy - innerR, cx + innerR * 0.2f, cy - innerR * 0.06f,
                new int[]{0xBBFFFFFF, 0x26FFFFFF, 0x00FFFFFF},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - innerR * 0.72f, cy - innerR * 0.90f, cx + innerR * 0.62f, cy - innerR * 0.14f), p);

        // Thick metallic chrome / rose-gold bezel ring
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(rimW);
        p.setShader(new SweepGradient(cx, cy,
                new int[]{bezelHi, bezelDark, bezelMid, bezelHi, bezelDark, bezelMid, bezelHi}, null));
        c.drawCircle(cx, cy, outerR - rimW * 0.5f, p);

        // Inner micro dark hairline separating stone & metal bezel
        p.setShader(null);
        p.setStrokeWidth(Math.max(1f, px * 0.012f));
        p.setColor(0x99000000);
        c.drawCircle(cx, cy, outerR - rimW, p);

        // Razor bright outer specular rim
        p.setStrokeWidth(Math.max(1f, px * 0.01f));
        p.setColor(0xD8FFFFFF);
        c.drawCircle(cx, cy, outerR - px * 0.008f, p);

        if (drops) {
            drawWaterDroplets(c, cx, cy, innerR * 0.92f, px, seed, 3, false);
        }
        return out;
    }

    // =========================================================================
    // THEME 4: 3D METALLIC CHROME COIN (Reference Image 4)
    // =========================================================================
    private Bitmap renderChrome3DCoin(Bitmap glyph, int px, int dom, long seed) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float cx = px * 0.5f;
        float cyTop = px * 0.43f;
        float rx = px * 0.415f;
        float ry = px * 0.355f;
        float extrude = px * 0.125f;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        // Floating shadow under 3D coin
        p.setShader(new RadialGradient(cx + px * 0.02f, cyTop + extrude + px * 0.04f, rx * 1.05f,
                new int[]{0x75000000, 0x22000000, 0x00000000},
                new float[]{0.55f, 0.85f, 1f}, Shader.TileMode.CLAMP));
        c.save();
        c.scale(1f, 0.65f, cx, cyTop + extrude + px * 0.06f);
        c.drawCircle(cx + px * 0.02f, cyTop + extrude + px * 0.06f, rx * 1.02f, p);
        c.restore();

        // Extruded brushed chrome cylinder side (stacked sleek ellipses for true 3D metal thickness)
        int steps = Math.max(8, (int) extrude);
        Shader chromeSide = new LinearGradient(cx - rx, cyTop, cx + rx, cyTop,
                new int[]{0xFF2E3742, 0xFFB8C4D0, 0xFFFFFFFF, 0xFF566370, 0xFF1E2630, 0xFFDDE6EE, 0xFF3A4450},
                new float[]{0f, 0.16f, 0.30f, 0.52f, 0.72f, 0.86f, 1f}, Shader.TileMode.CLAMP);
        p.setShader(chromeSide);
        for (int i = steps; i >= 1; i--) {
            float y = cyTop + i * (extrude / steps);
            c.drawOval(new RectF(cx - rx, y - ry, cx + rx, y + ry), p);
        }

        // Top glossy silver chrome lip
        p.setShader(new LinearGradient(cx - rx, cyTop - ry, cx + rx, cyTop + ry,
                new int[]{0xFFFFFFFF, 0xFF9EAAB6, 0xFFE9F0F6, 0xFF45505C}, null, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - rx, cyTop - ry, cx + rx, cyTop + ry), p);

        // Metallic glossy colored top cap (vibrant metallic blue or icon's dominant hue)
        float capRx = rx * 0.90f;
        float capRy = ry * 0.89f;
        float[] hsv = new float[3];
        Color.colorToHSV(dom, hsv);
        hsv[1] = Math.max(0.70f, Math.min(0.95f, hsv[1]));
        int brightTop = Color.HSVToColor(new float[]{hsv[0], hsv[1] * 0.75f, 0.98f});
        int midFace = Color.HSVToColor(new float[]{hsv[0], hsv[1], 0.78f});
        int deepFace = Color.HSVToColor(new float[]{hsv[0], hsv[1], 0.38f});
        p.setShader(new LinearGradient(cx - capRx, cyTop - capRy, cx + capRx, cyTop + capRy,
                new int[]{brightTop, midFace, deepFace, midFace},
                new float[]{0f, 0.42f, 0.82f, 1f}, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - capRx, cyTop - capRy, cx + capRx, cyTop + capRy), p);

        // Raised 3D extruded metallic glyph inside top cap!
        float gW = px * 0.54f;
        float gH = px * 0.47f;
        float gLeft = cx - gW * 0.5f;
        float gTop = cyTop - gH * 0.5f - px * 0.02f;
        Rect srcR = new Rect(0, 0, glyph.getWidth(), glyph.getHeight());

        Paint extP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        int gDepth = Math.max(3, px / 28);
        for (int i = gDepth; i >= 1; i--) {
            float dy = i * (px * 0.011f);
            extP.setColorFilter(new PorterDuffColorFilter(i == gDepth ? 0x88000000 : 0xFF425161, PorterDuff.Mode.SRC_IN));
            c.drawBitmap(glyph, srcR, new RectF(gLeft, gTop + dy, gLeft + gW, gTop + gH + dy), extP);
        }
        // Top brushed silver glyph face
        Paint faceP = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        ColorMatrix cm = new ColorMatrix();
        cm.setSaturation(0.18f);
        float[] silver = {
                1.1f, 0, 0, 0, 74f,
                0, 1.1f, 0, 0, 78f,
                0, 0, 1.1f, 0, 84f,
                0, 0, 0, 1f, 0
        };
        cm.postConcat(new ColorMatrix(silver));
        faceP.setColorFilter(new ColorMatrixColorFilter(cm));
        c.drawBitmap(glyph, srcR, new RectF(gLeft, gTop, gLeft + gW, gTop + gH), faceP);

        // Diagonal glossy metallic reflection slash across coin top
        p.setShader(new LinearGradient(cx - capRx, cyTop - capRy, cx + capRx * 0.3f, cyTop + capRy * 0.2f,
                new int[]{0x75FFFFFF, 0x10FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - capRx * 0.82f, cyTop - capRy * 0.88f, cx + capRx * 0.72f, cyTop - capRy * 0.06f), p);

        // Crisp chrome bevel outline
        p.setStyle(Paint.Style.STROKE);
        p.setShader(null);
        p.setStrokeWidth(Math.max(1.2f, px * 0.015f));
        p.setColor(0xCCFFFFFF);
        c.drawOval(new RectF(cx - capRx, cyTop - capRy, cx + capRx, cyTop + capRy), p);

        return out;
    }

    // =========================================================================
    // THEME 5: OBSIDIAN SMOKED LIQUID GLASS
    // =========================================================================
    private Bitmap renderObsidianGlass(Bitmap glyph, int px, int dom, long seed,
                                       boolean drops, float alphaF) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float cx = px * 0.5f;
        float cy = px * 0.5f;
        float r = px * 0.42f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        p.setShader(new RadialGradient(cx, cy + px * 0.03f, r * 1.12f,
                new int[]{0x66000000, 0x18000000, 0x00000000},
                new float[]{0.6f, 0.85f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy + px * 0.03f, r * 1.12f, p);

        int a = (int) (alphaF * 150);
        p.setShader(new LinearGradient(cx - r, cy - r, cx + r, cy + r,
                new int[]{withAlpha(0xFF283444, a), withAlpha(0xFF0A0F18, (int) (a * 1.1f)),
                        withAlpha(dom, (int) (a * 0.38f))}, null, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);

        float gSz = px * 0.66f;
        float gOff = (px - gSz) * 0.5f;
        c.drawBitmap(glyph, new Rect(0, 0, glyph.getWidth(), glyph.getHeight()),
                new RectF(gOff, gOff, gOff + gSz, gOff + gSz), p);

        p.setShader(new LinearGradient(cx, cy - r, cx, cy,
                new int[]{0x72FFFFFF, 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - r * 0.72f, cy - r * 0.86f, cx + r * 0.72f, cy - r * 0.08f), p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(1.8f, px * 0.022f));
        p.setShader(new SweepGradient(cx, cy,
                new int[]{0xD0C8F4FF, 0x22FFFFFF, withAlpha(dom, 200), 0x80FFFFFF, 0xD0C8F4FF}, null));
        c.drawCircle(cx, cy, r - px * 0.01f, p);

        if (drops) {
            drawWaterDroplets(c, cx, cy, r, px, seed, 6, false);
        }
        return out;
    }

    // =========================================================================
    // THEME 6: CRYSTAL AURORA PRISM
    // =========================================================================
    private Bitmap renderAuroraPrism(Bitmap glyph, int px, int dom, long seed,
                                     boolean drops, float alphaF) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float cx = px * 0.5f;
        float cy = px * 0.5f;
        float r = px * 0.42f;
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);

        int a = (int) (alphaF * 80);
        p.setShader(new SweepGradient(cx, cy,
                new int[]{withAlpha(0xFF42F0FF, a), withAlpha(0xFF9C6DFF, a),
                        withAlpha(0xFFFF6EB4, a), withAlpha(0xFFFFDF73, a), withAlpha(0xFF42F0FF, a)}, null));
        c.drawCircle(cx, cy, r, p);

        // Clearer refractive core
        p.setShader(new RadialGradient(cx, cy, r * 0.92f,
                new int[]{0x20FFFFFF, 0x05FFFFFF, 0x45FFFFFF},
                new float[]{0f, 0.72f, 1f}, Shader.TileMode.CLAMP));
        c.drawCircle(cx, cy, r, p);

        float gSz = px * 0.68f;
        float gOff = (px - gSz) * 0.5f;
        c.drawBitmap(glyph, new Rect(0, 0, glyph.getWidth(), glyph.getHeight()),
                new RectF(gOff, gOff, gOff + gSz, gOff + gSz), p);

        p.setShader(new LinearGradient(cx, cy - r, cx, cy - r * 0.1f,
                new int[]{0xCCFFFFFF, 0x08FFFFFF}, null, Shader.TileMode.CLAMP));
        c.drawOval(new RectF(cx - r * 0.72f, cy - r * 0.87f, cx + r * 0.72f, cy - r * 0.12f), p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(2f, px * 0.028f));
        p.setShader(new SweepGradient(cx, cy,
                new int[]{0xEE5CF4FF, 0xEEA874FF, 0xEEFF70BF, 0xEEFFE07D, 0xEE5CF4FF}, null));
        c.drawCircle(cx, cy, r - px * 0.014f, p);

        if (drops) {
            drawWaterDroplets(c, cx, cy, r, px, seed, 6, false);
        }
        return out;
    }

    // =========================================================================
    // THEME 8: NEON HOLLOW OUTLINE (Ultra Transparent)
    // =========================================================================
    private Bitmap renderNeonHollow(Bitmap glyph, int px, int dom, long seed) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float cx = px * 0.5f;
        float cy = px * 0.5f;
        float r = px * 0.42f;

        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        // Whisper-light hollow glow ring — wallpaper completely visible inside!
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(Math.max(3f, px * 0.048f));
        p.setColor(withAlpha(dom, 85));
        c.drawCircle(cx, cy, r - px * 0.01f, p);

        p.setStrokeWidth(Math.max(1.8f, px * 0.024f));
        p.setColor(withAlpha(dom, 240));
        c.drawCircle(cx, cy, r - px * 0.01f, p);

        // Luminous tinted silhouette glyph
        float gSz = px * 0.62f;
        float gOff = (px - gSz) * 0.5f;
        Rect srcR = new Rect(0, 0, glyph.getWidth(), glyph.getHeight());
        RectF dstR = new RectF(gOff, gOff, gOff + gSz, gOff + gSz);
        Paint glow = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        glow.setColorFilter(new PorterDuffColorFilter(withAlpha(dom, 255), PorterDuff.Mode.SRC_IN));
        glow.setAlpha(95);
        c.drawBitmap(glyph, srcR, new RectF(gOff - 2, gOff - 2, gOff + gSz + 2, gOff + gSz + 2), glow);
        glow.setAlpha(245);
        c.drawBitmap(glyph, srcR, dstR, glow);
        return out;
    }

    // =========================================================================
    // THEME 9: ORIGINAL PURE (No background box at all!)
    // =========================================================================
    private Bitmap renderOriginalPure(Bitmap glyph, int px) {
        Bitmap out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888);
        Canvas c = new Canvas(out);
        float gSz = px * 0.88f;
        float off = (px - gSz) * 0.5f;
        Rect srcR = new Rect(0, 0, glyph.getWidth(), glyph.getHeight());
        Paint sp = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
        sp.setColorFilter(new PorterDuffColorFilter(0x45000000, PorterDuff.Mode.SRC_IN));
        c.drawBitmap(glyph, srcR, new RectF(off, off + px * 0.03f, off + gSz, off + gSz + px * 0.03f), sp);
        sp.setColorFilter(null);
        c.drawBitmap(glyph, srcR, new RectF(off, off, off + gSz, off + gSz), sp);
        return out;
    }

    // =========================================================================
    // PHOTOREALISTIC PROCEDURAL WATER DROPLETS
    // =========================================================================
    private void drawWaterDroplets(Canvas c, float cx, float cy, float r, int px,
                                   long seed, int count, boolean clusterOnGlyph) {
        Random rnd = new Random(seed * 97L + 13L);
        Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        for (int i = 0; i < count; i++) {
            double angle = rnd.nextDouble() * Math.PI * 2.0;
            float distFactor = clusterOnGlyph ? (0.20f + rnd.nextFloat() * 0.65f) : (0.58f + rnd.nextFloat() * 0.42f);
            float dx = cx + (float) Math.cos(angle) * r * distFactor;
            float dy = cy + (float) Math.sin(angle) * r * distFactor;
            float dr = px * (0.018f + rnd.nextFloat() * 0.026f);

            // Subtle droplet shadow beneath
            p.setShader(null);
            p.setStyle(Paint.Style.FILL);
            p.setColor(0x48000000);
            c.drawCircle(dx + dr * 0.22f, dy + dr * 0.34f, dr * 0.95f, p);

            // Clear translucent refracted droplet sphere
            p.setShader(new RadialGradient(dx - dr * 0.28f, dy - dr * 0.28f, dr * 1.1f,
                    new int[]{0x44FFFFFF, 0x16C8ECFF, 0x80FFFFFF},
                    new float[]{0f, 0.65f, 1f}, Shader.TileMode.CLAMP));
            c.drawCircle(dx, dy, dr, p);

            // Pinpoint mirror specular highlight dot
            p.setShader(null);
            p.setColor(0xF5FFFFFF);
            c.drawCircle(dx - dr * 0.32f, dy - dr * 0.32f, Math.max(1f, dr * 0.30f), p);
        }
    }
}
