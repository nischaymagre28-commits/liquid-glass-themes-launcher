package com.liquidglass.launcher;

import java.util.Arrays;
import java.util.List;

/**
 * Defines all 9 distinct transparent & 3D icon themes inspired by the reference artwork.
 */
public class IconTheme {
    public static final int ID_LIQUID_WATERDROP = 0;
    public static final int ID_RAINDROP_CUTOUT = 1;
    public static final int ID_EMERALD_MARBLE = 2;
    public static final int ID_CHROME_3D_COIN = 3;
    public static final int ID_OBSIDIAN_GLASS = 4;
    public static final int ID_AURORA_PRISM = 5;
    public static final int ID_ROSEGOLD_MARBLE = 6;
    public static final int ID_NEON_HOLLOW = 7;
    public static final int ID_ORIGINAL_PURE = 8;

    public final int id;
    public final String name;
    public final String tag;
    public final int accentColor;
    public final int secondaryColor;
    public final String recommendedWallpaper;

    public IconTheme(int id, String name, String tag, int accentColor, int secondaryColor, String recommendedWallpaper) {
        this.id = id;
        this.name = name;
        this.tag = tag;
        this.accentColor = accentColor;
        this.secondaryColor = secondaryColor;
        this.recommendedWallpaper = recommendedWallpaper;
    }

    public static final List<IconTheme> ALL = Arrays.asList(
            new IconTheme(ID_LIQUID_WATERDROP, "Liquid Waterdrop", "Clear Glass", 0xFF56D8FF, 0xFF28E09B, "sakura"),
            new IconTheme(ID_RAINDROP_CUTOUT, "Raindrop Pure", "No Frame", 0xFF7BE3FF, 0xFF3FD5FF, "sakura"),
            new IconTheme(ID_EMERALD_MARBLE, "Emerald Marble", "Chrome Rim", 0xFF1CC584, 0xFF0A4733, "emerald"),
            new IconTheme(ID_CHROME_3D_COIN, "3D Chrome Coin", "Metallic Blue", 0xFF1DA4F2, 0xFFCFD8E3, "sapphire"),
            new IconTheme(ID_OBSIDIAN_GLASS, "Obsidian Glass", "Smoked Dark", 0xFF9BE7FF, 0xFF121822, "sapphire"),
            new IconTheme(ID_AURORA_PRISM, "Aurora Prism", "Iridescent", 0xFFE580FF, 0xFF42F0FF, "aurora"),
            new IconTheme(ID_ROSEGOLD_MARBLE, "Rose Marble", "Luxury Gold", 0xFFE8B4A0, 0xFF3A1A26, "obsidian"),
            new IconTheme(ID_NEON_HOLLOW, "Neon Hollow", "Ultra Clear", 0xFF4DF8FF, 0xFFFF5EC4, "emerald"),
            new IconTheme(ID_ORIGINAL_PURE, "Pure Original", "No Box", 0xFFFFFFFF, 0xFFBDE0FF, "sakura")
    );

    public static IconTheme byId(int id) {
        for (IconTheme t : ALL) {
            if (t.id == id) return t;
        }
        return ALL.get(0);
    }
}
