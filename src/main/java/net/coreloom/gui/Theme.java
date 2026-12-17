package net.coreloom.gui;

public final class Theme {
    public static final int BG = 0xD9141417;
    public static final int CARD = 0xFF1E1E24;
    public static final int CARD_HOVER = 0xFF26262E;
    public static final int TRACK = 0xFF2A2A33;
    public static final int ACCENT = 0xFF3B82F6;
    public static final int ACCENT_DIM = 0x553B82F6;
    public static final int TEXT = 0xFFE6E7EB;
    public static final int TEXT_DIM = 0xFF8B8D98;
    public static final int KNOB = 0xFFF2F3F5;

    private Theme() {
    }

    public static int alpha(int color, int a) {
        return (a << 24) | (color & 0xFFFFFF);
    }

    public static int mix(int from, int to, float t) {
        int a = (int) (((from >>> 24) & 0xFF) + (((to >>> 24) & 0xFF) - ((from >>> 24) & 0xFF)) * t);
        int r = (int) (((from >>> 16) & 0xFF) + (((to >>> 16) & 0xFF) - ((from >>> 16) & 0xFF)) * t);
        int g = (int) (((from >>> 8) & 0xFF) + (((to >>> 8) & 0xFF) - ((from >>> 8) & 0xFF)) * t);
        int b = (int) ((from & 0xFF) + ((to & 0xFF) - (from & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
