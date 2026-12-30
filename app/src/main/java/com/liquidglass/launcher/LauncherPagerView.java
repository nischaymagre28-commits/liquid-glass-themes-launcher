package com.liquidglass.launcher;

import android.content.Context;
import android.view.MotionEvent;
import android.view.VelocityTracker;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.animation.DecelerateInterpolator;
import android.widget.OverScroller;

/**
 * Smooth horizontal home-screen pager with 6 selectable sliding & depth animations.
 * Zero external AndroidX/ViewPager dependencies — works on Android 5.0 - 16 with minimal RAM.
 */
public class LauncherPagerView extends ViewGroup {
    public interface OnPageListener {
        void onPageScrolled(float scrollNorm, int currentPage);
        void onPageSelected(int page);
        void onSwipeUp();
        void onSwipeDown();
        void onDoubleTapEmpty();
        void onLongPressEmpty();
        void onBackgroundTouch(float x, float y);
    }

    private final OverScroller scroller;
    private final int touchSlop;
    private final int minFlingVel;
    private VelocityTracker velocityTracker;

    private int currentPage = 0;
    private int animMode = Prefs.SLIDE_GLASS;
    private OnPageListener listener;

    private float downX, downY, lastX;
    private boolean dragging = false;
    private boolean verticalHandled = false;
    private long lastTapMs = 0L;
    private boolean longPressFired = false;
    private final Runnable longPressRunnable = () -> {
        if (!dragging && !verticalHandled && listener != null) {
            longPressFired = true;
            listener.onLongPressEmpty();
        }
    };

    public LauncherPagerView(Context context) {
        super(context);
        scroller = new OverScroller(context, new DecelerateInterpolator(1.6f));
        ViewConfiguration vc = ViewConfiguration.get(context);
        touchSlop = vc.getScaledTouchSlop();
        minFlingVel = Math.max(250, vc.getScaledMinimumFlingVelocity() * 2);
        setClipChildren(false);
        setClipToPadding(false);
    }

    public void setOnPageListener(OnPageListener l) {
        this.listener = l;
    }

    public void setSlideAnimMode(int mode) {
        this.animMode = mode;
        applyTransforms();
    }

    public int getCurrentPage() {
        return currentPage;
    }

    public int getPageCount() {
        return getChildCount();
    }

    public void snapToPage(int page, boolean animate) {
        int count = getChildCount();
        if (count == 0) return;
        page = Math.max(0, Math.min(count - 1, page));
        currentPage = page;
        int targetX = page * getWidth();
        int dx = targetX - getScrollX();
        if (!scroller.isFinished()) scroller.abortAnimation();
        if (animate && getWidth() > 0) {
            int duration = Math.min(360, Math.max(180, Math.abs(dx) * 320 / Math.max(1, getWidth())));
            scroller.startScroll(getScrollX(), 0, dx, 0, duration);
            postInvalidateOnAnimation();
        } else {
            scrollTo(targetX, 0);
            applyTransforms();
        }
        if (listener != null) listener.onPageSelected(currentPage);
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int w = MeasureSpec.getSize(widthMeasureSpec);
        int h = MeasureSpec.getSize(heightMeasureSpec);
        int cw = MeasureSpec.makeMeasureSpec(w, MeasureSpec.EXACTLY);
        int ch = MeasureSpec.makeMeasureSpec(h, MeasureSpec.EXACTLY);
        for (int i = 0; i < getChildCount(); i++) {
            getChildAt(i).measure(cw, ch);
        }
        setMeasuredDimension(w, h);
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        int w = r - l;
        int h = b - t;
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            child.layout(i * w, 0, (i + 1) * w, h);
        }
        if (currentPage >= getChildCount()) {
            currentPage = Math.max(0, getChildCount() - 1);
        }
        scrollTo(currentPage * w, 0);
        applyTransforms();
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
        velocityTracker.addMovement(ev);

        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = ev.getX();
                downY = ev.getY();
                dragging = false;
                verticalHandled = false;
                longPressFired = false;
                if (!scroller.isFinished()) {
                    scroller.abortAnimation();
                }
                if (listener != null) listener.onBackgroundTouch(ev.getX(), ev.getY());
                postDelayed(longPressRunnable, 520);
                break;

