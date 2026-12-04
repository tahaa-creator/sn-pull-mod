package com.sn;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Records every swing (with a Rend item) after the boss phase starts, then, when the
 * "Someone pulled for X damage at Ys" line arrives, replaces "Someone" with the player(s)
 * whose swing time (+ ping compensation) matches Y.
 */
public final class PullTracker {
    private record Swing(String name, double rel, int pingMs) {
    }

    private static final Pattern PULL =
            Pattern.compile("Someone pulled for ([\\d.,]+\\s?[A-Za-z]?) damage at ([\\d.]+)\\s?s");
    private static final Pattern REND =
            Pattern.compile("(?:^|[{,\"'\\s])rend[\"']?\\s*:");

    private static final List<Swing> swings = new ArrayList<>();
    private static final Map<UUID, Boolean> wasSwinging = new HashMap<>();

    private static boolean running = false;
    private static long startNs = 0L;
    private static double lastY = Double.NaN;
    private static ClientLevel lastLevel = null;

    public static volatile boolean pendingOpenGui = false;

    private static double now() {
        return (System.nanoTime() - startNs) / 1_000_000_000.0;
    }

    private static void startRun() {
        swings.clear();
        wasSwinging.clear();
        running = true;
        startNs = System.nanoTime();
    }

    public static void tick(Minecraft mc) {
        if (pendingOpenGui && mc.screen == null) {
            pendingOpenGui = false;
            mc.setScreen(new SettingsScreen());
        }

        if (mc.player == null || mc.level == null) {
            running = false;
            lastY = Double.NaN;
            lastLevel = null;
            return;
        }

        if (mc.level != lastLevel) {
            lastLevel = mc.level;
            lastY = Double.NaN;
            running = false;
            swings.clear();
            wasSwinging.clear();
        }

        // Teleported down => boss phase 0.00s
        double y = mc.player.getY();
        if (!Double.isNaN(lastY) && lastY - y >= SnConfig.dropThreshold && !running) {
            startRun();
        }
        lastY = y;

        if (!running) {
            return;
        }

        for (AbstractClientPlayer p : mc.level.players()) {
            boolean sw = p.swinging;
            boolean was = wasSwinging.getOrDefault(p.getUUID(), false);
            wasSwinging.put(p.getUUID(), sw);
            if (sw && !was && heldRend(p)) {
                swings.add(new Swing(p.getName().getString(), now(), pingOf(mc, p.getUUID())));
            }
        }
    }

    private static int pingOf(Minecraft mc, UUID id) {
        if (mc.getConnection() == null) {
            return 0;
        }
        PlayerInfo info = mc.getConnection().getPlayerInfo(id);
        return info == null ? 0 : info.getLatency();
    }

    private static boolean heldRend(AbstractClientPlayer p) {
        ItemStack s = p.getMainHandItem();
        if (s.isEmpty()) {
            return false;
        }
        if (!SnConfig.requireRend) {
            return true;
        }
        CustomData cd = s.get(DataComponents.CUSTOM_DATA);
        if (cd == null) {
            return true; // item data not visible => unknown, accept
        }
        String t = cd.copyTag().toString().toLowerCase(Locale.ROOT);
        if (!t.contains("enchantments")) {
            return true; // enchant data stripped => unknown, accept
        }
        return REND.matcher(t).find();
    }

    /** Fabric ALLOW_GAME callback: return false to hide the original message. */
    public static boolean onMessage(Component message, boolean overlay) {
        if (overlay || !SnConfig.enabled) {
            return true;
        }
        String text = message.getString();

        if (!SnConfig.startRegex.isBlank()) {
            try {
                if (Pattern.compile(SnConfig.startRegex).matcher(text).find()) {
                    startRun();
                }
            } catch (PatternSyntaxException ignored) {
            }
        }
        if (text.contains("KUUDRA DOWN!")) {
            running = false; // stop recording but keep swings for the pull line
            return true;
        }

        Matcher m = PULL.matcher(text);
        if (!m.find()) {
            return true;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return true;
        }

        String dmg = m.group(1).replace(" ", "");
        double reported;
        try {
            reported = Double.parseDouble(m.group(2));
        } catch (NumberFormatException e) {
            return true;
        }

        List<String> names = match(reported);
        String who;
        if (names.isEmpty()) {
            if (!SnConfig.showUnknown) {
                return true; // leave the original line untouched
            }
            who = "Someone";
        } else {
            who = String.join(", ", names);
        }

        ChatFormatting color = ChatFormatting.getByName(SnConfig.prefixColor);
        if (color == null) {
            color = ChatFormatting.AQUA;
        }
        MutableComponent out = Component.literal("[" + SnConfig.prefix + "] ").withStyle(color)
                .append(Component.literal(who).withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" pulled for ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(dmg).withStyle(ChatFormatting.GOLD))
                .append(Component.literal(" at ").withStyle(ChatFormatting.GRAY))
                .append(Component.literal(m.group(2) + "sec").withStyle(ChatFormatting.GREEN));
        mc.player.displayClientMessage(out, false);

        if (SnConfig.debug) {
            mc.player.displayClientMessage(
                    Component.literal("[sn debug] reported " + reported + "s, " + swings.size()
                            + " swings recorded").withStyle(ChatFormatting.DARK_GRAY), false);
            for (Swing s : swings) {
                double exp = s.rel() + SnConfig.pingMult * s.pingMs() / 1000.0;
                mc.player.displayClientMessage(Component.literal(String.format(Locale.ROOT,
                        "[sn debug] %s swing %.2fs ping %dms expected %.2fs",
                        s.name(), s.rel(), s.pingMs(), exp)).withStyle(ChatFormatting.DARK_GRAY), false);
            }
        }
        return false;
    }

    private static List<String> match(double reported) {
        Map<String, Double> bestDiff = new HashMap<>();
        for (Swing s : swings) {
            double expected = s.rel() + SnConfig.pingMult * s.pingMs() / 1000.0;
            double diff = Math.abs(expected - reported);
            double tol = SnConfig.tolBase + SnConfig.tolPingShare * s.pingMs() / 1000.0;
            if (diff <= tol) {
                bestDiff.merge(s.name(), diff, Math::min);
            }
        }
        List<Map.Entry<String, Double>> sorted = new ArrayList<>(bestDiff.entrySet());
        sorted.sort(Map.Entry.comparingByValue());
        List<String> names = new ArrayList<>();
        for (Map.Entry<String, Double> e : sorted) {
            names.add(e.getKey());
        }
        return names;
    }

    private PullTracker() {
    }
}
