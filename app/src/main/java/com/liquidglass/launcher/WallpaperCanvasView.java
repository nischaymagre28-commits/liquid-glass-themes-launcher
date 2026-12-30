package com.liquidglass.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.RectF;
import android.graphics.Shader;
import android.view.View;

import java.util.Random;

/**
 * Renders the full-screen wallpaper with true multi-plane 3D / 4D / 5D depth effects:
 * - 3D: Smooth gyro/swipe wallpaper parallax plane
 * - 4D: Adds floating translucent glass bokeh orbs moving on distinct Z-planes
 * - 5D: Adds dynamic caustic glass shimmer beam + touch-reactive water ripple waves!
 */
public class WallpaperCanvasView extends View {
    private static class DepthOrb {
        float x, y, r, z, phase, speed;
        int color;
    }

    private static class Ripple {
        float x, y, age, maxR;
    }

    private Bitmap wallpaper;
    private Bitmap blurredTop;
    private final Paint bmpPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
    private final Paint fxPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF dstRect = new RectF();

    private int depthMode = Prefs.DEPTH_4D;
    private float depthStrength = 0.72f;
    private float tiltX = 0f, tiltY = 0f;
    private float scrollNorm = 0f; // -0.5..0.5
    private float animTime = 0f;
    private boolean active = true;

    private DepthOrb[] orbs = new DepthOrb[0];
    private final Ripple[] ripples = new Ripple[4];
    private int ripplePtr = 0;

    public WallpaperCanvasView(Context context) {
        super(context);
        for (int i = 0; i < ripples.length; i++) ripples[i] = new Ripple();
    }

    public void setWallpaperBitmap(Bitmap bmp, Bitmap blurredPatch) {
        this.wallpaper = bmp;
        this.blurredTop = blurredPatch;
        invalidate();
    }

    public Bitmap getBlurredPatch() {
        return blurredTop;
    }

    public void setDepthConfig(int mode, int strengthPct, int orbCount) {
        this.depthMode = mode;
        this.depthStrength = Math.max(0.15f, Math.min(1f, strengthPct / 100f));
        if (orbs.length != orbCount) {
            Random rnd = new Random(2026L);
            orbs = new DepthOrb[orbCount];
            int[] palette = {0x38FFFFFF, 0x2E74E8FF, 0x2856F0B8, 0x2AE8A8FF};
            for (int i = 0; i < orbCount; i++) {
                DepthOrb o = new DepthOrb();
                o.x = rnd.nextFloat();
                o.y = rnd.nextFloat();
                o.z = 0.35f + rnd.nextFloat() * 0.95f;
                o.r = 12f + rnd.nextFloat() * 34f;
                o.phase = rnd.nextFloat() * 6.28f;
                o.speed = 0.25f + rnd.nextFloat() * 0.6f;
                o.color = palette[i % palette.length];
                orbs[i] = o;
            }
        }
        invalidate();
    }

    public void setParallax(float tiltX, float tiltY, float scrollNorm) {
        this.tiltX = tiltX;
        this.tiltY = tiltY;
        this.scrollNorm = scrollNorm;
        if (depthMode != Prefs.DEPTH_OFF) {
            invalidate();
        }
    }

    public void triggerRipple(float x, float y) {
        if (depthMode < Prefs.DEPTH_5D) return;
        Ripple r = ripples[ripplePtr % ripples.length];
        ripplePtr++;
        r.x = x;
        r.y = y;
        r.age = 0.01f;
        r.maxR = Math.min(getWidth(), getHeight()) * 0.48f;
        invalidate();
    }