            case MotionEvent.ACTION_MOVE:
                float dx = ev.getX() - downX;
                float dy = ev.getY() - downY;
                if (Math.abs(dx) > touchSlop || Math.abs(dy) > touchSlop) {
                    removeCallbacks(longPressRunnable);
                }
                if (Math.abs(dx) > touchSlop && Math.abs(dx) > Math.abs(dy) * 1.15f) {
                    dragging = true;
                    lastX = ev.getX();
                    return true;
                }
                if (Math.abs(dy) > touchSlop * 2.2f && Math.abs(dy) > Math.abs(dx) * 1.4f) {
                    verticalHandled = true;
                    if (listener != null) {
                        if (dy < 0) listener.onSwipeUp();
                        else listener.onSwipeDown();
                    }
                    return true;
                }
                break;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPressRunnable);
                if (!dragging && !verticalHandled && !longPressFired && ev.getActionMasked() == MotionEvent.ACTION_UP) {
                    long now = System.currentTimeMillis();
                    if (now - lastTapMs < 290 && listener != null) {
                        lastTapMs = 0L;
                        listener.onDoubleTapEmpty();
                    } else {
                        lastTapMs = now;
                    }
                }
                break;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (velocityTracker == null) velocityTracker = VelocityTracker.obtain();
        velocityTracker.addMovement(ev);

        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = ev.getX();
                downY = ev.getY();
                return true;

            case MotionEvent.ACTION_MOVE:
                if (verticalHandled) return true;
                float x = ev.getX();
                float dx = lastX - x;
                lastX = x;
                int maxScroll = Math.max(0, (getChildCount() - 1) * getWidth());
                int next = getScrollX() + Math.round(dx);
                // Elastic rubber-band edge pull
                if (next < 0) {
                    next = Math.round(getScrollX() + dx * 0.30f);
                } else if (next > maxScroll) {
                    next = Math.round(getScrollX() + dx * 0.30f);
                }
                scrollTo(next, 0);
                applyTransforms();
                return true;

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                removeCallbacks(longPressRunnable);
                if (!verticalHandled && getChildCount() > 0 && getWidth() > 0) {
                    velocityTracker.computeCurrentVelocity(1000);
                    float vx = velocityTracker.getXVelocity();
                    int w = getWidth();
                    int target = Math.round(getScrollX() / (float) w);
                    if (Math.abs(vx) > minFlingVel) {
                        target = vx < 0 ? currentPage + 1 : currentPage - 1;
                    }
                    snapToPage(target, true);
                }
                dragging = false;
                if (velocityTracker != null) {
                    velocityTracker.recycle();
                    velocityTracker = null;
                }
                return true;
        }
        return true;
    }

    @Override
    public void computeScroll() {
        if (scroller.computeScrollOffset()) {
            scrollTo(scroller.getCurrX(), scroller.getCurrY());
            applyTransforms();
            postInvalidateOnAnimation();
        }
    }

    private void applyTransforms() {
        int count = getChildCount();
        int w = getWidth();
        if (count == 0 || w <= 0) return;

        int sx = getScrollX();
        float normTotal = count <= 1 ? 0f : (sx / (float) ((count - 1) * w)) - 0.5f;
        if (listener != null) {
            listener.onPageScrolled(normTotal, Math.max(0, Math.min(count - 1, Math.round(sx / (float) w))));
        }

        float camDist = getResources().getDisplayMetrics().density * 1400f;
        for (int i = 0; i < count; i++) {
            View child = getChildAt(i);
            float pos = (i * w - sx) / (float) w; // 0 = centered, -1 = left, +1 = right
            float abs = Math.min(1.5f, Math.abs(pos));
            child.setCameraDistance(camDist);

            switch (animMode) {
                case Prefs.SLIDE_CUBE_3D:
                    child.setPivotX(pos < 0 ? w : 0);
                    child.setPivotY(child.getHeight() * 0.5f);
                    child.setRotationY(Math.max(-55f, Math.min(55f, pos * 42f)));
                    child.setScaleX(1f - abs * 0.08f);
                    child.setScaleY(1f - abs * 0.08f);
                    child.setAlpha(Math.max(0.25f, 1f - abs * 0.65f));
                    child.setTranslationX(0f);
                    break;

                case Prefs.SLIDE_DEPTH_ZOOM:
                    child.setPivotX(w * 0.5f);
                    child.setPivotY(child.getHeight() * 0.5f);
                    child.setRotationY(0f);
                    float zScale = Math.max(0.80f, 1f - abs * 0.16f);
                    child.setScaleX(zScale);
                    child.setScaleY(zScale);
                    child.setAlpha(Math.max(0.18f, 1f - abs * 0.72f));
                    child.setTranslationX(-pos * w * 0.10f);
                    break;

                case Prefs.SLIDE_STACK:
                    child.setPivotX(w * 0.5f);
                    child.setPivotY(child.getHeight() * 0.5f);
                    child.setRotationY(0f);
                    if (pos <= 0f) {
                        float sc = Math.max(0.86f, 1f + pos * 0.12f);
                        child.setScaleX(sc);
                        child.setScaleY(sc);
                        child.setAlpha(Math.max(0.35f, 1f + pos * 0.62f));
                        child.setTranslationX(-pos * w * 0.52f);
                    } else {
                        child.setScaleX(1f);
                        child.setScaleY(1f);
                        child.setAlpha(1f);
                        child.setTranslationX(0f);
                    }
                    break;

                case Prefs.SLIDE_TILT:
                    child.setPivotX(w * 0.5f);
                    child.setPivotY(child.getHeight() * 0.85f);
                    child.setRotation(pos * 10f);
                    child.setRotationY(0f);
                    child.setScaleX(1f - abs * 0.06f);
                    child.setScaleY(1f - abs * 0.06f);
                    child.setAlpha(Math.max(0.25f, 1f - abs * 0.60f));
                    child.setTranslationX(0f);
                    break;

                case Prefs.SLIDE_FLAT:
                    child.setRotation(0f);
                    child.setRotationY(0f);
                    child.setScaleX(1f);
                    child.setScaleY(1f);
                    child.setAlpha(1f);
                    child.setTranslationX(0f);
                    break;

                case Prefs.SLIDE_GLASS:
                default:
                    child.setPivotX(w * 0.5f);
                    child.setPivotY(child.getHeight() * 0.5f);
                    child.setRotation(0f);
                    child.setRotationY(pos * 8f);
                    float gs = Math.max(0.89f, 1f - abs * 0.08f);
                    child.setScaleX(gs);
                    child.setScaleY(gs);
                    child.setAlpha(Math.max(0.25f, 1f - abs * 0.55f));
                    child.setTranslationX(0f);
                    break;
            }
        }
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        removeCallbacks(longPressRunnable);
    }
}
