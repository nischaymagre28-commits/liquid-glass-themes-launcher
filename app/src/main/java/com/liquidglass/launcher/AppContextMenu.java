package com.liquidglass.launcher;

import android.app.Dialog;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.GradientDrawable;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.Window;
import android.widget.LinearLayout;
import android.widget.TextView;

/**
 * Floating Liquid Glass long-press context menu for any app icon.
 */
public class AppContextMenu {
    public interface Actions {
        void onAppInfo(AppInfo app);
        void onUninstall(AppInfo app);
        void onToggleDock(AppInfo app);
        void onToggleHide(AppInfo app);
    }

    public static void show(Context ctx, AppInfo app, boolean inDock, boolean isHidden, Actions actions) {
        final Dialog dialog = new Dialog(ctx);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        if (dialog.getWindow() != null) {
            dialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        }

        float d = ctx.getResources().getDisplayMetrics().density;
        LinearLayout box = new LinearLayout(ctx);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(Math.round(18 * d), Math.round(16 * d), Math.round(18 * d), Math.round(14 * d));
        GradientDrawable bg = new GradientDrawable();
        bg.setCornerRadius(24 * d);
        bg.setColor(0xE0141E2E);
        bg.setStroke(Math.round(1.2f * d), 0x77FFFFFF);
        box.setBackground(bg);

        TextView title = new TextView(ctx);
        title.setText(app.label);
        title.setTextColor(Color.WHITE);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f);
        title.setGravity(Gravity.CENTER);
        title.setPadding(0, 0, 0, Math.round(10 * d));
        box.addView(title);

        addItem(ctx, box, "App Info", 0xFFFFFFFF, () -> { dialog.dismiss(); actions.onAppInfo(app); });
        addItem(ctx, box, inDock ? "Remove from Dock" : "Pin to Bottom Dock", 0xFF7BE3FF, () -> { dialog.dismiss(); actions.onToggleDock(app); });
        addItem(ctx, box, isHidden ? "Unhide App" : "Hide from Home", 0xFFFFE082, () -> { dialog.dismiss(); actions.onToggleHide(app); });
        addItem(ctx, box, "Uninstall App", 0xFFFF7A85, () -> { dialog.dismiss(); actions.onUninstall(app); });
        addItem(ctx, box, "Close", 0xAAFFFFFF, dialog::dismiss);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(Math.round(256 * d), LinearLayout.LayoutParams.WRAP_CONTENT);
        dialog.setContentView(box, lp);
        dialog.show();
    }

    private static void addItem(Context ctx, LinearLayout parent, String label, int color, Runnable run) {
        float d = ctx.getResources().getDisplayMetrics().density;
        TextView tv = new TextView(ctx);
        tv.setText(label);
        tv.setTextColor(color);
        tv.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f);
        tv.setGravity(Gravity.CENTER);
        tv.setPadding(Math.round(12 * d), Math.round(11 * d), Math.round(12 * d), Math.round(11 * d));
        GradientDrawable itemBg = new GradientDrawable();
        itemBg.setCornerRadius(14 * d);
        itemBg.setColor(0x18FFFFFF);
        tv.setBackground(itemBg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(7 * d);
        tv.setOnClickListener(v -> run.run());
        parent.addView(tv, lp);
    }
}
