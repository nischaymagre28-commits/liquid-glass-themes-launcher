package com.liquidglass.launcher;

import android.content.Context;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;

/**
 * Smooth 3D / 4D / 5D parallax sensor controller.
 * Prefers RotationVector -> Accelerometer -> graceful swipe-only fallback so it works
 * on every Android phone regardless of hardware sensors, with zero battery drain on pause.
 */
public class DepthSensorController implements SensorEventListener {
    public interface Listener {
        void onTiltUpdated(float tiltX, float tiltY);
    }

    private final SensorManager sensorManager;
    private final Sensor sensor;
    private final Listener listener;
    private boolean registered = false;

    private float targetX = 0f, targetY = 0f;
    private float smoothX = 0f, smoothY = 0f;
    private float baseX = 0f, baseY = 0f;
    private boolean calibrated = false;
    private long lastEmitNs = 0L;

    public DepthSensorController(Context ctx, Listener listener) {
        this.listener = listener;
        SensorManager sm = null;
        Sensor s = null;
        try {
            sm = (SensorManager) ctx.getSystemService(Context.SENSOR_SERVICE);
            if (sm != null) {
                s = sm.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR);
                if (s == null) s = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
                if (s == null) s = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
            }
        } catch (Throwable ignored) {
        }
        this.sensorManager = sm;
        this.sensor = s;
    }

    public boolean hasSensor() {
        return sensor != null;
    }

    public void start() {
        if (sensorManager == null || sensor == null || registered) return;
        try {
            registered = sensorManager.registerListener(this, sensor, SensorManager.SENSOR_DELAY_GAME);
        } catch (Throwable ignored) {
        }
    }

    public void stop() {
        if (sensorManager != null && registered) {
            try {
                sensorManager.unregisterListener(this);
            } catch (Throwable ignored) {
            }
            registered = false;
        }
    }

    public void recalibrate() {
        calibrated = false;
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event == null || event.values == null || event.values.length < 2) return;
        float rx, ry;
        int type = event.sensor.getType();
        if (type == Sensor.TYPE_GAME_ROTATION_VECTOR || type == Sensor.TYPE_ROTATION_VECTOR) {
            rx = event.values[1];
            ry = event.values[0];
        } else {
            rx = -event.values[0] / 9.8f;
            ry = (event.values[1] - 4.8f) / 9.8f;
        }

        if (!calibrated) {
            baseX = rx;
            baseY = ry;
            calibrated = true;
        } else {
            // Very slow drift recentering so natural hand posture stays centered
            baseX += (rx - baseX) * 0.0025f;
            baseY += (ry - baseY) * 0.0025f;
        }

        targetX = clamp((rx - baseX) * 2.6f, -1f, 1f);
        targetY = clamp((ry - baseY) * 2.6f, -1f, 1f);

        smoothX += (targetX - smoothX) * 0.14f;
        smoothY += (targetY - smoothY) * 0.14f;

        long now = System.nanoTime();
        if (now - lastEmitNs >= 14_000_000L) { // ~60fps cap saves CPU/battery
            lastEmitNs = now;
            if (listener != null) {
                listener.onTiltUpdated(smoothX, smoothY);
            }
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
