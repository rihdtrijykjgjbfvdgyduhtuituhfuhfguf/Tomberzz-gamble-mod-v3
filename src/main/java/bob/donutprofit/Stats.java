package bob.donutprofit;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/** Profit of the day, tax lost and the win streak. Saved between sessions. */
final class Stats {
    private Stats() {}

    static boolean tracking = false;
    static long profit = 0L;
    static long taxLost = 0L;
    static int streak = 0;
    static long streakChangedMs = 0L;

    static void toggle() { tracking = !tracking; save(); }
    static void reset() { profit = 0L; save(); }
    static void resetTax() { taxLost = 0L; save(); }
    static void setProfit(long v) { profit = v; save(); }

    static void add(long amount) {
        if (!tracking) return;
        profit += amount;
        save();
    }

    static void addTax(long tax) {
        if (tax <= 0) return;
        taxLost += tax;
        save();
    }

    static void win() { streak++; streakChangedMs = System.currentTimeMillis(); save(); }
    static void lose() { streak = 0; streakChangedMs = System.currentTimeMillis(); save(); }

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("donutprofit-data.properties");
    }

    static void load() {
        Path f = file();
        if (!Files.exists(f)) return;
        try (Reader r = Files.newBufferedReader(f)) {
            Properties p = new Properties();
            p.load(r);
            tracking = Boolean.parseBoolean(p.getProperty("tracking", "false"));
            profit = Long.parseLong(p.getProperty("profit", "0"));
            taxLost = Long.parseLong(p.getProperty("taxLost", "0"));
            streak = Integer.parseInt(p.getProperty("streak", "0"));
        } catch (Exception e) {
            System.err.println("[Donut Profit] could not read saved data: " + e);
        }
    }

    private static void save() {
        try (Writer w = Files.newBufferedWriter(file())) {
            Properties p = new Properties();
            p.setProperty("tracking", Boolean.toString(tracking));
            p.setProperty("profit", Long.toString(profit));
            p.setProperty("taxLost", Long.toString(taxLost));
            p.setProperty("streak", Integer.toString(streak));
            p.store(w, "Donut Profit saved data");
        } catch (Exception e) {
            System.err.println("[Donut Profit] could not save data: " + e);
        }
    }
}
