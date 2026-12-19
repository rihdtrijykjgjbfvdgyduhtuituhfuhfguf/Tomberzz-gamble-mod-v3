package bob.donutprofit;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

/** The Profit of the day box, the win streak box and the tax box. */
final class Hud {
    private Hud() {}

    static final int PROFIT = 0, STREAK = 1, TAX = 2;

    // ---------------------------------------------------------------- text

    private static String profitTitle() {
        boolean paused = !Stats.tracking && Prefs.get().profitShowPaused;
        return paused ? "PROFIT OF THE DAY - PAUSED" : "PROFIT OF THE DAY";
    }

    private static boolean streakInProfit() {
        Prefs c = Prefs.get();
        return c.streakEnabled && !c.streakSeparate;
    }

    static boolean streakSeparate() {
        Prefs c = Prefs.get();
        return c.streakEnabled && c.streakSeparate;
    }

    static boolean taxVisible() {
        Prefs c = Prefs.get();
        return c.taxTrack && c.taxHud;
    }

    private static String taxValue() { return "-$" + Money.fmt(Stats.taxLost); }

    // ---------------------------------------------------------------- sizes and places

    static int[] size(int which, Font f) {
        Prefs c = Prefs.get();
        if (which == PROFIT) {
            int left = c.profitAccent ? 9 : 6;
            int textW = Math.max(Gfx.width(f, profitTitle(), 0.75f), Gfx.width(f, Money.signed(Stats.profit), 1.4f));
            int h = 34;
            if (streakInProfit()) {
                textW = Math.max(textW, Gfx.width(f, "Win streak: " + Stats.streak, 0.95f) + 8);
                h += 13;
            }
            return new int[] { left + textW + 7, h };
        }
        if (which == STREAK) {
            int left = 9;
            int textW = Math.max(Gfx.width(f, "WIN STREAK", 0.75f), Gfx.width(f, Integer.toString(Stats.streak), 1.89f));
            return new int[] { left + textW + 7, 34 };
        }
        int left = 9;
        return new int[] { left + Math.max(Gfx.width(f, "TAX LOST", 0.75f), Gfx.width(f, taxValue(), 1.4f)) + 7, 34 };
    }

    private static float scale(int which) {
        Prefs c = Prefs.get();
        return which == PROFIT ? c.profitScale : which == STREAK ? c.streakScale : c.taxScale;
    }

    private static int autoY(Minecraft mc, int guiH) {
        int y = guiH / 2 + 10;
        try {
            if (mc.level != null) {
                Scoreboard sb = mc.level.getScoreboard();
                Objective obj = sb.getDisplayObjective(DisplaySlot.SIDEBAR);
                if (obj != null) {
                    int lines = Math.min(15, sb.listPlayerScores(obj).size());
                    y = guiH / 2 + lines * 9 / 3 + 14;
                }
            }
        } catch (RuntimeException ignored) {
            // keep the fallback position
        }
        return y;
    }

    /** Position and size in screen pixels: {x, y, w, h}. */
    static int[] rect(int which, Minecraft mc, int gw, int gh) {
        Prefs c = Prefs.get();
        int[] sz = size(which, mc.font);
        int w = (int) Math.ceil(sz[0] * scale(which));
        int h = (int) Math.ceil(sz[1] * scale(which));
        int x, y;
        if (which == PROFIT) {
            if (c.profitAuto) { x = gw - w - 3; y = autoY(mc, gh); }
            else { x = (int) (c.profitX * Math.max(0, gw - w)); y = (int) (c.profitY * Math.max(0, gh - h)); }
        } else if (which == STREAK) {
            if (c.streakAuto) {
                int[] p = rect(PROFIT, mc, gw, gh);
                x = p[0] + p[2] - w; y = p[1] + p[3] + 4;
            } else { x = (int) (c.streakX * Math.max(0, gw - w)); y = (int) (c.streakY * Math.max(0, gh - h)); }
        } else {
            if (c.taxAuto) {
                int[] p = rect(PROFIT, mc, gw, gh);
                int bottom = p[1] + p[3];
                if (streakSeparate()) { int[] s = rect(STREAK, mc, gw, gh); bottom = Math.max(bottom, s[1] + s[3]); }
                x = gw - w - 3; y = bottom + 4;
            } else { x = (int) (c.taxX * Math.max(0, gw - w)); y = (int) (c.taxY * Math.max(0, gh - h)); }
        }
        return new int[] { x, Mth.clamp(y, 0, Math.max(0, gh - h)), w, h };
    }

    static void moveTo(int which, int px, int py, int gw, int gh, int w, int h) {
        Prefs c = Prefs.get();
        float fx = (float) Mth.clamp(px / (double) Math.max(1, gw - w), 0.0, 1.0);
        float fy = (float) Mth.clamp(py / (double) Math.max(1, gh - h), 0.0, 1.0);
        if (which == PROFIT) { c.profitAuto = false; c.profitX = fx; c.profitY = fy; }
        else if (which == STREAK) { c.streakAuto = false; c.streakX = fx; c.streakY = fy; }
        else { c.taxAuto = false; c.taxX = fx; c.taxY = fy; }
    }

