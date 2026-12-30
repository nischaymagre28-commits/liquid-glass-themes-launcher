package com.liquidglass.launcher;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.view.inputmethod.InputMethodManager;
import android.widget.BaseAdapter;
import android.widget.EditText;
import android.widget.GridView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

/**
 * Translucent frosted Liquid Glass App Drawer with real-time search,
 * smooth scrolling, subtle entrance animation, and pure cutout icons!
 */
public class AppDrawerView extends LinearLayout {
    public interface Listener {
        void onAppClick(AppInfo app, View anchor);
        void onAppLongClick(AppInfo app, View anchor);
        void onOpenThemes();
        void onClose();
    }

    private final Prefs prefs;
    private final IconCache iconCache;
    private final Listener listener;
    private final EditText searchBox;
    private final GridView gridView;
    private final DrawerAdapter adapter;

    private final List<AppInfo> allApps = new ArrayList<>();
    private final List<AppInfo> filtered = new ArrayList<>();

    public AppDrawerView(Context context, Prefs prefs, IconCache iconCache, Listener listener) {
        super(context);
        this.prefs = prefs;
        this.iconCache = iconCache;
        this.listener = listener;
        setOrientation(VERTICAL);
        float d = context.getResources().getDisplayMetrics().density;

        // Smoked translucent frosted backdrop so wallpaper glows softly through!
        GradientDrawable bg = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{0xC8101824, 0xDC0C1420});
        setBackground(bg);
        setPadding(Math.round(14 * d), Math.round(38 * d), Math.round(14 * d), Math.round(24 * d));
        setClickable(true);

        // Top drag handle bar
        View handle = new View(context);
        GradientDrawable hd = new GradientDrawable();
        hd.setCornerRadius(3 * d);
        hd.setColor(0x66FFFFFF);
        handle.setBackground(hd);
        LayoutParams hLp = new LayoutParams(Math.round(46 * d), Math.round(5 * d));
        hLp.gravity = Gravity.CENTER_HORIZONTAL;
        hLp.bottomMargin = Math.round(14 * d);
        handle.setOnClickListener(v -> listener.onClose());
        addView(handle, hLp);

