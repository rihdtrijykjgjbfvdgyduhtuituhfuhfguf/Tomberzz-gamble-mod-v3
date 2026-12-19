package bob.donutprofit;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Random;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** The alert that pops up when you receive a big payment. */
final class Popup {
    private Popup() {}

    record Alert(String name, long amount, boolean record) {}

    static final String[] ANIM_KEYS = { "pop", "slide", "zoom", "drop", "fade" };
    static final String[] ANIM_NAMES = { "Pop", "Slide down", "Zoom", "Drop", "Fade" };

    private static final Deque<Alert> QUEUE = new ArrayDeque<>();
    private static Alert current;
    private static long startMs;
    private static boolean compact;
    private static final Random RNG = new Random();

    // ---- effect state
    private static final class P { float x, y, vx, vy, size, life, max; int color; boolean glyph; }
    private static final List<P> parts = new ArrayList<>();
    private static long flashStart = -1L, waveStart = -1L;
    private static float flashPower = 0f;
    private static long lastNs = 0L;

    // ---------------------------------------------------------------- entry points

    static void push(String name, long amount) {
        Prefs c = Prefs.get();
        boolean record = c.popupBest > 0 && amount > c.popupBest;
        if (amount > c.popupBest) {
            c.popupBest = amount;
            Prefs.save();
        }
        QUEUE.add(new Alert(name, amount, record));
    }

    static void test(long amount) {
        QUEUE.add(new Alert("ExamplePlayer", amount, false));
    }

    static Alert sample() {
        return new Alert("ExamplePlayer", 5_000_000_000L, false);
    }

    static int tier(long amount) {
        if (!Prefs.get().popupTiers) return 1;
        if (amount >= 1_000_000_000L) return 3;
        if (amount >= 100_000_000L) return 2;
        if (amount >= 1_000_000L) return 1;
        return 0;
    }

    private static float tierScale(long amount) {
        if (!Prefs.get().popupTiers) return 1f;
        return switch (tier(amount)) { case 0 -> 0.92f; case 1 -> 1f; case 2 -> 1.1f; default -> 1.2f; };
    }

    private static long duration() {
        long base = Math.max(500L, (long) (Prefs.get().popupSeconds * 1000f));
        if (compact) return Math.max(600L, base / 2L);
        return QUEUE.isEmpty() ? base : Math.max(900L, (long) (base * 0.6));
    }

    // ---------------------------------------------------------------- layout

    static int[] size(Font f, Alert a, boolean small) {
        String amt = (Prefs.get().popupPlus ? "+$" : "$") + Money.fmt(a.amount());
        int textW = Math.max(Gfx.width(f, a.name(), 1.1f), Gfx.width(f, amt, 1.7f));
        return new int[] { Math.max(180, 46 + textW + 14), small ? 34 : 46 };
    }

    static int[] anchor(int gw, int gh, int w, int h) {
        Prefs c = Prefs.get();
        int x = (int) (c.popupX * Math.max(0, gw - w));
        int y = (int) (c.popupY * Math.max(0, gh - h));
        return new int[] { Mth.clamp(x, 0, Math.max(0, gw - w)), Mth.clamp(y, 0, Math.max(0, gh - h)) };
    }

    // ---------------------------------------------------------------- render

