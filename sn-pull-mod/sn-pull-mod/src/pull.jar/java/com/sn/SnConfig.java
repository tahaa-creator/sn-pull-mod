package com.sn;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** Simple key=value config stored in config/sn.properties. */
public final class SnConfig {
    public static boolean enabled = true;
    public static String prefix = "sn";
    public static String prefixColor = "aqua";
    public static boolean showUnknown = true;     // print "Someone" when nobody matches
    public static boolean requireRend = true;     // only count swings with a Rend item (when readable)
    public static boolean debug = false;          // print every recorded swing after a pull line
    public static double pingMult = 1.0;          // expected reported time = swing time + pingMult * ping
    public static double tolBase = 0.15;          // seconds
    public static double tolPingShare = 0.8;      // extra tolerance = share * ping (seconds)
    public static double dropThreshold = 15.0;    // blocks of Y drop in one tick that starts the boss timer
    public static String startRegex = "";         // optional chat regex that also starts the boss timer

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("sn.properties");
    }

    public static void load() {
        Path f = file();
        if (!Files.exists(f)) {
            save();
            return;
        }
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(f)) {
            p.load(in);
        } catch (IOException e) {
            return;
        }
        enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
        prefix = p.getProperty("prefix", "sn");
        prefixColor = p.getProperty("prefixColor", "aqua");
        showUnknown = Boolean.parseBoolean(p.getProperty("showUnknown", "true"));
        requireRend = Boolean.parseBoolean(p.getProperty("requireRend", "true"));
        debug = Boolean.parseBoolean(p.getProperty("debug", "false"));
        pingMult = num(p, "pingMult", 1.0);
        tolBase = num(p, "tolBase", 0.15);
        tolPingShare = num(p, "tolPingShare", 0.8);
        dropThreshold = num(p, "dropThreshold", 15.0);
        startRegex = p.getProperty("startRegex", "");
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("enabled", String.valueOf(enabled));
        p.setProperty("prefix", prefix);
        p.setProperty("prefixColor", prefixColor);
        p.setProperty("showUnknown", String.valueOf(showUnknown));
        p.setProperty("requireRend", String.valueOf(requireRend));
        p.setProperty("debug", String.valueOf(debug));
        p.setProperty("pingMult", String.valueOf(pingMult));
        p.setProperty("tolBase", String.valueOf(tolBase));
        p.setProperty("tolPingShare", String.valueOf(tolPingShare));
        p.setProperty("dropThreshold", String.valueOf(dropThreshold));
        p.setProperty("startRegex", startRegex);
        try (OutputStream out = Files.newOutputStream(file())) {
            p.store(out, "SN Pull Tracker settings");
        } catch (IOException ignored) {
        }
    }

    private static double num(Properties p, String key, double def) {
        try {
            return Double.parseDouble(p.getProperty(key, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private SnConfig() {
    }
}
