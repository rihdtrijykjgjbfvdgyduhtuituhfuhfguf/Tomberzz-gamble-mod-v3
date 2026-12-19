package bob.donutprofit;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** The settings menu: a category list on the left and the options on the right. */
final class SettingsScreen extends BaseScreen {
    private static final int W = 430, H = 246, SIDE = 120, ROW_H = 17, PER_PAGE = 11;

    private enum Cat {
        CHAT("Chat", 0x7CFF3A), FILTER("Chat filter", 0x5AD8FF), PROFIT("Profit box", 0xFFC400),
        STREAK("Win streak", 0xFF8A00), TAX("Tax box", 0xFF6B6B), SELLBUY("Sell & buy", 0x9AE06A),
        POPUP("Popup alert", 0xFF5CD2), EFFECTS("Popup effects", 0xFFE066), SOUND("Sounds", 0x00E5FF),
        CONFIRM("Pay confirm", 0xFF5555);

        final String label;
        final int rgb;
        Cat(String label, int rgb) { this.label = label; this.rgb = rgb; }
    }

    private interface Row {
        void draw(SettingsScreen s, GuiGraphicsExtractor g, int x, int y, int w, int mx, int my);
    }

    private static final int[] PALETTE = {
        0xFFFFFF, 0xAAAAAA, 0xFF4040, 0xFF8A00, 0xFFC400, 0xFFD700,
        0x7CFF3A, 0x2ECC71, 0x00E5FF, 0x5AD8FF, 0xFF5CD2, 0xC084FC
    };
    private static final long[] AMOUNTS = {
        100_000L, 500_000L, 1_000_000L, 5_000_000L, 10_000_000L, 50_000_000L, 100_000_000L, 500_000_000L,
        1_000_000_000L, 2_000_000_000L, 5_000_000_000L, 10_000_000_000L, 50_000_000_000L, 100_000_000_000L, 1_000_000_000_000L
    };

    private static Cat current = Cat.CHAT;
    private static int page = 0;
    private int x0, y0;

    SettingsScreen() {
        super("Donut Profit settings");
    }

    @Override
    protected void init() {
        x0 = (this.width - W) / 2;
        y0 = (this.height - H) / 2;
    }

    @Override
    public void onClose() {
        Prefs.save();
        Minecraft.getInstance().setScreenAndShow(null);
    }

    private void go(Cat c) {
        Prefs.save();
        current = c;
        page = 0;
    }

    // ---------------------------------------------------------------- row builders

    private static Row toggle(String label, BooleanSupplier get, Consumer<Boolean> set) {
        return (s, g, x, y, w, mx, my) -> {
            s.label(g, label, x, y + 4, 0xDDDDDD);
            boolean on = get.getAsBoolean();
            s.button(g, x + w - 40, y, 40, 14, on ? "ON" : "OFF", mx, my, on ? 0x2ECC71 : 0xE74C3C, on, true, () -> {
                set.accept(!get.getAsBoolean());
                Prefs.save();
            });
        };
    }

    private static Row step(String label, DoubleSupplier get, DoubleConsumer set, double step, double min, double max, String fmt) {
        return (s, g, x, y, w, mx, my) -> {
            s.label(g, label, x, y + 4, 0xDDDDDD);
            s.button(g, x + w - 100, y, 14, 14, "-", mx, my, Prefs.get().uiAccent, false, true, () -> {
                set.accept(Math.max(min, Math.round((get.getAsDouble() - step) * 1000) / 1000.0));
                Prefs.save();
            });
            String v = String.format(Locale.ROOT, fmt, get.getAsDouble());
            s.label(g, v, x + w - 84 + (54 - s.font().width(v)) / 2, y + 4, 0xFFFFFF);
            s.button(g, x + w - 26, y, 14, 14, "+", mx, my, Prefs.get().uiAccent, false, true, () -> {
                set.accept(Math.min(max, Math.round((get.getAsDouble() + step) * 1000) / 1000.0));
                Prefs.save();
            });
        };
    }

