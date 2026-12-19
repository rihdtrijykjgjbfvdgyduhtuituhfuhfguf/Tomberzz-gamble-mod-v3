package bob.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Asks before a big /pay goes out. */
final class ConfirmScreen extends BaseScreen {
    private static final int W = 264, H = 150;

    private final String target;
    private final long amount;
    private final String command;
    private final long openedMs = System.currentTimeMillis();
    private boolean soundPlayed = false;
    private int px, py;

    ConfirmScreen(String target, long amount, String command) {
        super("Confirm payment");
        this.target = target;
        this.amount = amount;
        this.command = command;
    }

    private double remaining() {
        double need = Prefs.get().confirmDelay;
        return Math.max(0.0, need - (System.currentTimeMillis() - openedMs) / 1000.0);
    }

    @Override
    protected void init() {
        px = (this.width - W) / 2;
        py = (this.height - H) / 2;
        if (!soundPlayed && Prefs.get().confirmSound) {
            soundPlayed = true;
            Sounds.play(Prefs.get().confirmSoundId);
        }
    }

    private void confirm() {
        if (command != null) Pay2.send(command);
        onClose();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreenAndShow(null);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        clearHits();
        Prefs c = Prefs.get();
        Font f = font();
        long now = System.currentTimeMillis();
        g.fill(0, 0, this.width, this.height, Gfx.argb(0.55f, 0x000000));

        int accent = c.confirmRainbow ? Gfx.rainbow(now, 0f) : c.confirmAccent;
        int bg = c.confirmBg;
        Gfx.glow(g, px, py, W, H, accent, 1f, 6);
        Gfx.rounded(g, px - 1, py - 1, W + 2, H + 2, 0xFF000000 | accent);
        Gfx.vgradient(g, px, py, W, H, Gfx.argb(0.97f, Gfx.lerp(bg, 0xFFFFFF, 0.06f) & 0xFFFFFF), Gfx.argb(0.97f, bg));
        int sx = px + (int) (now % 2200L / 2200f * 304f) - 20;
        int l = Math.max(sx, px), r = Math.min(sx + 14, px + W);
        if (l < r) g.fill(l, py, r, py + H, Gfx.argb(0.05f, 0xFFFFFF));

        String head = "CONFIRM PAYMENT";
        Gfx.text(g, f, head, px + (W - Gfx.width(f, head, 1.2f)) / 2, py + 9, 1.2f, accent, 1f, true);
        int lineW = (int) (236f * Gfx.easeOut((now - openedMs) / 350f));
        g.fill(px + W / 2 - lineW / 2, py + 25, px + W / 2 + lineW / 2, py + 26, Gfx.argb(0.5f, accent));

        // letter tile
        g.fill(px + 14, py + 36, px + 54, py + 76, 0xFF000000 | accent);
        g.fill(px + 16, py + 38, px + 52, py + 74, 0xFF000000 | (Gfx.lerp(bg, accent, 0.25f) & 0xFFFFFF));
        String letter = target.isEmpty() ? "?" : target.substring(0, 1).toUpperCase();
        Gfx.text(g, f, letter, px + 34 - Gfx.width(f, letter, 2.4f) / 2, py + 47, 2.4f, 0xFFFFFF, 1f, true);

        int tx = px + 64;
        int maxW = px + W - 14 - tx;
        long tax = Math.round(amount * (c.confirmTax / 100.0));
        Gfx.text(g, f, "You are paying", tx, py + 33, 0.8f, 0xAAAAAA, 1f, true);
        Gfx.fitText(g, f, target, tx, py + 43, 1.4f, maxW, 0xFFA500, 1f);
        float k = Gfx.easeOut((now - openedMs) / 450f);
        Gfx.fitText(g, f, "$" + Money.fmt(Math.round(amount * (double) k)), tx, py + 58, 1.9f, maxW, 0xFF5555, 1f);

        if (c.confirmShowTax && tax > 0) {
            int y = py + 88;
            String t = "+ $" + Money.fmt(tax) + " tax (" + (c.confirmTax == Math.floor(c.confirmTax) ? Integer.toString((int) c.confirmTax) : Float.toString(c.confirmTax)) + "%)";
            Gfx.text(g, f, t, px + 16, y, 0.9f, 0xAAAAAA, 1f, true);
            String total = "Total cost: $" + Money.fmt(amount + tax);
            Gfx.text(g, f, total, px + W - 16 - Gfx.width(f, total, 1f), y, 1f, 0xFFFFFF, 1f, true);
        }

        button(g, px + 14, py + H - 34, 112, 22, "Cancel", mx, my, 0xE74C3C, false, true, this::onClose);
        boolean ready = remaining() <= 0.0;
        String ok = ready ? "Confirm" : "Confirm (" + (int) Math.ceil(remaining()) + "s)";
        button(g, px + W - 126, py + H - 34, 112, 22, ok, mx, my, 0x2ECC71, true, ready, this::confirm);
    }
}
