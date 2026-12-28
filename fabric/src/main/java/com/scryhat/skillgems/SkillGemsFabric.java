package com.scryhat.skillgems;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.EntityTrackingEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;

public final class SkillGemsFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        Platform.loaded = FabricLoader.getInstance()::isModLoaded;
        for (var attr : GemAttribute.values())
            attr.holder = Registry.registerForHolder(BuiltInRegistries.ATTRIBUTE, attr.id, attr.create());
        FabricDefaultAttributeRegistry.MODIFY.register(context -> context.modify(EntityTypes.PLAYER, (type, builder) -> {
            for (var attr : GemAttribute.values()) builder.add(attr.holder);
        }));
        var component = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, SkillGems.id("skill_id"),
                DataComponentType.<Identifier>builder().persistent(Identifier.CODEC)
                        .networkSynchronized(Identifier.STREAM_CODEC).build());
        SkillGems.component = () -> component;
        var id = SkillGems.id("skill_gem");
        Registry.register(BuiltInRegistries.ITEM, id,
                new SkillGems.Gem(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id))));
        var menu = Registry.register(BuiltInRegistries.MENU, SkillGems.id("gems"),
                new MenuType<GemMenu>(GemMenu::new, FeatureFlags.VANILLA_SET));
        SkillGems.menu = () -> menu;
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) -> GemMenu.register(dispatcher));
        PayloadTypeRegistry.clientboundPlay().register(Snapshot.TYPE, Snapshot.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(CleaveSwing.TYPE, CleaveSwing.CODEC);
        PayloadTypeRegistry.clientboundPlay().register(PowerShotFlight.TYPE, PowerShotFlight.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(CancelPowerShot.TYPE, CancelPowerShot.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(CancelPowerShot.TYPE, (packet, context) ->
                context.server().execute(() -> PowerShot.cancel(context.player())));
        EntityTrackingEvents.START_TRACKING.register((entity, player) -> {
            var flight = PowerShotFlight.tracking(entity);
            if (flight != null) ServerPlayNetworking.send(player, flight);
        });
        GemCasting.register();
    }
}