    private static Row color(String label, IntSupplier get, IntConsumer set) {
        return (s, g, x, y, w, mx, my) -> {
            s.label(g, label, x, y + 3, 0xDDDDDD);
            int sx = x + w - PALETTE.length * 14;
            for (int col : PALETTE) {
                boolean sel = (get.getAsInt() & 0xFFFFFF) == col;
                g.fill(sx - 1, y, sx + 11, y + 12, sel ? 0xFFFFFFFF : 0xFF444B58);
                g.fill(sx, y + 1, sx + 10, y + 11, 0xFF000000 | col);
                s.hit(sx, y, 12, 12, () -> { set.accept(col); Prefs.save(); });
                sx += 14;
            }
        };
    }

    private static Row cycle(String label, String[] keys, String[] names, Supplier<String> get, Consumer<String> set) {
        return (s, g, x, y, w, mx, my) -> {
            s.label(g, label, x, y + 4, 0xDDDDDD);
            int idx = 0;
            for (int i = 0; i < keys.length; i++) if (keys[i].equals(get.get())) idx = i;
            final int cur = idx;
            s.button(g, x + w - 130, y, 14, 14, "<", mx, my, Prefs.get().uiAccent, false, true,
                () -> { set.accept(keys[Math.floorMod(cur - 1, keys.length)]); Prefs.save(); });
            String v = names[cur];
            s.label(g, v, x + w - 114 + (98 - s.font().width(v)) / 2, y + 4, 0xFFFFFF);
            s.button(g, x + w - 14, y, 14, 14, ">", mx, my, Prefs.get().uiAccent, false, true,
                () -> { set.accept(keys[Math.floorMod(cur + 1, keys.length)]); Prefs.save(); });
        };
    }

    private static Row amount(String label, LongSupplier get, LongConsumer set) {
        return (s, g, x, y, w, mx, my) -> {
            s.label(g, label, x, y + 4, 0xDDDDDD);
            long cur = get.getAsLong();
            int idx = 0;
            for (int i = 0; i < AMOUNTS.length; i++) if (AMOUNTS[i] <= cur) idx = i;
            final int at = idx;
            s.button(g, x + w - 100, y, 14, 14, "-", mx, my, Prefs.get().uiAccent, false, true,
                () -> { set.accept(AMOUNTS[cur > AMOUNTS[at] ? at : Math.max(0, at - 1)]); Prefs.save(); });
            String v = "$" + Money.fmt(cur);
            s.label(g, v, x + w - 84 + (54 - s.font().width(v)) / 2, y + 4, 0xFFFFFF);
            s.button(g, x + w - 26, y, 14, 14, "+", mx, my, Prefs.get().uiAccent, false, true,
                () -> { set.accept(AMOUNTS[Math.min(AMOUNTS.length - 1, at + 1)]); Prefs.save(); });
        };
    }

    private static Row action(String label, Runnable run) {
        return (s, g, x, y, w, mx, my) -> s.button(g, x, y, w, 14, label, mx, my, Prefs.get().uiAccent, false, true, run);
    }

    // ---------------------------------------------------------------- the options

