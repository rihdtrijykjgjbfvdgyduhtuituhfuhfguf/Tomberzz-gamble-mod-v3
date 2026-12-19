package bob.donutprofit;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** Donut Profit by BOB: profit of the day, win streak, tax box, payment colours and big-payment popups. */
public class DonutProfit implements ClientModInitializer {
    private static final String ID = "donutprofit";

    private static KeyMapping toggleKey, resetKey, settingsKey, winKey, loseKey;

    @Override
    public void onInitializeClient() {
        Prefs.load();
        Stats.load();

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
        toggleKey = key("toggle_profit", 74, cat);   // J
        resetKey = key("reset_profit", 75, cat);     // K
        settingsKey = key("open_settings", 79, cat); // O
        winKey = key("win", 61, cat);                // =
        loseKey = key("lose", 45, cat);              // -

        ClientReceiveMessageEvents.ALLOW_GAME.register(DonutProfit::allowMessage);
        ClientReceiveMessageEvents.MODIFY_GAME.register(DonutProfit::modifyMessage);
        ClientSendMessageEvents.ALLOW_COMMAND.register(Pay2::onCommand);
        ClientTickEvents.END_CLIENT_TICK.register(DonutProfit::tick);

        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(ID, "popup"), Popup::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(ID, "boxes"), Hud::render);
        HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(ID, "notices"), Notices::render);
    }

    private static KeyMapping key(String name, int code, KeyMapping.Category cat) {
        return KeyMappingHelper.registerKeyMapping(
            new KeyMapping("key." + ID + "." + name, InputConstants.Type.KEYSYM, code, cat));
    }

    private static void tick(Minecraft mc) {
        while (toggleKey.consumeClick()) Stats.toggle();
        while (resetKey.consumeClick()) Stats.reset();
        while (settingsKey.consumeClick()) mc.setScreenAndShow(new SettingsScreen());
        while (winKey.consumeClick()) Stats.win();
        while (loseKey.consumeClick()) Stats.lose();
        Sounds.tick();
        Trackers.tick();
        Pay2.tick(mc);
    }

    /** Counts the payment, shows the popup, and decides if the line is hidden. */
    private static boolean allowMessage(Component message, boolean overlay) {
        if (overlay) return true;
        String text = message.getString();
        Trackers.onMessage(text);
        Pay.Payment p = Pay.parse(text);
        if (p == null) return true;

        Prefs c = Prefs.get();
        if (!p.received() && c.taxTrack) {
            long tax = p.tax();
            if (tax <= 0 && c.taxEstimate) tax = Math.round(p.amount() * 0.02);
            Stats.addTax(tax);
        }
        long delta = p.received() ? p.amount() : -(p.amount() + (c.countTaxInProfit ? p.tax() : 0L));
        Stats.add(delta);
        if (p.received() && c.popupEnabled && p.amount() >= c.popupMin) Popup.push(p.name(), p.amount());

        boolean applies = p.received() ? c.filterReceived : c.filterSent;
        boolean hide = c.filterEnabled && applies && p.amount() < c.filterMin;
        return !hide;
    }

    private static Component modifyMessage(Component message, boolean overlay) {
        if (overlay || !Prefs.get().chatColors) return message;
        Pay.Payment p = Pay.parse(message.getString());
        return p == null ? message : Pay.recolor(p);
    }
}
