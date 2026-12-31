package dev.joaopvilela.endercompass.client;

/**
 * Purple portal edges drawn while a teleport channels, ending in a flash.
 * Pure math, no game classes: every screen passes its own rectangle fill.
 */
public final class PortalFx {
    public interface Fill { void fill(int x1, int y1, int x2, int y2, int argb); }

    private static final int[] COLORS = {0x3B0F6E, 0x6A23B5, 0x9B4BEA, 0xC98BFF};
    private static final int STEP = 6;
    private final long born = System.nanoTime();
    private int lastLeft = -1;
    private long lastChange = born;

    /** left/total: channel ticks from the server. Smooths between ticks with the wall clock. */
    public void draw(Fill f, int w, int h, int left, int total) {
        long now = System.nanoTime();
        if (left != lastLeft) { lastLeft = left; lastChange = now; }
        float frac = Math.min(1f, (now - lastChange) / 50_000_000f);
        draw(f, w, h, 1f - (left - frac) / Math.max(1, total), (now - born) / 50_000_000f);
    }

    /** progress: 0 at start, 1 at teleport. time: client ticks plus partial tick. */
    public static void draw(Fill f, int w, int h, float progress, float time) {
        float p = Math.max(0f, Math.min(1f, progress));
        float reach = Math.min(w, h) * (0.07f + 0.17f * p);
        for (int layer = 0; layer < COLORS.length; layer++) {
            float scale = 1f - layer * 0.22f;
            int alpha = (int) ((70 + 110 * p) * (0.55f + 0.45f * scale));
            int argb = (alpha << 24) | COLORS[layer];
            for (int x = 0, i = 0; x < w; x += STEP, i++) {
                int top = depth(reach, scale, time, i, layer);
                int bottom = depth(reach, scale, time, i + 97, layer);
                f.fill(x, 0, Math.min(w, x + STEP), top, argb);
                f.fill(x, h - bottom, Math.min(w, x + STEP), h, argb);
            }
            for (int y = 0, i = 0; y < h; y += STEP, i++) {
                int left = depth(reach, scale, time, i + 211, layer);
                int right = depth(reach, scale, time, i + 331, layer);
                f.fill(0, y, left, Math.min(h, y + STEP), argb);
                f.fill(w - right, y, w, Math.min(h, y + STEP), argb);
            }
        }
        // Sparks drifting from the edges toward the center.
        for (int s = 0; s < 18; s++) {
            float life = ((time * 0.04f + s * 0.137f) % 1f);
            float angle = s * 2.39996f;
            float cx = w / 2f, cy = h / 2f;
            float fromX = cx + (float) Math.cos(angle) * w * 0.55f, fromY = cy + (float) Math.sin(angle) * h * 0.55f;
            int x = (int) (fromX + (cx - fromX) * life * 0.45f), y = (int) (fromY + (cy - fromY) * life * 0.45f);
            int a = (int) ((1f - life) * (120 + 100 * p));
            f.fill(x, y, x + 2, y + 2, (a << 24) | 0xE9D2FF);
        }
        if (p > 0.85f) {
            int a = (int) (Math.min(1f, (p - 0.85f) / 0.15f) * 210);
            f.fill(0, 0, w, h, (a << 24) | 0xEBD6FF);
        }
    }

    private static int depth(float reach, float scale, float time, int i, int layer) {
        double wave = Math.sin(time * 0.22 + i * 0.47 + layer * 1.3) * 0.5 + Math.sin(time * 0.13 - i * 0.21) * 0.5;
        return Math.max(1, (int) (reach * scale * (0.7 + 0.3 * wave)));
    }

    private PortalFx() {}
}
