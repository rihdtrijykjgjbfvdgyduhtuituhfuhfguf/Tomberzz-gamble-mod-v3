package bob.donutprofit;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** Small messages that slide in on the left side of the screen. */
final class Notices {
    private Notices() {}

    private record Note(String text, int rgb, long ms) {}

    private static final List<Note> NOTES = new ArrayList<>();
    private static final long LIFE = 4200L;

    static void push(String text, int rgb) {
        NOTES.add(new Note(text, rgb, System.currentTimeMillis()));
        while (NOTES.size() > 5) NOTES.remove(0);
    }

    static void render(GuiGraphicsExtractor g, DeltaTracker dt) {
        if (NOTES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        long now = System.currentTimeMillis();
        NOTES.removeIf(n -> now - n.ms() > LIFE);
        int y = g.guiHeight() / 2 - 40;
        Iterator<Note> it = NOTES.iterator();
        while (it.hasNext()) {
            Note n = it.next();
            long age = now - n.ms();
            float a = Mth.clamp(Math.min(age / 200f, (LIFE - age) / 400f), 0f, 1f);
            int w = mc.font.width(n.text()) + 12;
            int x = 4 - (int) ((1f - Gfx.easeOut(age / 250f)) * (w + 6));
            Gfx.rounded(g, x, y, w, 15, Gfx.argb(0.7f * a, 0x0B0B14));
            g.fill(x, y + 2, x + 2, y + 13, Gfx.argb(a, n.rgb()));
            Gfx.text(g, mc.font, n.text(), x + 7, y + 4, 1f, n.rgb(), a, true);
            y += 17;
        }
    }
}
