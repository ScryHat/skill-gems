package com.scryhat.skillgems.client;

import com.scryhat.skillgems.GemMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

public final class GemScreen extends AbstractContainerScreen<GemMenu> {
    public GemScreen(GemMenu menu, Inventory inventory, Component title) { super(menu, inventory, title); }

    @Override public void extractBackground(GuiGraphicsExtractor g, int mx, int my, float partial) {
        super.extractBackground(g, mx, my, partial);
        g.blit(RenderPipelines.GUI_TEXTURED, INVENTORY_LOCATION, leftPos, topPos, 0, 0, 176, 166, 256, 256);
        g.fill(leftPos + 4, topPos + 4, leftPos + 172, topPos + 82, 0xffc6c6c6);
        g.fill(leftPos + 7, topPos + 7, leftPos + 93, topPos + 79, 0xff202338);
        for (int i = 0; i < 20; i++) {
            var slot = menu.getSlot(i);
            int x = leftPos + slot.x, y = topPos + slot.y;
            boolean open = menu.unlocked(i);
            if (i < 4) g.fill(x - 2, y - 2, x + 18, y + 18, i == 3 ? 0xff70d5bc : 0xffeabc64);
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xff191a2b);
            g.fill(x, y, x + 16, y + 16, open ? 0xff555777 : 0xff38384a);
            if (!open && !slot.hasItem()) {
                g.fill(x + 5, y + 3, x + 11, y + 8, 0xffd6b987);
                g.fill(x + 6, y + 4, x + 10, y + 7, 0xff38384a);
                g.fill(x + 4, y + 7, x + 12, y + 13, 0xffd6b987);
                g.fill(x + 7, y + 9, x + 9, y + 11, 0xff38384a);
            }
        }
    }

    @Override protected void extractLabels(GuiGraphicsExtractor g, int mx, int my) {}

    @Override protected void extractTooltip(GuiGraphicsExtractor g, int mx, int my) {
        if (hoveredSlot != null && hoveredSlot.index < 20 && !hoveredSlot.hasItem()) {
            int i = hoveredSlot.index;
            String key = !menu.unlocked(i) ? "locked" : i == 3 ? "flex" : i < 3 ? "active" : "storage";
            g.setTooltipForNextFrame(Component.translatable("menu.skill_gems." + key, i + 1), mx, my);
        } else super.extractTooltip(g, mx, my);
    }
}
