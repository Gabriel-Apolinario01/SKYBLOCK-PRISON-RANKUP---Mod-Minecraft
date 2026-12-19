package br.com.prisonrankup.world;
import net.minecraft.gametest.framework.GameTestHelper;
public final class AllMinesGameTests {
    @br.com.prisonrankup.compat.DeepTest(template="empty",timeoutTicks=24000,batch="prison_all_mines")
    public static void everyRankHasItsSuppliedBuildAndSafeEntrance(GameTestHelper h) {
        var level=PrisonWorld.level(h.getLevel().getServer());var data=SchematicWorldData.get(level);
        h.assertTrue(PrisonWorld.MINES.size()==18,"Only A-R mines are active");
        for(var mine:PrisonWorld.MINES){
            data.request("mine:"+mine.rank());
            var old=data.mines.get(mine.rank());
            if(old!=null){old.cursor=0;old.natural.clear();old.cycle++;}
        }
        int[] checked={0};
        h.onEachTick(()->{
            if(checked[0]>=18)return;
            var mine=PrisonWorld.MINES.get(checked[0]);var job=data.jobs.get("mine:"+mine.rank());
            h.assertTrue(job.error.isEmpty(),"Generation error: "+job.error);
            var state=data.mines.get(mine.rank());
            if(!job.complete||state==null||state.cursor!=-1)return;
            var future=SchematicTemplate.request(SchematicCatalog.mine(mine.rank()).id());if(!future.isDone())return;
            var template=future.join();template.resolve(level);var feet=mine.spawn();
            h.assertTrue(!level.getBlockState(feet.below()).getCollisionShape(level,feet.below()).isEmpty()&&level.isEmptyBlock(feet)&&level.isEmptyBlock(feet.above()),"Safe mine arrival "+mine.rank());
            int natural=0,protectedCount=0;
            for(int i=0;i<mine.volume();i++) {
                var pos=mine.position(i);
                h.assertTrue(mine.index(pos)==i&&PrisonWorld.mineAt(pos)==mine,"Rectangular mine index mapping");
                boolean air=template.originalAir(pos.subtract(mine.origin()));
                h.assertTrue(PrisonWorld.canMine(level,pos)==air,"Only original pit air becomes reward blocks: "+pos);
                if(air)natural++;else protectedCount++;
            }
            h.assertTrue(natural>20000&&protectedCount>1000,"Real mine volume, ladders, lights and supports are preserved");
            var restored=SchematicWorldData.load(data.save());
            h.assertTrue(restored.ready("mine:"+mine.rank())&&restored.mines.get(mine.rank()).natural.equals(state.natural),"Generation identity and provenance survive reload");
            data.request("mine:"+mine.rank());h.assertTrue(data.jobs.get("mine:"+mine.rank())==job,"Repeated visits do not rebuild a completed mine");
            System.out.println("DEEP_MINE_06: "+(char)('A'+mine.rank())+" natural="+natural+" protected="+protectedCount+" workMs="+job.workNanos/1_000_000);
            if(++checked[0]==18)h.succeed();
        });
    }
}