    public void setRunning(boolean running) {
        this.active = running;
        if (running && depthMode >= Prefs.DEPTH_4D) {
            invalidate();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float effX = depthMode == Prefs.DEPTH_OFF ? 0f : (tiltX * 0.85f + scrollNorm * 0.7f) * depthStrength;
        float effY = depthMode == Prefs.DEPTH_OFF ? 0f : tiltY * depthStrength;
        float density = getResources().getDisplayMetrics().density;

        // 1. Background Wallpaper Plane (edge-to-edge full visibility with subtle depth zoom)
        if (wallpaper != null && !wallpaper.isRecycled()) {
            float zoom = depthMode == Prefs.DEPTH_OFF ? 1.0f : (1.06f + 0.05f * depthStrength);
            float bw = wallpaper.getWidth();
            float bh = wallpaper.getHeight();
            float scale = Math.max((w * zoom) / bw, (h * zoom) / bh);
            float dw = bw * scale;
            float dh = bh * scale;
            float maxShiftX = (dw - w) * 0.48f;
            float maxShiftY = (dh - h) * 0.48f;
            float ox = (w - dw) * 0.5f - effX * maxShiftX;
            float oy = (h - dh) * 0.5f - effY * maxShiftY;
            dstRect.set(ox, oy, ox + dw, oy + dh);
            canvas.drawBitmap(wallpaper, null, dstRect, bmpPaint);
        }

        // Subtle readability scrim at top & bottom (very gentle so wallpaper stays pure!)
        if (wallpaper != null && !wallpaper.isRecycled()) {
            fxPaint.setShader(new LinearGradient(0, 0, 0, h,
                    new int[]{0x22000000, 0x05000000, 0x08000000, 0x36000000},
                    new float[]{0f, 0.25f, 0.72f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, w, h, fxPaint);
        }

        if (depthMode >= Prefs.DEPTH_4D && active) {
            animTime += 0.016f;
        }

        // 2. 4D Multi-Plane Translucent Bokeh / Depth Glass Orbs
        if (depthMode >= Prefs.DEPTH_4D && orbs.length > 0) {
            for (DepthOrb o : orbs) {
                float ox = o.x * w + effX * (32f * density * o.z)
                        + (float) Math.sin(animTime * o.speed + o.phase) * (10f * density);
                float oy = o.y * h + effY * (24f * density * o.z)
                        + (float) Math.cos(animTime * o.speed * 0.8f + o.phase) * (14f * density);
                float rr = o.r * density * (0.85f + 0.2f * o.z);
                int c = o.color;
                int zero = c & 0x00FFFFFF;
                fxPaint.setShader(new RadialGradient(ox - rr * 0.25f, oy - rr * 0.25f, rr,
                        new int[]{c, zero}, null, Shader.TileMode.CLAMP));
                canvas.drawCircle(ox, oy, rr, fxPaint);
            }
        }

        // 3. 5D Caustic Light Beam & Interactive Liquid Glass Ripples
        boolean hasAnim = false;
        if (depthMode >= Prefs.DEPTH_5D) {
            float beamX = w * (0.5f + effX * 0.42f + (float) Math.sin(animTime * 0.4f) * 0.14f);
            float beamY = h * (0.36f + effY * 0.32f);
            fxPaint.setShader(new RadialGradient(beamX, beamY, w * 0.72f,
                    new int[]{0x26C8F4FF, 0x0AFFFFFF, 0x00000000}, null, Shader.TileMode.CLAMP));
            canvas.drawCircle(beamX, beamY, w * 0.72f, fxPaint);

            fxPaint.setShader(null);
            fxPaint.setStyle(Paint.Style.STROKE);
            for (Ripple r : ripples) {
                if (r.age <= 0f) continue;
                r.age += 0.028f;
                if (r.age >= 1f) {
                    r.age = 0f;
                    continue;
                }
                hasAnim = true;
                float eased = 1f - (1f - r.age) * (1f - r.age);
                float rad = r.maxR * eased;
                int alpha = (int) ((1f - r.age) * 140);
                fxPaint.setStrokeWidth(Math.max(2f, (1f - r.age) * 6f * density));
                fxPaint.setColor(Color.argb(alpha, 215, 246, 255));
                canvas.drawCircle(r.x, r.y, rad, fxPaint);
            }
            fxPaint.setStyle(Paint.Style.FILL);
        }

        if (active && (depthMode >= Prefs.DEPTH_4D || hasAnim)) {
            postInvalidateDelayed(depthMode >= Prefs.DEPTH_5D ? 28L : 48L);
        }
    }
}
