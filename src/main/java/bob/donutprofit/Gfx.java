package bob.donutprofit;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** Small drawing helpers shared by every screen and HUD element. */
final class Gfx {
    private Gfx() {}

    static int argb(float alpha, int rgb) {
        return (Mth.clamp((int) (alpha * 255f), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    /** Rectangle with its four corners cut by one pixel. */
    static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x + 1, y, x + w - 1, y + 1, color);
        g.fill(x, y + 1, x + w, y + h - 1, color);
        g.fill(x + 1, y + h - 1, x + w - 1, y + h, color);
    }

    static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    static int lerp(int a, int b, float t) {
        int r = 0;
        for (int sh = 0; sh <= 24; sh += 8) {
            int ca = (a >>> sh) & 0xFF, cb = (b >>> sh) & 0xFF;
            r |= (((int) (ca + (cb - ca) * t)) & 0xFF) << sh;
        }
        return r;
    }

    static void vgradient(GuiGraphicsExtractor g, int x, int y, int w, int h, int top, int bottom) {
        for (int i = 0; i < h; i++) {
            float t = h <= 1 ? 0f : i / (float) (h - 1);
            g.fill(x, y + i, x + w, y + i + 1, lerp(top, bottom, t));
        }
    }

    static int width(Font f, String s, float scale) {
        return (int) Math.ceil(f.width(s) * scale);
    }

    static void text(GuiGraphicsExtractor g, Font f, String s, int x, int y, float scale, int rgb, float alpha, boolean shadow) {
        int a = Mth.clamp((int) (alpha * 255f), 0, 255);
        if (a < 8) return;
        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(scale, scale);
        g.text(f, s, 0, 0, (a << 24) | (rgb & 0xFFFFFF), shadow);
        g.pose().popMatrix();
    }

    static void fitText(GuiGraphicsExtractor g, Font f, String s, int x, int y, float scale, int maxW, int rgb, float alpha) {
        float w = f.width(s) * scale;
        if (w > maxW) scale *= maxW / w;
        text(g, f, s, x, y, scale, rgb, alpha, true);
    }

    static int rainbow(long now, float offset) {
        return Mth.hsvToRgb((now / 6L % 360L / 360f + offset) % 1f, 0.8f, 1f);
    }

    static float easeOut(float t) {
        t = Mth.clamp(t, 0f, 1f);
        return 1f - (1f - t) * (1f - t) * (1f - t);
    }

    static float easeOutBack(float t) {
        t = Mth.clamp(t, 0f, 1f);
        float c1 = 1.70158f, c3 = c1 + 1f;
        return 1f + c3 * (float) Math.pow(t - 1f, 3) + c1 * (float) Math.pow(t - 1f, 2);
    }

    /** Soft glow: stacked translucent frames around a box. */
    static void glow(GuiGraphicsExtractor g, int x, int y, int w, int h, int rgb, float strength, int layers) {
        for (int i = layers; i >= 1; i--) {
            rounded(g, x - i, y - i, w + 2 * i, h + 2 * i, argb(strength * 0.05f * (layers + 1 - i), rgb));
        }
    }
}
