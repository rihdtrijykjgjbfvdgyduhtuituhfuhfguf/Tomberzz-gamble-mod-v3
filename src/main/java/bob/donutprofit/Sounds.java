package bob.donutprofit;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Plays UI sounds, with a short queue for repeats. */
final class Sounds {
    private Sounds() {}

    record Option(String key, String label, String path) {}
    private record Pending(long due, String path, float pitch, float volume) {}

    static final List<Option> OPTIONS = List.of(
        new Option("levelup", "Level Up", "entity.player.levelup"),
        new Option("xp", "XP Orb", "entity.experience_orb.pickup"),
        new Option("bell", "Bell", "block.bell.use"),
        new Option("chime", "Amethyst Chime", "block.amethyst_block.chime"),
        new Option("pling", "Pling", "block.note_block.pling"),
        new Option("bit", "Bit", "block.note_block.bit"),
        new Option("totem", "Totem", "item.totem.use"),
        new Option("villager", "Villager Yes", "entity.villager.yes"),
        new Option("challenge", "Challenge Done", "ui.toast.challenge_complete"),
        new Option("thunder", "Thunder", "item.trident.thunder"),
        new Option("twinkle", "Firework Twinkle", "entity.firework_rocket.twinkle"),
        new Option("beacon", "Beacon", "block.beacon.activate"),
        new Option("gold", "Gold Clink", "item.armor.equip_gold"),
        new Option("anvil", "Anvil", "block.anvil.use"),
        new Option("none", "None", ""));

    private static final Map<String, SoundEvent> CACHE = new HashMap<>();
    private static final List<Pending> PENDING = new ArrayList<>();

    static Option byKey(String key) {
        for (Option o : OPTIONS) if (o.key().equals(key)) return o;
        return OPTIONS.get(0);
    }

    static Option step(String key, int dir) {
        int i = OPTIONS.indexOf(byKey(key));
        return OPTIONS.get(Math.floorMod(i + dir, OPTIONS.size()));
    }

    static void raw(String path, float pitch, float volume) {
        if (path == null || path.isEmpty()) return;
        try {
            SoundEvent ev = CACHE.computeIfAbsent(path,
                k -> SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("minecraft", k)));
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ev, pitch, volume));
        } catch (RuntimeException ignored) {
            // a missing sound should never crash the game
        }
    }

    static void playPopup() {
        Prefs c = Prefs.get();
        String path = byKey(c.soundId).path();
        long now = System.currentTimeMillis();
        for (int i = 0; i < Math.max(1, c.soundRepeat); i++) {
            if (i == 0) raw(path, c.soundPitch, c.soundVolume / 100f);
            else PENDING.add(new Pending(now + i * 260L, path, c.soundPitch, c.soundVolume / 100f));
        }
    }

    static void play(String key) {
        Prefs c = Prefs.get();
        raw(byKey(key).path(), c.soundPitch, c.soundVolume / 100f);
    }

    static void tick() {
        if (PENDING.isEmpty()) return;
        long now = System.currentTimeMillis();
        Iterator<Pending> it = PENDING.iterator();
        while (it.hasNext()) {
            Pending p = it.next();
            if (now >= p.due()) {
                it.remove();
                raw(p.path(), p.pitch(), p.volume());
            }
        }
    }
}
