package com.liquidglass.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Full-screen Lock Screen Preview showing how the custom wallpaper + Liquid Glass Clock
 * looks cleanly before applying to Lock Screen / Home Screen.
 */
public class LockPreviewOverlay extends FrameLayout {
    public interface Listener {
        void onApplyLockOnly();
        void onApplyBoth();
        void onClose();
    }

    private final ImageView bgView;
    private final LiquidGlassClockView clockView;

    public LockPreviewOverlay(Context ctx, Prefs prefs, Bitmap wallpaperBmp, Bitmap blurredPatch,
                              int batteryPct, boolean charging, Listener listener) {
        super(ctx);
        float d = ctx.getResources().getDisplayMetrics().density;
        setBackgroundColor(0xFF0A0F18);
        setClickable(true);

        bgView = new ImageView(ctx);
        bgView.setScaleType(ImageView.ScaleType.CENTER_CROP);
        if (wallpaperBmp != null && !wallpaperBmp.isRecycled()) {
            bgView.setImageBitmap(wallpaperBmp);
        }
        addView(bgView, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        View topBadge = new TextView(ctx);
        ((TextView) topBadge).setText("LOCK SCREEN PREVIEW");
        ((TextView) topBadge).setTextColor(0xEEFFFFFF);
        ((TextView) topBadge).setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f);
        ((TextView) topBadge).setLetterSpacing(0.14f);
        topBadge.setPadding(Math.round(14 * d), Math.round(6 * d), Math.round(14 * d), Math.round(6 * d));
        GradientDrawable badgeBg = new GradientDrawable();
        badgeBg.setCornerRadius(16 * d);
        badgeBg.setColor(0x45000000);
        badgeBg.setStroke(Math.round(1 * d), 0x55FFFFFF);
        topBadge.setBackground(badgeBg);
        LayoutParams tbLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tbLp.gravity = Gravity.CENTER_HORIZONTAL | Gravity.TOP;
        tbLp.topMargin = Math.round(48 * d);
        addView(topBadge, tbLp);

        clockView = new LiquidGlassClockView(ctx);
        clockView.configure(prefs);
        clockView.setBlurredWallpaperPatch(blurredPatch);
        clockView.setBattery(batteryPct, charging);
        LayoutParams cLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        cLp.gravity = Gravity.TOP;
        cLp.topMargin = Math.round(92 * d);
        addView(clockView, cLp);

        // Bottom frosted action dock
        LinearLayout actions = new LinearLayout(ctx);
        actions.setOrientation(LinearLayout.HORIZONTAL);
        actions.setGravity(Gravity.CENTER);
        actions.setPadding(Math.round(12 * d), Math.round(10 * d), Math.round(12 * d), Math.round(10 * d));
        GradientDrawable dockBg = new GradientDrawable();
        dockBg.setCornerRadius(28 * d);
        dockBg.setColor(0xB8101826);
        dockBg.setStroke(Math.round(1.1f * d), 0x66FFFFFF);
        actions.setBackground(dockBg);

        addBtn(ctx, actions, "Set Lock", 0xFF56D8FF, listener::onApplyLockOnly);
        addBtn(ctx, actions, "Set Both", 0xFF28E09B, listener::onApplyBoth);
        addBtn(ctx, actions, "Close", 0x44FFFFFF, listener::onClose);

        LayoutParams aLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        aLp.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        aLp.bottomMargin = Math.round(44 * d);
        addView(actions, aLp);
    }

    private void addBtn(Context ctx, LinearLayout parent, String label, int bgColor, Runnable onClick) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(bgColor == 0x44FFFFFF ? Color.WHITE : 0xFF061522);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        tv.setPadding(Math.round(16 * d), Math.round(10 * d), Math.round(16 * d), Math.round(10 * d));
        GradientDrawable gd = new GradientDrawable();
        gd.setCornerRadius(20 * d);
        gd.setColor(bgColor);
        tv.setBackground(gd);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        lp.leftMargin = Math.round(5 * d);
        lp.rightMargin = Math.round(5 * d);
        tv.setOnClickListener(v -> onClick.run());
        parent.addView(tv, lp);
    }
}
