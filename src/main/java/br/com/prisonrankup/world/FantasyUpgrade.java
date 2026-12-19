package br.com.prisonrankup.world;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/** Revision 7: journal each addition/removal before mutation; preserve conflicts and inventory. */
final class FantasyUpgrade extends SavedData {
    final CompoundTag entries=new CompoundTag(),conflicts=new CompoundTag();
    static FantasyUpgrade get(ServerLevel l){return l.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_fantasy_backup_7",FantasyUpgrade::new,FantasyUpgrade::load,data->data.save(new CompoundTag())));}
    static FantasyUpgrade load(CompoundTag n){var d=new FantasyUpgrade();d.entries.merge(n.getCompoundOrEmpty("entries"));d.conflicts.merge(n.getCompoundOrEmpty("conflicts"));return d;}
    public CompoundTag save(CompoundTag n){n.put("entries",entries.copy());n.put("conflicts",conflicts.copy());return n;}
    static int cells(String key){if(key.equals("fantasy_hub"))return 113*113*24;int id=Integer.parseInt(key.substring(key.indexOf(':')+1));return key.startsWith("fantasy_road:")?new RoadRefinement(id).length*13*12:key.startsWith("fantasy_mine:")?33*33*11:53*53*9;}
    static int volume(String key){return cells(key)*3;}
    static BlockPos position(String key,int i){
        if(key.equals("fantasy_hub"))return new BlockPos(i%113-56,78+i/(113*113),i/113%113-56);
        int id=Integer.parseInt(key.substring(key.indexOf(':')+1));
        if(key.startsWith("fantasy_road:")){var r=new RoadRefinement(id);return new BlockPos(r.start+i%r.length,78+i/(r.length*13),i/r.length%13-6);}
        if(key.startsWith("fantasy_mine:"))return new BlockPos(PrisonWorld.MINES.get(id).centerX()+i%33-16,79+i/(33*33),i/33%33-16);
        return new BlockPos(i%53-26,80+i/(53*53),PrisonWorld.plotBaseZ(id)+i/53%53-26);
    }
    static void place(ServerLevel level,String type,int cursor){
        int count=cells(type),phase=cursor/count;var pos=position(type,cursor%count);int id=type.contains(":")?Integer.parseInt(type.substring(type.indexOf(':')+1)):0;
        if(type.startsWith("fantasy_road:")&&pos.getX()<=56)return;
        // Neither mining provenance nor the illuminated letters are part of decoration migration.
        if(type.startsWith("fantasy_mine:")&&(PrisonWorld.mineAt(pos)!=null||pos.getX()==PrisonWorld.MINES.get(id).centerX()-16&&pos.getY()>=85))return;
        var data=get(level);String key=type+"/"+pos.asLong();
        if(phase==2){GeneratedConnections.repair(level,pos);return;}
        if(phase==0){
            BlockState before,after;
            if(type.equals("fantasy_hub")){
                // The old road remains responsible for the shared east approach.
                if(pos.getX()>32&&Math.abs(pos.getZ())<=6){var r=new RoadRefinement(0);int x=pos.getX()-r.start,y=pos.getY();before=y<=88?r.legacy(x+(pos.getZ()+6)*r.length+(y-78)*r.length*13):null;}
                else before=Math.abs(pos.getX())<=32&&Math.abs(pos.getZ())<=32?HubRefinement.expected(pos,true):null;
                after=FantasyHub.block(pos);
            }else if(type.startsWith("fantasy_road:")){
                var r=new RoadRefinement(id);before=pos.getY()<=88?r.legacy(cursor%count):null;after=FantasyRoutes.road(id,pos);
            }else if(type.startsWith("fantasy_mine:")){before=FantasyRoutes.mineBefore(id,pos);after=FantasyRoutes.mineAfter(id,pos);}
            else {var local=pos.offset(0,0,-PrisonWorld.plotBaseZ(id));before=new PrisonBlueprint("plot:"+id).plot(local.getX(),local.getY(),local.getZ());after=before==null?null:FantasyRoutes.plotAfter(local,before);}
            if(before==null)before=Blocks.AIR.defaultBlockState();if(after==null)after=Blocks.AIR.defaultBlockState();if(before.equals(after))return;
            var actual=level.getBlockState(pos);var be=level.getBlockEntity(pos);
            if(actual.getBlock()!=before.getBlock()||be!=null&&(!(be instanceof net.minecraft.world.Container c)||!c.isEmpty())){data.conflicts.putString(key,pos.toShortString());data.setDirty();return;}
            var e=new CompoundTag();e.put("before",NbtUtils.writeBlockState(actual));e.put("after",NbtUtils.writeBlockState(after));if(be!=null)e.put("blockEntity",be.saveWithFullMetadata(level.registryAccess()));data.entries.put(key,e);data.setDirty();
        }else{
            if(cursor==count)level.getDataStorage().saveAndJoin();if(!data.entries.contains(key))return;
            var e=data.entries.getCompoundOrEmpty(key);var reg=level.holderLookup(net.minecraft.core.registries.Registries.BLOCK);var before=NbtUtils.readBlockState(reg,e.getCompoundOrEmpty("before"));var after=NbtUtils.readBlockState(reg,e.getCompoundOrEmpty("after"));var be=level.getBlockEntity(pos);
            if(level.getBlockState(pos).equals(after))return;
            if(level.getBlockState(pos).getBlock()!=before.getBlock()||be!=null&&(!(be instanceof net.minecraft.world.Container c)||!c.isEmpty())){data.conflicts.putString(key,pos.toShortString());data.setDirty();return;}
            level.setBlock(pos,after,2);
        }
    }
    static java.util.List<String> report(ServerLevel l){var d=get(l);var lines=new java.util.ArrayList<String>();lines.add("Legacy revision 7 • preserved conflicts: "+d.conflicts.size());d.conflicts.keySet().stream().limit(12).forEach(k->lines.add(d.conflicts.getStringOr(k,"")));lines.add("Full before-map7 backup is stored beside your saves.");return lines;}
}
