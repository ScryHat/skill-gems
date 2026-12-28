package com.scryhat.skillgems.mixin;

import com.scryhat.skillgems.Snapshot;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
abstract class EnergyHudMixin {
    @Inject(method = "extractHearts", at = @At("TAIL"))
    private void sg$meter(GuiGraphicsExtractor g, Player player, int left, int baseline, int spacing,
                          int bouncing, float health, int current, int previous, int absorption, boolean blink, CallbackInfo ci) {
        int quarters = Snapshot.of(player).quarters();
        if (quarters < 0 || player != Minecraft.getInstance().player) return;
        int hearts = (int)Math.ceil(health / 2) + (absorption + 1) / 2;
        int y = baseline - (hearts - 1) / 10 * spacing - (player.getArmorValue() > 0 ? 20 : 10);
        for (int i = 0; i < 10; i++) {
            int x = left + 4 + 8 * i;
            int fill = Math.clamp(quarters - i * 4, 0, 4);
            for (int row = 0; row < 7; row++) {
                int half = 3 - Math.abs(row - 3);
                g.fill(x - half, y + row, x + half + 1, y + row + 1, 0xff16121d);
                if (half == 0) continue;
                int color = row < 3 ? 0xffffed84 : row == 3 ? 0xffffce3e : 0xffe79724;
                g.fill(x - half + 1, y + row, x + half, y + row + 1,
                        fill == 4 || row > 5 - fill ? color : 0xff524538);
            }
        }
    }
}