    static boolean visible(int which) {
        Prefs c = Prefs.get();
        if (which == PROFIT) return c.profitEnabled;
        if (which == STREAK) return streakSeparate();
        return taxVisible();
    }

    // ---------------------------------------------------------------- render

    static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return;
        if (mc.gui.screen() instanceof HudEditorScreen) return;
        int gw = g.guiWidth(), gh = g.guiHeight();
        for (int i = 0; i < 3; i++) {
            if (visible(i)) drawAt(g, mc.font, i, rect(i, mc, gw, gh));
        }
    }

    static void drawAt(GuiGraphicsExtractor g, Font f, int which, int[] r) {
        float s = scale(which);
        g.pose().pushMatrix();
        g.pose().translate((float) r[0], (float) r[1]);
        g.pose().scale(s, s);
        int[] sz = size(which, f);
        if (which == PROFIT) drawProfit(g, f, sz[0], sz[1]);
        else if (which == STREAK) drawStreakBox(g, f, sz[0], sz[1]);
        else drawTax(g, f, sz[0], sz[1]);
        g.pose().popMatrix();
    }

    private static void frame(GuiGraphicsExtractor g, int w, int h, int bg, int opacity, int accent, boolean bar, boolean border) {
        float op = opacity / 100f;
        if (border) {
            Gfx.rounded(g, 0, 0, w, h, bar ? Gfx.argb(0.55f, accent) : Gfx.argb(0.15f, 0xFFFFFF));
            Gfx.rounded(g, 1, 1, w - 2, h - 2, Gfx.argb(op, bg));
        } else {
            Gfx.rounded(g, 0, 0, w, h, Gfx.argb(op, bg));
        }
        if (bar) g.fill(1, 3, 4, h - 3, 0xFF000000 | accent);
    }

    private static void drawProfit(GuiGraphicsExtractor g, Font f, int w, int h) {
        Prefs c = Prefs.get();
        frame(g, w, h, c.profitBg, c.profitOpacity, c.profitAccentColor, c.profitAccent, c.profitBorder);
        int left = c.profitAccent ? 9 : 6;
        long p = Stats.profit;
        int titleRgb = Stats.tracking ? c.profitTitle : 0xAAAAAA;
        int valueRgb = p > 0 ? c.profitGain : p < 0 ? c.profitLoss : c.profitZero;
        Gfx.text(g, f, profitTitle(), left, 6, 0.75f, titleRgb, 1f, true);
        Gfx.text(g, f, Money.signed(p), left, 16, 1.4f, valueRgb, 1f, true);
        if (streakInProfit()) streakLine(g, f, w / 2, 31, 0.95f);
    }

    private static float pop() {
        return Mth.clamp(1f - (System.currentTimeMillis() - Stats.streakChangedMs) / 450f, 0f, 1f);
    }

    private static void streakLine(GuiGraphicsExtractor g, Font f, int cx, int y, float scale) {
        Prefs c = Prefs.get();
        String label = "Win streak: ";
        String num = Integer.toString(Stats.streak);
        float pop = pop();
        int total = Gfx.width(f, label, scale) + Gfx.width(f, num, scale);
        int x = cx - total / 2;
        Gfx.text(g, f, label, x, y, scale, c.streakLabel, 1f, true);
        int nx = x + Gfx.width(f, label, scale);
        int rgb = Gfx.lerp(c.streakNum, 0xFFFFFF, pop) & 0xFFFFFF;
        Gfx.text(g, f, num, nx, y - (int) (pop * 2f), scale * (1f + 0.35f * pop), rgb, 1f, true);
    }

    private static void drawStreakBox(GuiGraphicsExtractor g, Font f, int w, int h) {
        Prefs c = Prefs.get();
        frame(g, w, h, c.profitBg, c.profitOpacity, c.streakAccent, true, c.profitBorder);
        float pop = pop();
        String title = "WIN STREAK";
        String num = Integer.toString(Stats.streak);
        float ns = 1.4f * (1f + 0.35f * pop);
        Gfx.text(g, f, title, (w - Gfx.width(f, title, 0.75f)) / 2, 6, 0.75f, c.streakLabel, 1f, true);
        int rgb = Gfx.lerp(c.streakNum, 0xFFFFFF, pop) & 0xFFFFFF;
        Gfx.text(g, f, num, (w - Gfx.width(f, num, ns)) / 2, 16 - (int) (pop * 2f), ns, rgb, 1f, true);
    }

    private static void drawTax(GuiGraphicsExtractor g, Font f, int w, int h) {
        Prefs c = Prefs.get();
        int accent = c.taxRainbow ? Gfx.rainbow(System.currentTimeMillis(), 0f) : c.taxAccent;
        frame(g, w, h, c.profitBg, c.profitOpacity, accent, true, c.profitBorder);
        boolean zero = Stats.taxLost == 0L;
        int valueRgb = c.taxRainbow ? Gfx.rainbow(System.currentTimeMillis(), 0.3f) : zero ? 0xFFFFFF : c.taxColor2;
        Gfx.text(g, f, "TAX LOST", 9, 6, 0.75f, 0xAAAAAA, 1f, true);
        Gfx.text(g, f, taxValue(), 9, 16, 1.4f, valueRgb, 1f, true);
    }
}
