package bob.donutprofit;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.loader.api.FabricLoader;

/** All settings. Colours are 0xRRGGBB. Saved to config/donutprofit.json. */
final class Prefs {
    // Chat look
    boolean chatColors = true;
    int nameColor = 0xFFA500, receivedColor = 0x7CFF3A, sentColor = 0xFF4040, taxColor = 0xAAAAAA;
    boolean nameBold = false, amountBold = false, colorTax = true;

    // Chat filter
    boolean filterEnabled = false;
    long filterMin = 1_000_000L;
    boolean filterReceived = true, filterSent = true;

    // Profit HUD
    boolean profitEnabled = true, profitAuto = true, profitAccent = true, profitBorder = true, profitShowPaused = true;
    float profitX = 1f, profitY = 0.6f, profitScale = 1f;
    int profitOpacity = 60;
    int profitTitle = 0xFFC400, profitGain = 0x7CFF3A, profitLoss = 0xFF4040, profitZero = 0xFFFFFF;
    int profitBg = 0x0B0B14, profitAccentColor = 0xFFAA00;
    boolean countTaxInProfit = true;

    // Win streak
    boolean streakEnabled = true, streakSeparate = false, streakCommands = true, streakAuto = true;
    float streakX = 1f, streakY = 0.7f, streakScale = 1f;
    int streakLabel = 0xAAAAAA, streakNum = 0xFFD700, streakAccent = 0xFF8A00;

    // Tax HUD
    boolean taxTrack = false, taxEstimate = false, taxHud = false, taxAuto = true, taxRainbow = false;
    float taxX = 1f, taxY = 0.8f, taxScale = 1f;
    int taxColor2 = 0xFF6B6B, taxAccent = 0xFF4040;

    // Sell and buy
    boolean sellCount = false, sellAnyTime = false, buyCount = false;
    String sellMode = "largest";

    // Popup for big payments
    boolean popupEnabled = true;
    long popupMin = 5_000_000_000L;
    float popupSeconds = 2.0f, popupScale = 1f;
    float popupX = 0.5f, popupY = 0.03f;
    String popupAnim = "pop";
    boolean popupRainbow = true, popupGlow = true, popupShine = true, popupSparkles = true;
    boolean popupCountUp = true, popupTimerBar = true, popupRecordTag = true, popupTiers = true, popupPlus = true;
    int popupNameColor = 0xFFA500, popupAmountColor = 0x7CFF3A, popupBorder = 0xFFD700, popupBg = 0x140C28;
    boolean fxFlash = false, fxConfetti = false, fxMoneyRain = false, fxShockwave = false;
    long popupBest = 0L;

    // Sound
    boolean soundEnabled = true;
    String soundId = "levelup";
    int soundVolume = 60;
    float soundPitch = 1f;
    int soundRepeat = 1;

    // Pay confirm
    boolean confirmEnabled = true;
    long confirmMin = 1_000_000_000L;
    float confirmDelay = 0.5f, confirmTax = 2f;
    boolean confirmShowTax = true, confirmRainbow = true, confirmSound = true;
    String confirmSoundId = "pling";
    int confirmAccent = 0xFFC400, confirmBg = 0x12101E;

    // Menu accent
    int uiAccent = 0xFFC400;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Prefs inst = new Prefs();

    static Prefs get() { return inst; }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutprofit.json");
    }

    static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    Prefs p = GSON.fromJson(r, Prefs.class);
                    if (p != null) inst = p;
                }
            }
        } catch (Exception e) {
            System.err.println("[Donut Profit] could not read settings: " + e);
        }
        save();
    }

    static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            GSON.toJson(inst, w);
        } catch (Exception e) {
            System.err.println("[Donut Profit] could not save settings: " + e);
        }
    }
}
