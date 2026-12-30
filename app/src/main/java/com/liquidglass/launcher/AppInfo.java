package com.liquidglass.launcher;

import android.content.ComponentName;

/**
 * Lightweight installed application entry. Zero bitmap references held directly
 * here so memory stays ultra-small on 2GB RAM devices.
 */
public class AppInfo {
    public final String label;
    public final String packageName;
    public final String className;
    public final ComponentName componentName;
    public final String componentKey;
    public final String labelLower;

    public AppInfo(String label, String packageName, String className) {
        this.label = label == null || label.isEmpty() ? packageName : label;
        this.packageName = packageName;
        this.className = className;
        this.componentName = new ComponentName(packageName, className);
        this.componentKey = packageName + "/" + className;
        this.labelLower = this.label.toLowerCase();
    }
}
