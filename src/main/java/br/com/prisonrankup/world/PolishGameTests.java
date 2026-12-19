package br.com.prisonrankup.world;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.block.Blocks;



public final class PolishGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=100)
    public static void mineRouteRoofAndPlotWallRegression(GameTestHelper h){
        var tag=new net.minecraft.nbt.CompoundTag();var cursors=new net.minecraft.nbt.CompoundTag();
        for(String k:java.util.List.of("polish_plot:0","deep_finish:0","deep_plot:0","plot:0","fantasy_plot:0"))cursors.putInt(k,12);
        tag.put("structures",cursors);tag.putInt("mapRevision",9);
        var resumed=PrisonWorldData.load(tag);
        h.assertTrue(java.util.List.copyOf(resumed.structures.keySet()).equals(java.util.List.of("plot:0","fantasy_plot:0","deep_plot:0","deep_finish:0","polish_plot:0","polish_caps:0")),"Old saves resume migrations in dependency order");
        h.assertTrue(java.util.List.copyOf(PrisonWorldData.load(resumed.save(new net.minecraft.nbt.CompoundTag())).structures.keySet()).equals(java.util.List.copyOf(resumed.structures.keySet())),"New saves preserve their queue order");
        for(int x=1;x<=56;x++)for(int z=-2;z<=2;z++){
            var p=new BlockPos(x,80,z);
            // The low central ring remains as a walkable half-step.
            h.assertTrue(RefinedHub.block(p).isAir()||RefinedHub.block(p).is(Blocks.SMOOTH_QUARTZ_SLAB),"Open center-to-mines approach at "+p);
            h.assertTrue(RefinedHub.block(p.above()).isAir(),"Headroom along the entire east route");
        }
        h.assertTrue(RefinedHub.block(new BlockPos(0,82,0)).isAir(),"Center monument removed");
        for(int z=-24;z<=24;z++)if(Math.floorMod(z,4)<=1)h.assertTrue(CastlePlot.block(new BlockPos(-26,86,z),null,false).is(Blocks.STONE_BRICKS),"Every merlon sits on a full masonry block");
        for(var s:br.com.prisonrankup.npc.NpcServices.REVISION9){
            var rear=s.pos().relative(s.front(),-10);
            for(int y=91;y<=96;y++)h.assertTrue(!RefinedHub.block(new BlockPos(rear.getX(),y,rear.getZ())).isAir(),"Service rear wall must reach its roof: "+s.id());
        }
        var level=h.getLevel();String key="polish_plot:0";
        for(var local:java.util.List.of(new BlockPos(45,83,26),new BlockPos(26,85,0),new BlockPos(8,81,8),new BlockPos(-27,83,6))){
            var base=local.offset(0,0,PrisonWorld.plotBaseZ(0));
            var original=Math.abs(local.getX())<=26?new PrisonBlueprint("plot:0").plot(local.getX(),local.getY(),local.getZ()):null;
            var old=DeepPlot.block(local,original);if(Math.abs(local.getX())<=26)old=PlotFinish.block(local,old,false);
            level.setBlock(base,old==null?Blocks.AIR.defaultBlockState():old,3);
            int i=local.getX()+28+(local.getZ()+28)*125+(local.getY()-78)*125*57;
            for(int phase=0;phase<3;phase++)PolishUpgrade.place(level,key,i+phase*PolishUpgrade.cells(key));
            var expected=CastlePlot.block(local,old,false);h.assertTrue(level.getBlockState(base).getBlock()==expected.getBlock(),"Real journaled Plot update at "+local);
        }
        h.assertTrue(level.isEmptyBlock(new BlockPos(45,83,PrisonWorld.plotBaseZ(0)+26)),"No orphan wall along the void");
        h.assertTrue(level.getBlockState(new BlockPos(26,85,PrisonWorld.plotBaseZ(0))).isSolid(),"Gate merlons have a supported lintel");
        h.succeed();
    }
}
