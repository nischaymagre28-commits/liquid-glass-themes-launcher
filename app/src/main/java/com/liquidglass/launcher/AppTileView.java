package com.liquidglass.launcher;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Pure transparent backgroundless app icon tile. Zero card, zero box, zero border —
 * only the cutout icon bitmap and crisp subtle shadowed label floating over the wallpaper.
 */
public class AppTileView extends LinearLayout {
    public final AppInfo info;
    private final ImageView iconView;
    private final TextView labelView;

    public AppTileView(Context context, AppInfo info, int iconSizeDp, boolean showLabel) {
        super(context);
        this.info = info;
        setOrientation(VERTICAL);
        setGravity(Gravity.CENTER_HORIZONTAL | Gravity.TOP);
        setBackgroundColor(Color.TRANSPARENT);
        setClipChildren(false);
        setClipToPadding(false);

        float d = context.getResources().getDisplayMetrics().density;
        int padH = Math.round(2 * d);
        int padV = Math.round(4 * d);
        setPadding(padH, padV, padH, padV);

        iconView = new ImageView(context);
        iconView.setBackgroundColor(Color.TRANSPARENT);
        iconView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        int sz = Math.round(iconSizeDp * d);
        LayoutParams iconLp = new LayoutParams(sz, sz);
        addView(iconView, iconLp);

        labelView = new TextView(context);
        labelView.setText(info.label);
        labelView.setTextColor(Color.argb(248, 255, 255, 255));
        labelView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f);
        labelView.setMaxLines(1);
        labelView.setEllipsize(TextUtils.TruncateAt.END);
        labelView.setGravity(Gravity.CENTER);
        labelView.setShadowLayer(4f * d, 0f, 1.3f * d, 0xCC000000);
        labelView.setBackgroundColor(Color.TRANSPARENT);
        LayoutParams lblLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        lblLp.topMargin = Math.round(3 * d);
        addView(labelView, lblLp);
        labelView.setVisibility(showLabel ? VISIBLE : GONE);
    }

    public void setIconBitmap(Bitmap bmp) {
        if (bmp != null && !bmp.isRecycled()) {
            iconView.setImageBitmap(bmp);
        }
    }

    public void updateStyle(int iconSizeDp, boolean showLabel) {
        float d = getResources().getDisplayMetrics().density;
        int sz = Math.round(iconSizeDp * d);
        LayoutParams lp = (LayoutParams) iconView.getLayoutParams();
        if (lp.width != sz || lp.height != sz) {
            lp.width = sz;
            lp.height = sz;
            iconView.setLayoutParams(lp);
        }
        labelView.setVisibility(showLabel ? VISIBLE : GONE);
    }

    public void animatePress(boolean pressed) {
        animate().cancel();
        if (pressed) {
            animate().scaleX(0.88f).scaleY(0.88f).alpha(0.86f)
                    .setDuration(90)
                    .setInterpolator(null)
                    .start();
        } else {
            animate().scaleX(1.0f).scaleY(1.0f).alpha(1.0f)
                    .setDuration(220)
                    .setInterpolator(new OvershootInterpolator(1.6f))
                    .start();
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        int action = event.getActionMasked();
        if (action == MotionEvent.ACTION_DOWN) {
            animatePress(true);
        } else if (action == MotionEvent.ACTION_UP || action == MotionEvent.ACTION_CANCEL) {
            animatePress(false);
        }
        return super.onTouchEvent(event);
    }
}
