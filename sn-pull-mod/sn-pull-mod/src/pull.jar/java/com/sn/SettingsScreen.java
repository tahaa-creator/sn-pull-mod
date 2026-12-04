package com.sn;

import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.DoubleConsumer;
import java.util.function.DoubleSupplier;
import java.util.function.Supplier;

/** Settings GUI, opened with /sn. */
public class SettingsScreen extends Screen {
    private static final ChatFormatting[] COLORS = {
            ChatFormatting.AQUA, ChatFormatting.GREEN, ChatFormatting.GOLD, ChatFormatting.RED,
            ChatFormatting.LIGHT_PURPLE, ChatFormatting.YELLOW, ChatFormatting.WHITE,
            ChatFormatting.DARK_AQUA, ChatFormatting.BLUE
    };

    public SettingsScreen() {
        super(Component.literal("SN Pull Tracker"));
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 155;
        int right = this.width / 2 + 5;
        int y = Math.max(10, this.height / 2 - 95);

        Button header = Button.builder(Component.literal("SN Pull Tracker settings"), b -> {
        }).bounds(left, y, 310, 20).build();
        header.active = false;
        this.addRenderableWidget(header);
        y += 26;

        toggle(left, y, "Enabled", () -> SnConfig.enabled, v -> SnConfig.enabled = v);
        colorButton(right, y);
        y += 24;

        EditBox prefix = new EditBox(this.font, left, y, 150, 20, Component.literal("Prefix"));
        prefix.setHint(Component.literal("Prefix, e.g. sn"));
        prefix.setValue(SnConfig.prefix);
        prefix.setResponder(v -> SnConfig.prefix = v);
        this.addRenderableWidget(prefix);

        EditBox start = new EditBox(this.font, right, y, 150, 20, Component.literal("Start regex"));
        start.setHint(Component.literal("Extra start chat regex"));
        start.setMaxLength(200);
        start.setValue(SnConfig.startRegex);
        start.setResponder(v -> SnConfig.startRegex = v);
        this.addRenderableWidget(start);
        y += 24;

        toggle(left, y, "Show 'Someone'", () -> SnConfig.showUnknown, v -> SnConfig.showUnknown = v);
        toggle(right, y, "Require Rend", () -> SnConfig.requireRend, v -> SnConfig.requireRend = v);
        y += 24;

        number(left, y, "Ping mult", () -> SnConfig.pingMult, v -> SnConfig.pingMult = v, 0.25, 0.0, 4.0);
        number(right, y, "Tol base s", () -> SnConfig.tolBase, v -> SnConfig.tolBase = v, 0.05, 0.0, 2.0);
        y += 24;

        number(left, y, "Tol / ping", () -> SnConfig.tolPingShare, v -> SnConfig.tolPingShare = v, 0.1, 0.0, 3.0);
        number(right, y, "Drop blocks", () -> SnConfig.dropThreshold, v -> SnConfig.dropThreshold = v, 1.0, 3.0, 100.0);
        y += 24;

        toggle(left, y, "Debug", () -> SnConfig.debug, v -> SnConfig.debug = v);
        this.addRenderableWidget(Button.builder(Component.literal("Done"), b -> this.onClose())
                .bounds(right, y, 150, 20).build());
    }

    @Override
    public void removed() {
        SnConfig.save();
    }

    private void toggle(int x, int y, String label, Supplier<Boolean> get, Consumer<Boolean> set) {
        Button b = Button.builder(Component.literal(label + ": " + (get.get() ? "ON" : "OFF")), btn -> {
            set.accept(!get.get());
            btn.setMessage(Component.literal(label + ": " + (get.get() ? "ON" : "OFF")));
        }).bounds(x, y, 150, 20).build();
        this.addRenderableWidget(b);
    }

    private void colorButton(int x, int y) {
        Button b = Button.builder(Component.literal("Prefix colour: " + SnConfig.prefixColor), btn -> {
            int idx = 0;
            for (int i = 0; i < COLORS.length; i++) {
                if (COLORS[i].getName().equalsIgnoreCase(SnConfig.prefixColor)) {
                    idx = i;
                }
            }
            SnConfig.prefixColor = COLORS[(idx + 1) % COLORS.length].getName();
            btn.setMessage(Component.literal("Prefix colour: " + SnConfig.prefixColor));
        }).bounds(x, y, 150, 20).build();
        this.addRenderableWidget(b);
    }

    private void number(int x, int y, String label, DoubleSupplier get, DoubleConsumer set,
                        double step, double min, double max) {
        Button mid = Button.builder(Component.literal(fmt(label, get.getAsDouble())), b -> {
        }).bounds(x + 22, y, 106, 20).build();
        mid.active = false;

        Button minus = Button.builder(Component.literal("-"), b -> {
            set.accept(clamp(get.getAsDouble() - step, min, max));
            mid.setMessage(Component.literal(fmt(label, get.getAsDouble())));
        }).bounds(x, y, 20, 20).build();

        Button plus = Button.builder(Component.literal("+"), b -> {
            set.accept(clamp(get.getAsDouble() + step, min, max));
            mid.setMessage(Component.literal(fmt(label, get.getAsDouble())));
        }).bounds(x + 130, y, 20, 20).build();

        this.addRenderableWidget(minus);
        this.addRenderableWidget(mid);
        this.addRenderableWidget(plus);
    }

    private static double clamp(double v, double min, double max) {
        return Math.round(Math.max(min, Math.min(max, v)) * 100.0) / 100.0;
    }

    private static String fmt(String label, double v) {
        return String.format(Locale.ROOT, "%s: %.2f", label, v);
    }
}
