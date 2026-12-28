package com.scryhat.skillgems.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;

public class FabricTests {
    @GameTest(padding = 18)
    public void loadout(GameTestHelper helper) { Scenarios.loadout(helper); }
}