        // Search + Themes shortcut row
        LinearLayout topRow = new LinearLayout(context);
        topRow.setOrientation(HORIZONTAL);
        topRow.setGravity(Gravity.CENTER_VERTICAL);
        LayoutParams trLp = new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT);
        trLp.bottomMargin = Math.round(14 * d);
        addView(topRow, trLp);

        searchBox = new EditText(context);
        searchBox.setHint(R.string.search_apps_hint);
        searchBox.setHintTextColor(0xAAFFFFFF);
        searchBox.setTextColor(Color.WHITE);
        searchBox.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        searchBox.setSingleLine(true);
        searchBox.setPadding(Math.round(18 * d), Math.round(11 * d), Math.round(16 * d), Math.round(11 * d));
        GradientDrawable sBg = new GradientDrawable();
        sBg.setCornerRadius(26 * d);
        sBg.setColor(0x28FFFFFF);
        sBg.setStroke(Math.round(1 * d), 0x55FFFFFF);
        searchBox.setBackground(sBg);
        LayoutParams sbLp = new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f);
        topRow.addView(searchBox, sbLp);

        TextView themesBtn = new TextView(context);
        themesBtn.setText("Themes");
        themesBtn.setTextColor(Color.WHITE);
        themesBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f);
        themesBtn.setPadding(Math.round(14 * d), Math.round(10 * d), Math.round(14 * d), Math.round(10 * d));
        GradientDrawable tbBg = new GradientDrawable();
        tbBg.setCornerRadius(24 * d);
        tbBg.setColor(0x4038C6FF);
        tbBg.setStroke(Math.round(1 * d), 0x88FFFFFF);
        themesBtn.setBackground(tbBg);
        LayoutParams tbLp = new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT);
        tbLp.leftMargin = Math.round(8 * d);
        themesBtn.setOnClickListener(v -> listener.onOpenThemes());
        topRow.addView(themesBtn, tbLp);

        TextView closeBtn = new TextView(context);
        closeBtn.setText("✕");
        closeBtn.setTextColor(Color.WHITE);
        closeBtn.setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f);
        closeBtn.setGravity(Gravity.CENTER);
        GradientDrawable cbBg = new GradientDrawable();
        cbBg.setShape(GradientDrawable.OVAL);
        cbBg.setColor(0x28FFFFFF);
        cbBg.setStroke(Math.round(1 * d), 0x55FFFFFF);
        closeBtn.setBackground(cbBg);
        LayoutParams cbLp = new LayoutParams(Math.round(40 * d), Math.round(40 * d));
        cbLp.leftMargin = Math.round(8 * d);
        closeBtn.setOnClickListener(v -> listener.onClose());
        topRow.addView(closeBtn, cbLp);

        // App Grid
        gridView = new GridView(context);
        gridView.setNumColumns(prefs.getGridCols());
        gridView.setVerticalSpacing(Math.round(14 * d));
        gridView.setHorizontalSpacing(Math.round(6 * d));
        gridView.setStretchMode(GridView.STRETCH_COLUMN_WIDTH);
        gridView.setFastScrollEnabled(true);
        gridView.setClipToPadding(false);
        gridView.setOverScrollMode(View.OVER_SCROLL_ALWAYS);
        gridView.setSelector(android.R.color.transparent);
        gridView.setPadding(0, Math.round(6 * d), 0, Math.round(48 * d));
        adapter = new DrawerAdapter();
        gridView.setAdapter(adapter);
        gridView.setOnItemClickListener((parent, view, pos, id) -> {
            if (pos >= 0 && pos < filtered.size()) {
                listener.onAppClick(filtered.get(pos), view);
            }
        });
        gridView.setOnItemLongClickListener((parent, view, pos, id) -> {
            if (pos >= 0 && pos < filtered.size()) {
                listener.onAppLongClick(filtered.get(pos), view);
                return true;
            }
            return false;
        });
        addView(gridView, new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        searchBox.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s == null ? "" : s.toString());
            }
            @Override public void afterTextChanged(Editable s) {}
        });
    }

    public void setApps(List<AppInfo> apps) {
        allApps.clear();
        allApps.addAll(apps);
        gridView.setNumColumns(prefs.getGridCols());
        filter(searchBox.getText() == null ? "" : searchBox.getText().toString());
    }

    public void refreshIcons() {
        gridView.setNumColumns(prefs.getGridCols());
        adapter.notifyDataSetChanged();
    }

    public void showAnimated() {
        setVisibility(VISIBLE);
        setAlpha(0f);
        setTranslationY(getResources().getDisplayMetrics().density * 72f);
        animate().alpha(1f).translationY(0f)
                .setDuration(230)
                .setInterpolator(new DecelerateInterpolator(1.6f))
                .start();
    }

    public void hideAnimated() {
        try {
            InputMethodManager imm = (InputMethodManager) getContext().getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(searchBox.getWindowToken(), 0);
        } catch (Throwable ignored) {}
        searchBox.setText("");
        animate().alpha(0f)
                .translationY(getResources().getDisplayMetrics().density * 56f)
                .setDuration(180)
                .withEndAction(() -> setVisibility(GONE))
                .start();
    }

    private void filter(String query) {
        String q = query.trim().toLowerCase();
        filtered.clear();
        for (AppInfo app : allApps) {
            if (q.isEmpty() || app.labelLower.contains(q) || app.packageName.toLowerCase().contains(q)) {
                filtered.add(app);
            }
        }
        adapter.notifyDataSetChanged();
    }

    private class DrawerAdapter extends BaseAdapter {
        @Override public int getCount() { return filtered.size(); }
        @Override public Object getItem(int position) { return filtered.get(position); }
        @Override public long getItemId(int position) { return position; }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            AppInfo app = filtered.get(position);
            AppTileView tile;
            if (convertView instanceof AppTileView && ((AppTileView) convertView).info == app) {
                tile = (AppTileView) convertView;
                tile.updateStyle(prefs.getIconSizeDp(), true);
            } else {
                tile = new AppTileView(getContext(), app, prefs.getIconSizeDp(), true);
            }
            final AppTileView target = tile;
            final String key = app.componentKey;
            target.setTag(key);
            iconCache.loadIcon(app, prefs, (loadedKey, bmp) -> {
                if (key.equals(target.getTag())) {
                    target.setIconBitmap(bmp);
                }
            });
            return tile;
        }
    }
}
