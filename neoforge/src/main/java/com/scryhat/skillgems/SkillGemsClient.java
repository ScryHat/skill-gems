package com.scryhat.skillgems;

import com.scryhat.skillgems.client.CleaveVisuals;
import com.scryhat.skillgems.client.GemScreen;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.common.NeoForge;

final class SkillGemsClient {
    static void register(IEventBus bus) {
        bus.addListener((RegisterMenuScreensEvent event) -> event.register(SkillGems.menu.get(), GemScreen::new));
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post event) -> CleaveVisuals.tick());
    }

    static void swing(CleaveSwing swing) { CleaveVisuals.receive(swing); }
}
