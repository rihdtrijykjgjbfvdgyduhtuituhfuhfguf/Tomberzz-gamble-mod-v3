package bob.donutprofit;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.util.Mth;

/** Drag the HUD boxes and the popup where you want them. */
final class HudEditorScreen extends BaseScreen {
    private static final int POPUP = 3;

    private int drag = -1;
    private double offX, offY;

    HudEditorScreen() {
        super("Edit HUD positions");
    }

    private boolean shown(int which) {
        if (which == POPUP) return true;
        return which == Hud.PROFIT || Hud.visible(which);
    }

    private int[] rect(int which) {
        Minecraft mc = Minecraft.getInstance();
        if (which == POPUP) {
            Popup.Alert a = Popup.sample();
            int[] sz = Popup.size(mc.font, a, false);
            float sc = Prefs.get().popupScale;
            int w = (int) (sz[0] * sc), h = (int) (sz[1] * sc);
            int[] p = Popup.anchor(this.width, this.height, w, h);
            return new int[] { p[0], p[1], w, h };
        }
        return Hud.rect(which, mc, this.width, this.height);
    }

    @Override
    public void onClose() {
        Prefs.save();
        Minecraft.getInstance().setScreenAndShow(new SettingsScreen());
    }

    private void resetAll() {
        Prefs c = Prefs.get();
        c.profitAuto = true;
        c.streakAuto = true;
        c.taxAuto = true;
        c.popupX = 0.5f;
        c.popupY = 0.03f;
        Prefs.save();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        clearHits();
        Font f = font();
        g.fill(0, 0, this.width, this.height, Gfx.argb(0.5f, 0x000000));
        String[] names = { "Profit box", "Win streak", "Tax box", "Popup" };
        for (int i = 0; i < 4; i++) {
            if (!shown(i)) continue;
            int[] r = rect(i);
            if (i == POPUP) {
                Gfx.rounded(g, r[0], r[1], r[2], r[3], Gfx.argb(0.35f, 0xFFD700));
                Gfx.outline(g, r[0], r[1], r[2], r[3], i == drag ? 0xFFFFFFFF : 0xFFFFD700);
                Gfx.text(g, f, "Popup alert", r[0] + 6, r[1] + r[3] / 2 - 4, 1f, 0xFFFFFF, 1f, true);
            } else {
                Hud.drawAt(g, f, i, r);
                Gfx.outline(g, r[0] - 1, r[1] - 1, r[2] + 2, r[3] + 2, i == drag ? 0xFFFFFFFF : 0x88FFFFFF);
            }
            Gfx.text(g, f, names[i], r[0], Math.max(0, r[1] - 10), 0.8f, 0xFFFFFF, 0.9f, true);
        }
        String hint = "Drag a box to move it";
        Gfx.text(g, f, hint, (this.width - Gfx.width(f, hint, 1.2f)) / 2, this.height / 2 - 20, 1.2f, 0xFFFFFF, 0.9f, true);
        button(g, this.width / 2 - 108, this.height / 2, 100, 18, "Reset positions", mx, my, 0xFFC400, false, true, this::resetAll);
        button(g, this.width / 2 + 8, this.height / 2, 100, 18, "Done", mx, my, 0x2ECC71, true, true, this::onClose);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0 && super.mouseClicked(event, doubleClick)) return true;
        if (event.button() == 0) {
            for (int i = 3; i >= 0; i--) {
                if (!shown(i)) continue;
                int[] r = rect(i);
                if (event.x() >= r[0] && event.x() < r[0] + r[2] && event.y() >= r[1] && event.y() < r[1] + r[3]) {
                    drag = i;
                    offX = event.x() - r[0];
                    offY = event.y() - r[1];
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (drag < 0) return false;
        int[] r = rect(drag);
        int px = (int) (event.x() - offX), py = (int) (event.y() - offY);
        if (drag == POPUP) {
            Prefs c = Prefs.get();
            c.popupX = (float) Mth.clamp(px / (double) Math.max(1, this.width - r[2]), 0.0, 1.0);
            c.popupY = (float) Mth.clamp(py / (double) Math.max(1, this.height - r[3]), 0.0, 1.0);
        } else {
            Hud.moveTo(drag, px, py, this.width, this.height, r[2], r[3]);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (drag >= 0) {
            drag = -1;
            Prefs.save();
            return true;
        }
        return false;
    }
}
