package dev.novaclient;

import java.awt.Color;

record Palette(Color accent, Color secondary) {
    static final Color BG = new Color(12, 14, 22);
    static final Color SURFACE = new Color(20, 23, 34);
    static final Color FIELD = new Color(27, 31, 44);
    static final Color EDGE = new Color(42, 48, 65);
    static final Color TEXT = new Color(235, 239, 249);
    static final Color MUTED = new Color(151, 164, 187);
    static final Color GREEN = new Color(95, 220, 174);
    static Palette of(String name) {
        return switch (name) {
            case "Glacier" -> new Palette(new Color(70, 204, 245), new Color(94, 120, 255));
            case "Ember" -> new Palette(new Color(255, 156, 99), new Color(239, 92, 130));
            case "Mint" -> new Palette(new Color(89, 226, 178), new Color(64, 169, 214));
            default -> new Palette(new Color(167, 130, 255), new Color(102, 181, 255));
        };
    }
    static Color alpha(Color c, int alpha) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha))); }
    static Color mix(Color from, Color to, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color((int)(from.getRed() + (to.getRed() - from.getRed())*t),
                (int)(from.getGreen() + (to.getGreen() - from.getGreen())*t),
                (int)(from.getBlue() + (to.getBlue() - from.getBlue())*t));
    }
}
