package com.scryhat.skillgems.test;

import java.util.function.Consumer;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod("skill_gems_test")
public class NeoForgeTests {
    public NeoForgeTests(IEventBus bus) {
        DeferredRegister<Consumer<GameTestHelper>> tests = DeferredRegister.create(Registries.TEST_FUNCTION, "skill_gems_test");
        tests.register("loadout", () -> Scenarios::loadout);
        tests.register(bus);
    }
}
