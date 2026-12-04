package com.sn;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;

public class SnClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SnConfig.load();

        ClientTickEvents.END_CLIENT_TICK.register(PullTracker::tick);
        ClientReceiveMessageEvents.ALLOW_GAME.register(PullTracker::onMessage);

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) -> {
            LiteralArgumentBuilder<FabricClientCommandSource> cmd = LiteralArgumentBuilder.literal("sn");
            cmd.executes(ctx -> {
                PullTracker.pendingOpenGui = true; // opened on the next tick, after chat closes
                return 1;
            });
            dispatcher.register(cmd);
        });
    }
}
