package com.liquidglass.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapShader;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.LinearGradient;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.text.format.DateFormat;
import android.view.View;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.Random;

/**
 * Transparent Liquid Glass Clock with real frosted wallpaper blur refraction inside digits,
 * glossy specular highlights, glistening water droplets, live date+battery pill badge,
 * and 3D/4D/5D depth parallax shift — directly inspired by reference image 2!
 */
public class LiquidGlassClockView extends View {
    private int style = Prefs.CLOCK_WATERDROP;
    private boolean use24h = false;
    private boolean showDrops = true;
    private int opacityPct = 86;
    private int scalePct = 100;
    private int blurStrength = 16;

    private int batteryPct = 100;
    private boolean charging = false;
    private Bitmap blurredPatch;

    private float tiltX = 0f, tiltY = 0f;

    private final Paint shadowPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint rimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint shinePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dropPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF pillRect = new RectF();
    private final Matrix shaderMatrix = new Matrix();

    private final SimpleDateFormat time12Fmt = new SimpleDateFormat("hh:mm", Locale.getDefault());
    private final SimpleDateFormat time24Fmt = new SimpleDateFormat("HH:mm", Locale.getDefault());
    private final SimpleDateFormat amPmFmt = new SimpleDateFormat("a", Locale.getDefault());
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("EEE, d MMM", Locale.getDefault());

