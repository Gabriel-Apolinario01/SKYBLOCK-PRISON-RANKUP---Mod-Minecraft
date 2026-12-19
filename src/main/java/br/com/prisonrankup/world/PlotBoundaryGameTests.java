package br.com.prisonrankup.world;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.block.Blocks;

public final class PlotBoundaryGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=200,batch="plot_boundary")
    public static void existingPlotWallsReachFloorAndResumeWithoutTouchingInterior(GameTestHelper h) {
        var level=PrisonWorld.level(h.getLevel().getServer());int id=1301;
        var data=SchematicWorldData.get(level);String key="plot:"+id;data.request(key);
        var job=data.jobs.get(key);var def=SchematicCatalog.get("plot");job.checked=job.cursor=def.nonAir()-def.markers().size();job.complete=true;
        var positions=new java.util.HashSet<net.minecraft.core.BlockPos>();
        for(int i=0;i<PlotBoundary.VOLUME;i++) {
            var pos=PlotBoundary.position(id,i);positions.add(pos);
            level.setBlock(pos,i%2==0?Blocks.DIRT.defaultBlockState():Blocks.AIR.defaultBlockState(),2);
            if(i<PlotBoundary.PERIMETER){level.setBlock(pos.below(),Blocks.BEDROCK.defaultBlockState(),2);level.setBlock(pos.above(3),Blocks.BEDROCK.defaultBlockState(),2);}
        }
        h.assertTrue(positions.size()==648,"All four sides have exactly three missing rows, corners included once");
        var inside=SchematicCatalog.plotOrigin(id).offset(3,1,3);level.setBlock(inside,Blocks.DIAMOND_BLOCK.defaultBlockState(),2);
        var chest=inside.east();level.setBlock(chest,Blocks.CHEST.defaultBlockState(),2);
        ((net.minecraft.world.Container)level.getBlockEntity(chest)).setItem(0,new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND,7));
        PlotBoundary.tick(level,data,37,Long.MAX_VALUE);
        h.assertTrue(job.plotWallCursor==37,"Wall repair observes its work budget");
        var saved=data.save();var resumed=SchematicWorldData.load(saved);
        h.assertTrue(resumed.jobs.get(key).plotWallCursor==37,"Partial wall repair persists");
        level.getDataStorage().set(br.com.prisonrankup.compat.SaveTypes.of("schematic_world06",SchematicWorldData::new,SchematicWorldData::load,SchematicWorldData::save),resumed);
        h.succeedWhen(()->{
            h.assertTrue(resumed.ready(key),"Waiting for complete bedrock wall");
            for(var pos:positions)h.assertTrue(level.getBlockState(pos).is(Blocks.BEDROCK),"Continuous bedrock at "+pos);
            for(int i=0;i<PlotBoundary.PERIMETER;i++){var pos=PlotBoundary.position(id,i);h.assertTrue(level.getBlockState(pos.below()).is(Blocks.BEDROCK)&&level.getBlockState(pos.above(3)).is(Blocks.BEDROCK),"Wall joins existing floor and upper wall");}
            h.assertTrue(level.getBlockState(inside).is(Blocks.DIAMOND_BLOCK)&&((net.minecraft.world.Container)level.getBlockEntity(chest)).getItem(0).getCount()==7,"Interior blocks and stored items survive");
            h.assertTrue(SchematicWorldData.load(resumed.save()).ready(key),"Completed repair stays complete after reload");
        });
    }
}
