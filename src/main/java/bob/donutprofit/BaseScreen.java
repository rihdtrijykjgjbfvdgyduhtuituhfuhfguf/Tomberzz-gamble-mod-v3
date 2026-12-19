package bob.donutprofit;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Shared click handling and buttons for the mod's own screens. */
abstract class BaseScreen extends Screen {
    private record Hit(int x, int y, int w, int h, Runnable action) {
        boolean in(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
    }

    private final List<Hit> hits = new ArrayList<>();

    BaseScreen(String title) {
        super(Component.literal(title));
    }

    final Font font() { return Minecraft.getInstance().font; }

    /** Call at the start of every frame. */
    final void clearHits() { hits.clear(); }

    final void hit(int x, int y, int w, int h, Runnable action) {
        hits.add(new Hit(x, y, w, h, action));
    }

    final void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int mx, int my,
                      int color, boolean selected, boolean enabled, Runnable action) {
        boolean over = enabled && mx >= x && mx < x + w && my >= y && my < y + h;
        int base = selected ? Gfx.lerp(0x1E2531, color, 0.35f) : 0x1E2531;
        int bg = over ? Gfx.lerp(base, 0xFFFFFF, 0.1f) : base;
        g.fill(x, y, x + w, y + h, 0xFF000000 | (bg & 0xFFFFFF));
        if (selected || over) g.fill(x, y + h - 1, x + w, y + h, 0xFF000000 | color);
        int tc = enabled ? 0xFFFFFFFF : 0xFF777777;
        g.text(font(), label, x + (w - font().width(label)) / 2, y + (h - 8) / 2, tc, false);
        if (enabled) hit(x, y, w, h, action);
    }

    final void label(GuiGraphicsExtractor g, String s, int x, int y, int rgb) {
        g.text(font(), s, x, y, 0xFF000000 | rgb, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int i = hits.size() - 1; i >= 0; i--) {
                Hit h = hits.get(i);
                if (h.in(event.x(), event.y())) {
                    h.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
