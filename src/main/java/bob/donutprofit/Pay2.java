package bob.donutprofit;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** Intercepts typed commands: /pay confirmation, /win, /lose and /sell tracking. */
final class Pay2 {
    private Pay2() {}

    private static final Pattern PAY = Pattern.compile("^pay\\s+(\\S+)\\s+(\\S+)\\s*$", Pattern.CASE_INSENSITIVE);
    private static boolean bypass = false;
    private static Screen pending;
    private static int pendingTicks;

    /** Returns true when the command may be sent to the server. */
    static boolean onCommand(String command) {
        if (bypass) return true;
        Prefs c = Prefs.get();
        String cmd = command.strip();
        if (cmd.startsWith("/")) cmd = cmd.substring(1);
        String lower = cmd.toLowerCase();

        if (lower.equals("dp") || lower.startsWith("dp ")) {
            handleOwn(lower);
            return false;
        }
        Trackers.onCommand(lower);
        if (c.streakCommands && lower.equals("win")) { Stats.win(); return false; }
        if (c.streakCommands && lower.equals("lose")) { Stats.lose(); return false; }
        if (!c.confirmEnabled) return true;

        Matcher m = PAY.matcher(cmd);
        if (!m.matches()) return true;
        long amount = Money.parse(m.group(2));
        if (amount <= 0 || amount < c.confirmMin) return true;
        // open on a later tick so the chat screen does not close it again
        pending = new ConfirmScreen(m.group(1), amount, cmd);
        pendingTicks = 2;
        return false;
    }

    private static void handleOwn(String lower) {
        String[] parts = lower.split("\\s+");
        if (parts.length == 1) {
            pending = new SettingsScreen();
            pendingTicks = 2;
            return;
        }
        switch (parts[1]) {
            case "test" -> {
                long amt = parts.length > 2 ? Money.parse(parts[2]) : 5_000_000_000L;
                Popup.test(amt > 0 ? amt : 5_000_000_000L);
            }
            case "reset" -> Stats.reset();
            default -> Notices.push("Use /dp, /dp test <amount> or /dp reset", 0xAAAAAA);
        }
    }

    static void tick(Minecraft mc) {
        if (pending != null && --pendingTicks <= 0) {
            Screen s = pending;
            pending = null;
            mc.setScreenAndShow(s);
        }
    }

    static void send(String command) {
        ClientPacketListener conn = Minecraft.getInstance().getConnection();
        if (conn == null) return;
        bypass = true;
        try {
            conn.sendCommand(command);
        } finally {
            bypass = false;
        }
    }
}