    static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.gui.screen() instanceof HudEditorScreen) return;
        Prefs c = Prefs.get();
        long now = System.currentTimeMillis();
        int gw = g.guiWidth(), gh = g.guiHeight();

        if (current != null && now - startMs >= duration()) current = null;
        boolean started = false;
        if (current == null) {
            Alert next = QUEUE.poll();
            if (next != null) {
                current = next;
                startMs = now;
                compact = !QUEUE.isEmpty();
                started = true;
                if (c.soundEnabled) Sounds.playPopup();
            }
        }

        float dts = lastNs == 0L ? 0.016f : Math.min(0.05f, (System.nanoTime() - lastNs) / 1e9f);
        lastNs = System.nanoTime();
        drawBack(g, gw, gh, now, dts);
        if (current == null) return;

        long t = now - startMs;
        long dur = duration();
        int[] sz = size(mc.font, current, compact);
        float sc = c.popupScale * tierScale(current.amount());
        int wpx = (int) (sz[0] * sc), hpx = (int) (sz[1] * sc);
        int[] pos = anchor(gw, gh, wpx, hpx);
        int accent = c.popupRainbow ? Gfx.rainbow(now, 0f) : c.popupBorder;
        if (started && !compact) trigger(current.amount(), gw, gh, pos[0] + wpx / 2f, pos[1] + hpx / 2f, accent);

        long inMs = 260L, outMs = Math.min(300L, dur / 2L);
        float show = t < inMs ? Gfx.easeOutBack(t / (float) inMs) : 1f;
        float leave = t > dur - outMs ? Mth.clamp((dur - t) / (float) outMs, 0f, 1f) : 1f;
        float s = 1f, dx = 0f, dy = 0f, alpha = Mth.clamp(show, 0f, 1f);
        switch (c.popupAnim) {
            case "slide" -> { dy = -(1f - show) * (pos[1] + hpx + 12); alpha = Mth.clamp(show * 1.6f, 0f, 1f); }
            case "zoom" -> s = 1f + 0.7f * (1f - show);
            case "drop" -> { dy = -(1f - show) * 80f; alpha = Mth.clamp(show * 2f, 0f, 1f); }
            case "fade" -> { }
            default -> s = 0.55f + 0.45f * show;
        }
        alpha *= leave;
        if (leave < 1f) s *= 0.85f + 0.15f * leave;
        if (alpha < 0.02f) return;

        g.pose().pushMatrix();
        g.pose().translate(pos[0] + dx + wpx * (1f - s) / 2f, pos[1] + dy + hpx * (1f - s) / 2f);
        g.pose().scale(sc * s, sc * s);
        drawCard(g, mc.font, current, sz[0], sz[1], compact, t, dur, alpha, accent, now);
        g.pose().popMatrix();
    }

    private static void drawCard(GuiGraphicsExtractor g, Font f, Alert a, int w, int h, boolean small,
                                 long t, long dur, float alpha, int accent, long now) {
        Prefs c = Prefs.get();
        if (c.popupGlow) Gfx.glow(g, 0, 0, w, h, accent, alpha, 6);
        Gfx.rounded(g, -1, -1, w + 2, h + 2, Gfx.argb(alpha, accent));
        int bg = c.popupBg;
        Gfx.vgradient(g, 0, 0, w, h, Gfx.argb(0.97f * alpha, Gfx.lerp(bg, 0xFFFFFF, 0.08f) & 0xFFFFFF), Gfx.argb(0.97f * alpha, bg));

        if (c.popupShine) {
            int sx = (int) ((now % 1800L) / 1800f * (w + 60)) - 30;
            int l = Math.max(sx, 0), r = Math.min(sx + 16, w);
            if (l < r) g.fill(l, 0, r, h, Gfx.argb(0.07f * alpha, 0xFFFFFF));
        }

        // letter tile in place of a skin face
        int tile = small ? 22 : 30;
        int ty = (h - tile) / 2;
        float bounce = Math.max(0f, 1f - t / 500f);
        ty -= (int) (Math.sin(t / 60.0) * 3 * bounce);
        g.fill(8, ty, 8 + tile, ty + tile, Gfx.argb(alpha, accent));
        g.fill(9, ty + 1, 7 + tile, ty + tile - 1, Gfx.argb(alpha, Gfx.lerp(bg, accent, 0.25f) & 0xFFFFFF));
        String letter = a.name().isEmpty() ? "?" : a.name().substring(0, 1).toUpperCase();
        float ls = small ? 1.3f : 1.8f;
        Gfx.text(g, f, letter, 8 + (tile - Gfx.width(f, letter, ls)) / 2, ty + (int) ((tile - 8 * ls) / 2f), ls, 0xFFFFFF, alpha, true);

        int tx = 8 + tile + 8;
        int maxW = w - tx - 8;
        String amt = (c.popupPlus ? "+$" : "$") + Money.fmt(c.popupCountUp ? countUp(a.amount(), t) : a.amount());
        if (small) {
            Gfx.fitText(g, f, a.name(), tx, 6, 0.95f, maxW, c.popupNameColor, alpha);
            Gfx.fitText(g, f, amt, tx, 18, 1.2f, maxW, c.popupAmountColor, alpha);
        } else {
            Gfx.fitText(g, f, a.name(), tx, 7, 1.1f, maxW, c.popupNameColor, alpha);
            Gfx.fitText(g, f, amt, tx, 20, 1.7f, maxW, c.popupAmountColor, alpha);
        }
        if (a.record() && c.popupRecordTag && !small) {
            String tag = "NEW RECORD!";
            int rc = 0xFF4DFF;
            int tw = Gfx.width(f, tag, 0.7f);
            Gfx.text(g, f, tag, w - tw - 6, 3, 0.7f, rc, alpha * (0.6f + 0.4f * (float) Math.sin(now / 120.0)), true);
        }
        if (c.popupTimerBar) {
            float left = Mth.clamp(1f - t / (float) dur, 0f, 1f);
            g.fill(0, h - 2, (int) (w * left), h, Gfx.argb(alpha, c.popupBorder));
        }
        if (c.popupSparkles) sparkles(g, w, h, now, alpha, accent);
    }

    private static long countUp(long amount, long t) {
        float k = Gfx.easeOut(t / 450f);
        return Math.round(amount * (double) k);
    }

    private static void sparkles(GuiGraphicsExtractor g, int w, int h, long now, float alpha, int accent) {
        for (int i = 0; i < 8; i++) {
            long phase = (now + i * 211L) % 1400L;
            float life = phase / 1400f;
            long cycle = (now + i * 211L) / 1400L;
            Random r = new Random(i * 7919L + cycle * 104729L);
            int x = (int) (r.nextFloat() * (w + 16)) - 8;
            int y = (int) (r.nextFloat() * (h + 16)) - 8;
            float a = (float) Math.sin(life * Math.PI) * alpha;
            int col = Gfx.argb(a, 0xFFFFFF);
            int sz = 1 + (int) (a * 2.5f);
            g.fill(x - sz, y, x + sz + 1, y + 1, col);
            g.fill(x, y - sz, x + 1, y + sz + 1, col);
            g.fill(x, y, x + 1, y + 1, Gfx.argb(a, accent));
        }
    }

    // ---------------------------------------------------------------- full-screen effects

    private static void trigger(long amount, int gw, int gh, float cx, float cy, int accent) {
        Prefs c = Prefs.get();
        int tier = Math.max(1, tier(amount));
        if (c.fxFlash) { flashStart = System.currentTimeMillis(); flashPower = 0.2f + 0.08f * tier; }
        if (c.fxShockwave) waveStart = System.currentTimeMillis();
        if (c.fxConfetti) {
            int n = 40 + tier * 25;
            for (int i = 0; i < n; i++) {
                P p = new P();
                p.x = RNG.nextFloat() * gw; p.y = -RNG.nextFloat() * 60f;
                p.vx = (RNG.nextFloat() - 0.5f) * 80f; p.vy = 50f + RNG.nextFloat() * 110f;
                p.size = 2f + RNG.nextFloat() * 3f; p.life = p.max = 4f;
                p.color = Mth.hsvToRgb(RNG.nextFloat(), 0.8f, 1f);
                parts.add(p);
            }
        }
        if (c.fxMoneyRain) {
            int n = 12 + tier * 8;
            for (int i = 0; i < n; i++) {
                P p = new P();
                p.x = RNG.nextFloat() * gw; p.y = -RNG.nextFloat() * 120f;
                p.vx = (RNG.nextFloat() - 0.5f) * 20f; p.vy = 60f + RNG.nextFloat() * 70f;
                p.size = 1f + RNG.nextFloat() * 0.8f; p.life = p.max = 4f;
                p.color = 0x7CFF3A; p.glyph = true;
                parts.add(p);
            }
        }
    }

    private static void drawBack(GuiGraphicsExtractor g, int gw, int gh, long now, float dt) {
        Minecraft mc = Minecraft.getInstance();
        if (flashStart >= 0) {
            float k = 1f - (now - flashStart) / 450f;
            if (k <= 0f) flashStart = -1L;
            else g.fill(0, 0, gw, gh, Gfx.argb(k * flashPower, 0xFFFFFF));
        }
        if (waveStart >= 0 && current != null) {
            float k = (now - waveStart) / 900f;
            if (k >= 1f) waveStart = -1L;
            else {
                int cx = gw / 2, cy = Math.max(30, (int) (gh * Prefs.get().popupY) + 24);
                int r = (int) (k * Math.max(gw, gh) * 0.6f);
                int steps = Math.max(32, r / 2);
                for (int i = 0; i < steps; i++) {
                    double a = i * Math.PI * 2 / steps;
                    int x = cx + (int) (Math.cos(a) * r), y = cy + (int) (Math.sin(a) * r * 0.5);
                    g.fill(x, y, x + 2, y + 2, Gfx.argb(1f - k, 0xFFD700));
                }
            }
        }
        if (parts.isEmpty()) return;
        for (int i = parts.size() - 1; i >= 0; i--) {
            P p = parts.get(i);
            p.vy += 50f * dt;
            p.x += p.vx * dt; p.y += p.vy * dt;
            p.life -= dt;
            if (p.life <= 0f || p.y > gh + 12) { parts.remove(i); continue; }
            float a = Math.min(1f, p.life / p.max * 2f);
            if (p.glyph) Gfx.text(g, mc.font, "$", (int) p.x, (int) p.y, p.size, p.color, a, true);
            else {
                int s = Math.max(1, Math.round(p.size));
                g.fill((int) p.x, (int) p.y, (int) p.x + s, (int) p.y + s, Gfx.argb(a, p.color));
            }
        }
    }
}