    private List<Row> rows(Cat cat) {
        Prefs c = Prefs.get();
        List<Row> r = new ArrayList<>();
        switch (cat) {
            case CHAT -> {
                r.add(toggle("Recolor payment messages", () -> c.chatColors, v -> c.chatColors = v));
                r.add(color("Player name", () -> c.nameColor, v -> c.nameColor = v));
                r.add(color("Amount you received", () -> c.receivedColor, v -> c.receivedColor = v));
                r.add(color("Amount you sent", () -> c.sentColor, v -> c.sentColor = v));
                r.add(toggle("Bold names", () -> c.nameBold, v -> c.nameBold = v));
                r.add(toggle("Bold amounts", () -> c.amountBold, v -> c.amountBold = v));
                r.add(toggle("Colour the tax text", () -> c.colorTax, v -> c.colorTax = v));
                r.add(color("Tax text", () -> c.taxColor, v -> c.taxColor = v));
            }
            case FILTER -> {
                r.add(toggle("Hide small payments in chat", () -> c.filterEnabled, v -> c.filterEnabled = v));
                r.add(amount("Hide payments below", () -> c.filterMin, v -> c.filterMin = v));
                r.add(toggle("Apply to payments received", () -> c.filterReceived, v -> c.filterReceived = v));
                r.add(toggle("Apply to payments sent", () -> c.filterSent, v -> c.filterSent = v));
            }
            case PROFIT -> {
                r.add(toggle("Show the profit box", () -> c.profitEnabled, v -> c.profitEnabled = v));
                r.add(toggle("Count tax paid as a cost", () -> c.countTaxInProfit, v -> c.countTaxInProfit = v));
                r.add(toggle("Accent bar", () -> c.profitAccent, v -> c.profitAccent = v));
                r.add(toggle("Border", () -> c.profitBorder, v -> c.profitBorder = v));
                r.add(toggle("Show PAUSED in the title", () -> c.profitShowPaused, v -> c.profitShowPaused = v));
                r.add(step("Size", () -> c.profitScale, v -> c.profitScale = (float) v, 0.1, 0.5, 3.0, "%.1fx"));
                r.add(step("Background opacity", () -> c.profitOpacity, v -> c.profitOpacity = (int) v, 5, 0, 100, "%.0f%%"));
                r.add(toggle("Automatic position", () -> c.profitAuto, v -> c.profitAuto = v));
                r.add(color("Title", () -> c.profitTitle, v -> c.profitTitle = v));
                r.add(color("Gain", () -> c.profitGain, v -> c.profitGain = v));
                r.add(color("Loss", () -> c.profitLoss, v -> c.profitLoss = v));
                r.add(color("Zero", () -> c.profitZero, v -> c.profitZero = v));
                r.add(color("Accent", () -> c.profitAccentColor, v -> c.profitAccentColor = v));
                r.add(action("Edit HUD positions", () -> Minecraft.getInstance().setScreenAndShow(new HudEditorScreen())));
                r.add(action("Reset profit to $0", Stats::reset));
            }
            case STREAK -> {
                r.add(toggle("Show the win streak", () -> c.streakEnabled, v -> c.streakEnabled = v));
                r.add(toggle("Separate box", () -> c.streakSeparate, v -> c.streakSeparate = v));
                r.add(toggle("/win and /lose commands", () -> c.streakCommands, v -> c.streakCommands = v));
                r.add(step("Size (separate box)", () -> c.streakScale, v -> c.streakScale = (float) v, 0.1, 0.5, 3.0, "%.1fx"));
                r.add(toggle("Automatic position", () -> c.streakAuto, v -> c.streakAuto = v));
                r.add(color("Label", () -> c.streakLabel, v -> c.streakLabel = v));
                r.add(color("Number", () -> c.streakNum, v -> c.streakNum = v));
                r.add(color("Accent", () -> c.streakAccent, v -> c.streakAccent = v));
                r.add(action("Win +1", Stats::win));
                r.add(action("Reset streak", Stats::lose));
            }
            case TAX -> {
                r.add(toggle("Track tax paid on /pay", () -> c.taxTrack, v -> c.taxTrack = v));
                r.add(toggle("Estimate 2% when not shown", () -> c.taxEstimate, v -> c.taxEstimate = v));
                r.add(toggle("Show the tax box", () -> c.taxHud, v -> c.taxHud = v));
                r.add(toggle("Rainbow colours", () -> c.taxRainbow, v -> c.taxRainbow = v));
                r.add(step("Size", () -> c.taxScale, v -> c.taxScale = (float) v, 0.1, 0.5, 3.0, "%.1fx"));
                r.add(toggle("Automatic position", () -> c.taxAuto, v -> c.taxAuto = v));
                r.add(color("Amount", () -> c.taxColor2, v -> c.taxColor2 = v));
                r.add(color("Accent", () -> c.taxAccent, v -> c.taxAccent = v));
                r.add(action("Reset tax total", Stats::resetTax));
            }
            case SELLBUY -> {
                r.add(toggle("Add /sell income to profit", () -> c.sellCount, v -> c.sellCount = v));
                r.add(cycle("When /sell prints several lines", new String[] { "largest", "last", "sum" },
                    new String[] { "Largest", "Last", "Sum" }, () -> c.sellMode, v -> c.sellMode = v));
                r.add(toggle("Also count sells without /sell", () -> c.sellAnyTime, v -> c.sellAnyTime = v));
                r.add(toggle("Subtract shop purchases", () -> c.buyCount, v -> c.buyCount = v));
            }
            case POPUP -> {
                r.add(toggle("Show popup for big payments", () -> c.popupEnabled, v -> c.popupEnabled = v));
                r.add(amount("Minimum payment", () -> c.popupMin, v -> c.popupMin = v));
                r.add(step("Time on screen", () -> c.popupSeconds, v -> c.popupSeconds = (float) v, 0.5, 1.0, 10.0, "%.1fs"));
                r.add(step("Size", () -> c.popupScale, v -> c.popupScale = (float) v, 0.1, 0.5, 3.0, "%.1fx"));
                r.add(cycle("Entrance", Popup.ANIM_KEYS, Popup.ANIM_NAMES, () -> c.popupAnim, v -> c.popupAnim = v));
                r.add(toggle("Rainbow border", () -> c.popupRainbow, v -> c.popupRainbow = v));
                r.add(toggle("Glow", () -> c.popupGlow, v -> c.popupGlow = v));
                r.add(toggle("Shine sweep", () -> c.popupShine, v -> c.popupShine = v));
                r.add(toggle("Sparkles", () -> c.popupSparkles, v -> c.popupSparkles = v));
                r.add(toggle("Amount counts up", () -> c.popupCountUp, v -> c.popupCountUp = v));
                r.add(toggle("Timer bar", () -> c.popupTimerBar, v -> c.popupTimerBar = v));
                r.add(toggle("NEW RECORD tag", () -> c.popupRecordTag, v -> c.popupRecordTag = v));
                r.add(toggle("Bigger popup for bigger payments", () -> c.popupTiers, v -> c.popupTiers = v));
                r.add(color("Name", () -> c.popupNameColor, v -> c.popupNameColor = v));
                r.add(color("Amount", () -> c.popupAmountColor, v -> c.popupAmountColor = v));
                r.add(color("Border", () -> c.popupBorder, v -> c.popupBorder = v));
                r.add(action("Test popup", () -> Popup.test(5_000_000_000L)));
                r.add(action("Edit HUD positions", () -> Minecraft.getInstance().setScreenAndShow(new HudEditorScreen())));
            }
            case EFFECTS -> {
                r.add(toggle("Screen flash", () -> c.fxFlash, v -> c.fxFlash = v));
                r.add(toggle("Shockwave ring", () -> c.fxShockwave, v -> c.fxShockwave = v));
                r.add(toggle("Confetti", () -> c.fxConfetti, v -> c.fxConfetti = v));
                r.add(toggle("Money rain", () -> c.fxMoneyRain, v -> c.fxMoneyRain = v));
                r.add(action("Test popup", () -> Popup.test(5_000_000_000L)));
            }
            case SOUND -> {
                String[] keys = new String[Sounds.OPTIONS.size()], names = new String[keys.length];
                for (int i = 0; i < keys.length; i++) { keys[i] = Sounds.OPTIONS.get(i).key(); names[i] = Sounds.OPTIONS.get(i).label(); }
                r.add(toggle("Play a sound on popups", () -> c.soundEnabled, v -> c.soundEnabled = v));
                r.add(cycle("Popup sound", keys, names, () -> c.soundId, v -> c.soundId = v));
                r.add(step("Volume", () -> c.soundVolume, v -> c.soundVolume = (int) v, 10, 0, 100, "%.0f%%"));
                r.add(step("Pitch", () -> c.soundPitch, v -> c.soundPitch = (float) v, 0.1, 0.5, 2.0, "%.1f"));
                r.add(step("Repeats", () -> c.soundRepeat, v -> c.soundRepeat = (int) v, 1, 1, 5, "%.0f"));
                r.add(toggle("Play a sound on pay confirm", () -> c.confirmSound, v -> c.confirmSound = v));
                r.add(cycle("Confirm sound", keys, names, () -> c.confirmSoundId, v -> c.confirmSoundId = v));
                r.add(action("Preview popup sound", Sounds::playPopup));
            }
            case CONFIRM -> {
                r.add(toggle("Ask before a big /pay", () -> c.confirmEnabled, v -> c.confirmEnabled = v));
                r.add(amount("Ask from", () -> c.confirmMin, v -> c.confirmMin = v));
                r.add(step("Wait before Confirm works", () -> c.confirmDelay, v -> c.confirmDelay = (float) v, 0.5, 0.0, 5.0, "%.1fs"));
                r.add(toggle("Show the tax", () -> c.confirmShowTax, v -> c.confirmShowTax = v));
                r.add(step("Tax percent", () -> c.confirmTax, v -> c.confirmTax = (float) v, 0.5, 0.0, 20.0, "%.1f%%"));
                r.add(toggle("Rainbow border", () -> c.confirmRainbow, v -> c.confirmRainbow = v));
                r.add(color("Border colour", () -> c.confirmAccent, v -> c.confirmAccent = v));
                r.add(action("Preview the screen", () -> Minecraft.getInstance().setScreenAndShow(new ConfirmScreen("ExamplePlayer", 2_500_000_000L, null))));
            }
        }
        return r;
    }