    public LiquidGlassClockView(Context context) {
        super(context);
        Typeface rounded = Typeface.create("sans-serif-rounded", Typeface.BOLD);
        Typeface bold = rounded != null ? rounded : Typeface.create(Typeface.DEFAULT, Typeface.BOLD);
        shadowPaint.setTypeface(bold);
        shadowPaint.setTextAlign(Paint.Align.CENTER);
        fillPaint.setTypeface(bold);
        fillPaint.setTextAlign(Paint.Align.CENTER);
        rimPaint.setTypeface(bold);
        rimPaint.setTextAlign(Paint.Align.CENTER);
        rimPaint.setStyle(Paint.Style.STROKE);
        shinePaint.setTypeface(bold);
        shinePaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
        textPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void configure(Prefs prefs) {
        this.style = prefs.getClockStyle();
        this.use24h = prefs.isClock24h();
        this.showDrops = prefs.isClockDrops();
        this.opacityPct = prefs.getClockOpacity();
        this.scalePct = prefs.getClockScale();
        this.blurStrength = prefs.getClockBlur();
        setVisibility(style == Prefs.CLOCK_HIDDEN ? GONE : VISIBLE);
        invalidate();
    }

    public void setBlurredWallpaperPatch(Bitmap blurred) {
        this.blurredPatch = blurred;
        invalidate();
    }

    public void setBattery(int pct, boolean charging) {
        this.batteryPct = Math.max(0, Math.min(100, pct));
        this.charging = charging;
        invalidate();
    }

    public void setDepthTilt(float tx, float ty) {
        this.tiltX = tx;
        this.tiltY = ty;
        invalidate();
    }

    public void refreshTime() {
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        float d = getResources().getDisplayMetrics().density;
        float h = (style == Prefs.CLOCK_HIDDEN ? 0f : 128f * d * (scalePct / 100f));
        setMeasuredDimension(w, Math.round(h));
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (style == Prefs.CLOCK_HIDDEN) return;
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) return;

        float d = getResources().getDisplayMetrics().density;
        float s = scalePct / 100f;
        float alpha = opacityPct / 100f;

        Date now = new Date();
        String timeStr = (use24h ? time24Fmt : time12Fmt).format(now);
        String amPm = use24h ? "" : amPmFmt.format(now).toUpperCase(Locale.getDefault());
        String pillStr = dateFmt.format(now) + "  •  " + (charging ? "⚡ " : "") + batteryPct + "%";

        float cx = w * 0.5f + tiltX * 10f * d;
        float cy = h * 0.58f + tiltY * 6f * d;

        float textSize = Math.min(w * 0.215f, 76f * d) * s;
        shadowPaint.setTextSize(textSize);
        fillPaint.setTextSize(textSize);
        rimPaint.setTextSize(textSize);
        shinePaint.setTextSize(textSize);

        // Optional Frosted Glass Pill background behind entire clock for FROST_PILL style
        if (style == Prefs.CLOCK_FROST_PILL) {
            float pw = Math.min(w * 0.80f, 300f * d * s);
            float ph = h * 0.88f;
            RectF box = new RectF(cx - pw * 0.5f, h * 0.06f, cx + pw * 0.5f, h * 0.06f + ph);
            if (blurredPatch != null && !blurredPatch.isRecycled() && blurStrength > 0) {
                BitmapShader bs = new BitmapShader(blurredPatch, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                float sc = Math.max(w / (float) blurredPatch.getWidth(), (h * 4f) / (float) blurredPatch.getHeight());
                shaderMatrix.setScale(sc, sc);
                shaderMatrix.postTranslate(-tiltX * 14f * d, -tiltY * 8f * d);
                bs.setLocalMatrix(shaderMatrix);
                pillPaint.setShader(bs);
                pillPaint.setAlpha((int) (alpha * 225));
                canvas.drawRoundRect(box, ph * 0.36f, ph * 0.36f, pillPaint);
            }
            pillPaint.setShader(new LinearGradient(box.left, box.top, box.right, box.bottom,
                    new int[]{Color.argb((int) (alpha * 95), 255, 255, 255),
                            Color.argb((int) (alpha * 38), 210, 240, 255)}, null, Shader.TileMode.CLAMP));
            canvas.drawRoundRect(box, ph * 0.36f, ph * 0.36f, pillPaint);
            pillPaint.setStyle(Paint.Style.STROKE);
            pillPaint.setStrokeWidth(1.5f * d);
            pillPaint.setShader(null);
            pillPaint.setColor(Color.argb((int) (alpha * 170), 255, 255, 255));
            canvas.drawRoundRect(box, ph * 0.36f, ph * 0.36f, pillPaint);
            pillPaint.setStyle(Paint.Style.FILL);
        }

        // Depth drop shadow behind clock numerals
        shadowPaint.setShader(null);
        shadowPaint.setColor(Color.argb((int) (alpha * 115), 10, 18, 28));
        canvas.drawText(timeStr, cx + 1.5f * d, cy + 4.2f * d, shadowPaint);

        if (style == Prefs.CLOCK_WATERDROP) {
            // 1. Live frosted blurred wallpaper fill inside digits (true transparent blur refraction!)
            if (blurredPatch != null && !blurredPatch.isRecycled() && blurStrength > 0) {
                BitmapShader bs = new BitmapShader(blurredPatch, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
                float sc = Math.max(w / (float) blurredPatch.getWidth(), (h * 4f) / (float) blurredPatch.getHeight());
                shaderMatrix.setScale(sc, sc);
                shaderMatrix.postTranslate(-tiltX * 16f * d, -tiltY * 10f * d);
                bs.setLocalMatrix(shaderMatrix);
                fillPaint.setShader(bs);
                fillPaint.setAlpha((int) (alpha * 185));
                canvas.drawText(timeStr, cx, cy, fillPaint);
            }
            // 2. Translucent vertical liquid glass gradient
            fillPaint.setShader(new LinearGradient(cx, cy - textSize * 0.85f, cx, cy + textSize * 0.08f,
                    new int[]{Color.argb((int) (alpha * 230), 255, 255, 255),
                            Color.argb((int) (alpha * 125), 215, 238, 255),
                            Color.argb((int) (alpha * 198), 255, 255, 255)},
                    new float[]{0f, 0.52f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawText(timeStr, cx, cy, fillPaint);

            // 3. Outer subtle refraction edge + crisp bright specular glass rim
            rimPaint.setShader(null);
            rimPaint.setStrokeWidth(Math.max(2.6f, 3.6f * d));
            rimPaint.setColor(Color.argb((int) (alpha * 60), 20, 42, 66));
            canvas.drawText(timeStr, cx, cy, rimPaint);

            rimPaint.setStrokeWidth(Math.max(1.5f, 2.2f * d));
            rimPaint.setShader(new LinearGradient(cx - textSize, cy - textSize, cx + textSize, cy,
                    new int[]{Color.argb((int) (alpha * 250), 255, 255, 255),
                            Color.argb((int) (alpha * 145), 180, 232, 255),
                            Color.argb((int) (alpha * 240), 255, 255, 255)}, null, Shader.TileMode.CLAMP));
            canvas.drawText(timeStr, cx, cy, rimPaint);

            // 4. Glossy upper-half specular sheen highlight
            shinePaint.setShader(new LinearGradient(cx, cy - textSize * 0.85f, cx, cy - textSize * 0.25f,
                    new int[]{Color.argb((int) (alpha * 145), 255, 255, 255), 0x00FFFFFF}, null, Shader.TileMode.CLAMP));
            canvas.drawText(timeStr, cx, cy - 0.8f * d, shinePaint);

            // 4. Tiny glistening water droplets clinging to the glass clock digits!
            if (showDrops) {
                float tw = fillPaint.measureText(timeStr);
                Random rnd = new Random(908L);
                for (int i = 0; i < 11; i++) {
                    float dx = cx - tw * 0.44f + rnd.nextFloat() * tw * 0.88f;
                    float dy = cy - textSize * (0.10f + rnd.nextFloat() * 0.58f);
                    float dr = (1.6f + rnd.nextFloat() * 2.6f) * d;
                    dropPaint.setColor(0x55000000);
                    canvas.drawCircle(dx + 0.6f * d, dy + 0.9f * d, dr, dropPaint);
                    dropPaint.setColor(Color.argb((int) (alpha * 190), 220, 248, 255));
                    canvas.drawCircle(dx, dy, dr, dropPaint);
                    dropPaint.setColor(0xF0FFFFFF);
                    canvas.drawCircle(dx - dr * 0.3f, dy - dr * 0.3f, Math.max(0.8f, dr * 0.32f), dropPaint);
                }
            }
        } else if (style == Prefs.CLOCK_CHROME_3D) {
            // Extruded metallic silver 3D chrome clock digits!
            fillPaint.setShader(null);
            for (int i = 5; i >= 1; i--) {
                fillPaint.setColor(i == 5 ? 0x99000000 : Color.rgb(65 + i * 20, 78 + i * 20, 96 + i * 20));
                canvas.drawText(timeStr, cx + i * 0.8f * d, cy + i * 1.1f * d, fillPaint);
            }
            fillPaint.setShader(new LinearGradient(cx, cy - textSize * 0.85f, cx, cy,
                    new int[]{0xFFFFFFFF, 0xFFB8C9DC, 0xFFFFFFFF, 0xFF6B7F94}, null, Shader.TileMode.CLAMP));
            canvas.drawText(timeStr, cx, cy, fillPaint);
            rimPaint.setShader(null);
            rimPaint.setStrokeWidth(1.2f * d);
            rimPaint.setColor(0xEEFFFFFF);
            canvas.drawText(timeStr, cx, cy, rimPaint);
        } else if (style == Prefs.CLOCK_MINIMAL) {
            // Ultra-transparent crisp hollow glass outline
            rimPaint.setShader(null);
            rimPaint.setStrokeWidth(Math.max(1.5f, 2.0f * d));
            rimPaint.setColor(Color.argb((int) (alpha * 235), 255, 255, 255));
            canvas.drawText(timeStr, cx, cy, rimPaint);
            fillPaint.setShader(null);
            fillPaint.setColor(Color.argb((int) (alpha * 48), 255, 255, 255));
            canvas.drawText(timeStr, cx, cy, fillPaint);
        } else {
            // Frosted Pill text
            fillPaint.setShader(new LinearGradient(cx, cy - textSize * 0.8f, cx, cy,
                    new int[]{0xFFFFFFFF, 0xD8E8F8FF}, null, Shader.TileMode.CLAMP));
            fillPaint.setAlpha((int) (alpha * 255));
            canvas.drawText(timeStr, cx, cy, fillPaint);
        }

        // AM / PM badge next to clock
        if (!amPm.isEmpty()) {
            float tw = fillPaint.measureText(timeStr);
            textPaint.setTextSize(13f * d * s);
            textPaint.setTextAlign(Paint.Align.LEFT);
            textPaint.setColor(Color.argb((int) (alpha * 235), 255, 255, 255));
            textPaint.setShadowLayer(4f * d, 0, 1.5f * d, 0x66000000);
            canvas.drawText(amPm, cx + tw * 0.5f + 7f * d, cy - textSize * 0.44f, textPaint);
            textPaint.setTextAlign(Paint.Align.CENTER);
        }

        // Translucent Frosted Date + Live Battery Pill Badge below clock (ref image 2!)
        textPaint.setTextSize(13.5f * d * s);
        float pillW = textPaint.measureText(pillStr) + 32f * d;
        float pillH = 27f * d * s;
        float pillTop = cy + 12f * d;
        pillRect.set(cx - pillW * 0.5f, pillTop, cx + pillW * 0.5f, pillTop + pillH);

        if (blurredPatch != null && !blurredPatch.isRecycled() && blurStrength > 0) {
            BitmapShader bs = new BitmapShader(blurredPatch, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP);
            float sc = Math.max(w / (float) blurredPatch.getWidth(), (h * 4f) / (float) blurredPatch.getHeight());
            shaderMatrix.setScale(sc, sc);
            shaderMatrix.postTranslate(-tiltX * 14f * d, -tiltY * 8f * d);
            bs.setLocalMatrix(shaderMatrix);
            pillPaint.setShader(bs);
            pillPaint.setAlpha((int) (alpha * 210));
            canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, pillPaint);
        }
        pillPaint.setShader(null);
        pillPaint.setColor(Color.argb((int) (alpha * 68), 16, 26, 38));
        canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, pillPaint);
        pillPaint.setStyle(Paint.Style.STROKE);
        pillPaint.setStrokeWidth(1.1f * d);
        pillPaint.setColor(Color.argb((int) (alpha * 165), 255, 255, 255));
        canvas.drawRoundRect(pillRect, pillH * 0.5f, pillH * 0.5f, pillPaint);
        pillPaint.setStyle(Paint.Style.FILL);

        textPaint.setColor(Color.argb(245, 255, 255, 255));
        textPaint.setShadowLayer(3f * d, 0, 1f * d, 0x55000000);
        Paint.FontMetrics fm = textPaint.getFontMetrics();
        float baseline = pillRect.centerY() - (fm.ascent + fm.descent) * 0.5f;
        canvas.drawText(pillStr, cx, baseline, textPaint);
    }
}
