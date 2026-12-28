package com.scryhat.skillgems.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.scryhat.skillgems.client.CleaveVisuals;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandRenderer.class)
abstract class CleaveHandMixin {
    @Inject(method = "submitArmWithItem", at = @At("HEAD"), cancellable = true)
    private void sg$cleaveHand(AbstractClientPlayer player, float partial, float pitch, InteractionHand hand,
                               float attack, ItemStack held, float height, PoseStack pose, SubmitNodeCollector collector,
                               int light, CallbackInfo ci) {
        if (hand != InteractionHand.MAIN_HAND || player.isScoping()) return;
        var committed = CleaveVisuals.weapon(player, held);
        if (committed == held) return;
        var context = player.getMainArm() == HumanoidArm.RIGHT
                ? ItemDisplayContext.FIRST_PERSON_RIGHT_HAND : ItemDisplayContext.FIRST_PERSON_LEFT_HAND;
        pose.pushPose();
        CleaveVisuals.pose(player, pose, partial);
        ((ItemInHandRenderer) (Object) this).renderItem(player, committed, context, pose, collector, light);
        pose.popPose();
        ci.cancel();
    }
}