    // ---------------------------------------------------------------- render

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        clearHits();
        Prefs c = Prefs.get();
        Font f = font();
        long now = System.currentTimeMillis();
        g.fill(0, 0, this.width, this.height, Gfx.argb(0.55f, 0x000000));

        int accent = c.uiAccent;
        Gfx.glow(g, x0, y0, W, H, accent, 0.8f, 5);
        Gfx.rounded(g, x0 - 1, y0 - 1, W + 2, H + 2, Gfx.argb(0.9f, accent));
        Gfx.vgradient(g, x0, y0, W, H, 0xF21C1838, 0xF20A0814);

        // title with a travelling rainbow
        String title = "DONUT PROFIT";
        int tx = x0 + 12;
        for (int i = 0; i < title.length(); i++) {
            String ch = title.substring(i, i + 1);
            Gfx.text(g, f, ch, tx, y0 + 9, 1.3f, Gfx.rainbow(now, i * 0.06f), 1f, true);
            tx += Gfx.width(f, ch, 1.3f);
        }
        label(g, "Settings - press Esc to close", x0 + 12, y0 + 22, 0x888899);

        // category list
        int cy = y0 + 38;
        for (Cat cat : Cat.values()) {
            boolean sel = cat == current;
            int bg = sel ? Gfx.lerp(0x1E2531, cat.rgb, 0.3f) : 0x161A26;
            g.fill(x0 + 8, cy, x0 + SIDE, cy + 17, 0xFF000000 | bg);
            g.fill(x0 + 8, cy, x0 + 11, cy + 17, 0xFF000000 | cat.rgb);
            label(g, cat.label, x0 + 16, cy + 5, sel ? 0xFFFFFF : 0xBBBBCC);
            final Cat target = cat;
            hit(x0 + 8, cy, SIDE - 8, 17, () -> go(target));
            cy += 19;
        }

        // options
        List<Row> rows = rows(current);
        int pages = Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;
        int cx = x0 + SIDE + 12;
        int cw = W - SIDE - 24;
        g.fill(cx - 4, y0 + 36, cx - 3, y0 + H - 12, Gfx.argb(0.25f, 0xFFFFFF));
        label(g, current.label, cx, y0 + 20, current.rgb);
        int y = y0 + 38;
        for (int i = page * PER_PAGE; i < Math.min(rows.size(), (page + 1) * PER_PAGE); i++) {
            rows.get(i).draw(this, g, cx, y, cw, mx, my);
            y += ROW_H;
        }
        if (pages > 1) {
            int ny = y0 + H - 22;
            button(g, cx, ny, 44, 14, "< Prev", mx, my, accent, false, page > 0, () -> page--);
            String pg = (page + 1) + " / " + pages;
            label(g, pg, cx + cw / 2 - f.width(pg) / 2, ny + 4, 0xAAAAAA);
            button(g, cx + cw - 44, ny, 44, 14, "Next >", mx, my, accent, false, page < pages - 1, () -> page++);
        }
    }
}
