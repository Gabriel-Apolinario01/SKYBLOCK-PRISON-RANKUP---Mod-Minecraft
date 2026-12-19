package br.com.prisonrankup.world;

import net.minecraft.nbt.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.block.state.BlockState;

/** Only protected project infrastructure is touched. Containers are never replaced. */
final class MapUpgradeBackup extends SavedData {
    final CompoundTag changes=new CompoundTag();
    static MapUpgradeBackup get(ServerLevel level){return level.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_map_backup_4",MapUpgradeBackup::new,MapUpgradeBackup::load,data->data.save(new CompoundTag())));}
    static MapUpgradeBackup load(CompoundTag tag){var b=new MapUpgradeBackup();b.changes.merge(tag.getCompoundOrEmpty("changes"));return b;}
    static void place(ServerLevel level,BlockPos pos,BlockState next){
        var old=level.getBlockState(pos);if(old.equals(next)||level.getBlockEntity(pos)!=null)return;
        var backup=get(level);String key=Long.toString(pos.asLong());
        if(!old.isAir()||backup.changes.contains(key)){
            var entry=backup.changes.getCompoundOrEmpty(key);
            if(!entry.contains("before"))entry.put("before",NbtUtils.writeBlockState(old));
            entry.put("after",NbtUtils.writeBlockState(next));backup.changes.put(key,entry);backup.setDirty();
        }
        GeneratedConnections.place(level,pos,next);
    }
    public CompoundTag save(CompoundTag tag){tag.put("changes",changes.copy());return tag;}
}
