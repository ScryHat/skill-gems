package com.scryhat.skillgems;

import net.fabricmc.api.ModInitializer;

public final class SkillGemsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        SkillGems.initialize();
    }
}
