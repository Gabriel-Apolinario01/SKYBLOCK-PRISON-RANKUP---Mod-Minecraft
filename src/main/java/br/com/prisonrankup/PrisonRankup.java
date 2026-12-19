package br.com.prisonrankup;

import net.neoforged.fml.common.Mod;

@Mod(PrisonRankup.MODID)
public final class PrisonRankup {
    public static final String MODID = "prisonrankup";
    public PrisonRankup(net.neoforged.bus.api.IEventBus bus, net.neoforged.fml.ModContainer container) {
        container.registerConfig(net.neoforged.fml.config.ModConfig.Type.CLIENT,br.com.prisonrankup.client.PrisonClientConfig.SPEC);
        br.com.prisonrankup.compat.DeepGameTestRegistry.register(bus);
        br.com.prisonrankup.game.PrisonItems.register(bus);
        br.com.prisonrankup.collection.PhysicalKeys.register(bus);
        br.com.prisonrankup.boss.BossManager.register(bus);
        br.com.prisonrankup.npc.NpcServices.register(bus);
        br.com.prisonrankup.equipment.EquipmentItems.register(bus);
        br.com.prisonrankup.network.PrisonNetwork.register(bus);
        br.com.prisonrankup.world.SchematicGeneration.register(bus);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(br.com.prisonrankup.game.GameEvents.class);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.register(br.com.prisonrankup.collection.PetVisuals.class);
    }
}
