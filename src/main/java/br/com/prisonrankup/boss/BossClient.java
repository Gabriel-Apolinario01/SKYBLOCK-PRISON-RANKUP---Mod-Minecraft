package br.com.prisonrankup.boss;

import br.com.prisonrankup.PrisonRankup;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;

@net.neoforged.fml.common.EventBusSubscriber(modid = PrisonRankup.MODID, value = Dist.CLIENT)
public final class BossClient {
    private BossClient() {}
    @SubscribeEvent public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(BossManager.GOBLIN_KING.get(), EncounterRenderer::new);
        event.registerEntityRenderer(BossManager.DAMAGE_NUMBER.get(),net.minecraft.client.renderer.entity.ArmorStandRenderer::new);
        event.registerEntityRenderer(br.com.prisonrankup.npc.NpcServices.TYPE.get(),net.minecraft.client.renderer.entity.VillagerRenderer::new);
    }
    private static final class EncounterState extends net.minecraft.client.renderer.entity.state.ZombieRenderState {
        net.minecraft.resources.Identifier texture;
        float encounterScale=1;
    }
    private static final class EncounterRenderer extends ZombieRenderer {
        EncounterRenderer(net.minecraft.client.renderer.entity.EntityRendererProvider.Context context){super(context);}
        @Override public net.minecraft.client.renderer.entity.state.ZombieRenderState createRenderState(){return new EncounterState();}
        @Override public void extractRenderState(net.minecraft.world.entity.monster.zombie.Zombie entity,net.minecraft.client.renderer.entity.state.ZombieRenderState state,float partial){
            super.extractRenderState(entity,state,partial);
            var encounter=(EncounterState)state;
            if(entity instanceof GoblinKingEntity boss){encounter.texture=br.com.prisonrankup.compat.Ids.of("prisonrankup","textures/entity/"+boss.kind().id()+".png");encounter.encounterScale=boss.kind().scale();}
        }
        @Override public net.minecraft.resources.Identifier getTextureLocation(net.minecraft.client.renderer.entity.state.ZombieRenderState state){return ((EncounterState)state).texture;}
        @Override protected void scale(net.minecraft.client.renderer.entity.state.ZombieRenderState state,com.mojang.blaze3d.vertex.PoseStack pose){float size=((EncounterState)state).encounterScale;pose.scale(size,size,size);super.scale(state,pose);}
    }
}
