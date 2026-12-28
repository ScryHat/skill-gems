package com.scryhat.skillgems;

import com.scryhat.skillgems.client.CleaveVisuals;
import com.scryhat.skillgems.client.GemScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.screens.MenuScreens;

public final class SkillGemsClient implements ClientModInitializer {
    @Override public void onInitializeClient() {
        MenuScreens.register(SkillGems.menu.get(), GemScreen::new);
        ClientTickEvents.END_CLIENT_TICK.register(client -> CleaveVisuals.tick());
        ClientPlayNetworking.registerGlobalReceiver(Snapshot.TYPE, (payload, context) ->
                context.client().execute(() -> payload.receive(context.player())));
        ClientPlayNetworking.registerGlobalReceiver(CleaveSwing.TYPE, (swing, context) ->
                context.client().execute(() -> CleaveVisuals.receive(swing)));
        ClientPlayNetworking.registerGlobalReceiver(PowerShotFlight.TYPE, (flight, context) ->
                context.client().execute(() -> flight.receive(context.player().level())));
    }
}
