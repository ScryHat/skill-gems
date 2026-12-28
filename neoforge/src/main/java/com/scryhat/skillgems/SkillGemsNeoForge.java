package com.scryhat.skillgems;

import net.neoforged.fml.common.Mod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityTypes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(SkillGems.MOD_ID)
public final class SkillGemsNeoForge {
    public SkillGemsNeoForge(IEventBus bus) {
        Platform.loaded = ModList.get()::isLoaded;
        var attributes = DeferredRegister.create(Registries.ATTRIBUTE, "skill_gems");
        for (var attr : GemAttribute.values()) attr.holder = attributes.register(attr.id.getPath(), attr::create);
        attributes.register(bus);
        bus.addListener((EntityAttributeModificationEvent event) -> {
            for (var attr : GemAttribute.values()) event.add(EntityTypes.PLAYER, attr.holder);
        });
        var components = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, "skill_gems");
        SkillGems.component = components.<Identifier>registerComponentType("skill_id",
                builder -> builder.persistent(Identifier.CODEC).networkSynchronized(Identifier.STREAM_CODEC));
        components.register(bus);
        var items = DeferredRegister.createItems("skill_gems");
        items.registerItem("skill_gem", SkillGems.Gem::new);
        items.register(bus);
        var menus = DeferredRegister.create(Registries.MENU, "skill_gems");
        SkillGems.menu = menus.register("gems", () -> IMenuTypeExtension.create((id, inv, buf) -> new GemMenu(id, inv)));
        menus.register(bus);
        NeoForge.EVENT_BUS.addListener((RegisterCommandsEvent event) -> GemMenu.register(event.getDispatcher()));
        NeoForge.EVENT_BUS.addListener((PlayerEvent.StartTracking event) -> {
            var flight = PowerShotFlight.tracking(event.getTarget());
            if (flight != null && event.getEntity() instanceof ServerPlayer player) PacketDistributor.sendToPlayer(player, flight);
        });
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(GemCasting::register));
        bus.addListener((RegisterPayloadHandlersEvent event) -> {
            var registrar = event.registrar("1");
            registrar.playToClient(Snapshot.TYPE, Snapshot.CODEC, (snap, ctx) ->
                    ctx.enqueueWork(() -> snap.receive(ctx.player())));
            registrar.playToClient(PowerShotFlight.TYPE, PowerShotFlight.CODEC, (flight, ctx) ->
                    ctx.enqueueWork(() -> flight.receive(ctx.player().level())));
            registrar.playToClient(CleaveSwing.TYPE, CleaveSwing.CODEC, (swing, ctx) ->
                    ctx.enqueueWork(() -> SkillGemsClient.swing(swing)));
            registrar.playToServer(CancelPowerShot.TYPE, CancelPowerShot.CODEC, (packet, ctx) ->
                    ctx.enqueueWork(() -> PowerShot.cancel((ServerPlayer) ctx.player())));
        });
        if (FMLEnvironment.getDist().isClient()) SkillGemsClient.register(bus);
    }
}
