package br.com.prisonrankup.world;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Revision 8: journal each addition/removal before mutation; preserve conflicts and inventory. */
final class DeepUpgrade extends SavedData {
    final CompoundTag entries=new CompoundTag(),conflicts=new CompoundTag();
    static DeepUpgrade get(ServerLevel l){return l.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_deep_backup_8",DeepUpgrade::new,DeepUpgrade::load,data->data.save(new CompoundTag())));}
    static DeepUpgrade load(CompoundTag n){var d=new DeepUpgrade();d.entries.merge(n.getCompoundOrEmpty("entries"));d.conflicts.merge(n.getCompoundOrEmpty("conflicts"));return d;}
    public CompoundTag save(CompoundTag n){n.put("entries",entries.copy());n.put("conflicts",conflicts.copy());return n;}
    static int cells(String key){if(key.startsWith("deep_finish:"))return 53*53*8;if(key.equals("deep_hub"))return 113*113*32;int id=Integer.parseInt(key.substring(key.indexOf(':')+1));return key.startsWith("deep_road:")?new RoadRefinement(id).length*13*12:key.startsWith("deep_mine:")?33*33*11:123*53*18;}
    static int volume(String key){return cells(key)*3;}
    static BlockPos position(String key,int i){
        if(key.equals("deep_hub"))return new BlockPos(i%113-56,78+i/(113*113),i/113%113-56);
        int id=Integer.parseInt(key.substring(key.indexOf(':')+1));
        if(key.startsWith("deep_finish:"))return new BlockPos(i%53-26,79+i/(53*53),PrisonWorld.plotBaseZ(id)+i/53%53-26);
        if(key.startsWith("deep_road:")){var r=new RoadRefinement(id);return new BlockPos(r.start+i%r.length,78+i/(r.length*13),i/r.length%13-6);}
        if(key.startsWith("deep_mine:"))return new BlockPos(PrisonWorld.MINES.get(id).centerX()+i%33-16,79+i/(33*33),i/33%33-16);
        return new BlockPos(i%123-26,78+i/(123*53),PrisonWorld.plotBaseZ(id)+i/123%53-26);
    }
    static void place(ServerLevel level,String type,int cursor){
        int count=cells(type),phase=cursor/count;var pos=position(type,cursor%count);int id=type.contains(":")?Integer.parseInt(type.substring(type.indexOf(':')+1)):0;
        if(type.startsWith("deep_road:")&&pos.getX()<=56)return;
        // Neither mining provenance nor the illuminated letters are part of decoration migration.
        if(type.startsWith("deep_mine:")&&(PrisonWorld.mineAt(pos)!=null||pos.getX()==PrisonWorld.MINES.get(id).centerX()-16&&pos.getY()>=85))return;
        var data=get(level);String key=type+"/"+pos.asLong();
        if(phase==2){GeneratedConnections.repair(level,pos);return;}
        if(phase==0){
            BlockState before,after;
            if(type.equals("deep_hub")){
                before=FantasyHub.block(pos);after=DeepHub.block(pos);
            }else if(type.startsWith("deep_road:")){
                before=FantasyRoutes.road(id,pos);after=before;
            }else if(type.startsWith("deep_mine:")){
                before=FantasyRoutes.mineAfter(id,pos);after=before;
                int x=pos.getX()-PrisonWorld.MINES.get(id).centerX(),z=pos.getZ(),y=pos.getY();
                if((Math.abs(x)==16||Math.abs(z)==16)&&!(Math.abs(x)==16&&Math.abs(z)<=2)&&y>=80&&y<=82)after=(y==80?FantasyRoutes.stone(id):Blocks.STONE_BRICK_WALL).defaultBlockState();
            }else {
                var local=pos.offset(0,0,-PrisonWorld.plotBaseZ(id));
                before=Math.abs(local.getX())<=26?new PrisonBlueprint("plot:"+id).plot(local.getX(),local.getY(),local.getZ()):null;
                if(before!=null)before=FantasyRoutes.plotAfter(local,before);
                after=DeepPlot.block(local,before);
                if(type.startsWith("deep_finish:")){before=after;after=PlotFinish.block(local,before,br.com.prisonrankup.boss.BossSavedData.get(level.getServer()).legacyEncounter(id));}
            }
            if(before==null)before=Blocks.AIR.defaultBlockState();if(after==null)after=Blocks.AIR.defaultBlockState();if(before.equals(after))return;
            var actual=level.getBlockState(pos);var be=level.getBlockEntity(pos);
            if(actual.getBlock()!=before.getBlock()||be!=null&&(!(be instanceof net.minecraft.world.level.block.entity.SignBlockEntity)&&(!(be instanceof net.minecraft.world.Container c)||!c.isEmpty()))){data.conflicts.putString(key,pos.toShortString());data.setDirty();return;}
            var e=new CompoundTag();e.put("before",NbtUtils.writeBlockState(actual));e.put("after",NbtUtils.writeBlockState(after));if(be!=null)e.put("blockEntity",be.saveWithFullMetadata(level.registryAccess()));data.entries.put(key,e);data.setDirty();
        }else{
            if(cursor==count)level.getDataStorage().saveAndJoin();if(!data.entries.contains(key))return;
            var e=data.entries.getCompoundOrEmpty(key);var reg=level.holderLookup(net.minecraft.core.registries.Registries.BLOCK);var before=NbtUtils.readBlockState(reg,e.getCompoundOrEmpty("before"));var after=NbtUtils.readBlockState(reg,e.getCompoundOrEmpty("after"));var be=level.getBlockEntity(pos);
            if(level.getBlockState(pos).equals(after))return;
            if(level.getBlockState(pos).getBlock()!=before.getBlock()||be!=null&&(!(be instanceof net.minecraft.world.level.block.entity.SignBlockEntity)&&(!(be instanceof net.minecraft.world.Container c)||!c.isEmpty()))){data.conflicts.putString(key,pos.toShortString());data.setDirty();return;}
            level.setBlock(pos,after,2);
        }
    }
    static java.util.List<String> report(ServerLevel l){var d=get(l);var lines=new java.util.ArrayList<String>();lines.add("Sky Prison revision 8 • preserved conflicts: "+d.conflicts.size());d.conflicts.keySet().stream().limit(12).forEach(k->lines.add(d.conflicts.getStringOr(k,"")));lines.add("Full before-deep8 backup is stored beside your saves.");return lines;}
}
