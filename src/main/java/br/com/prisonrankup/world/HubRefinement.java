package br.com.prisonrankup.world;

import br.com.prisonrankup.npc.NpcServices;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.saveddata.SavedData;

/** Three bounded passes: record before/after, apply only matching originals, resolve connections. */
final class HubRefinement extends SavedData {
    static final int CELLS=65*65*24,VOLUME=CELLS*3;
    final CompoundTag changes=new CompoundTag(),conflicts=new CompoundTag();
    static HubRefinement get(ServerLevel l){return l.getDataStorage().computeIfAbsent(br.com.prisonrankup.compat.SaveTypes.of("prisonrankup_hub_upgrade_6",HubRefinement::new,HubRefinement::load,data->data.save(new CompoundTag())));}
    static HubRefinement load(CompoundTag t){var b=new HubRefinement();b.changes.merge(t.getCompoundOrEmpty("changes"));b.conflicts.merge(t.getCompoundOrEmpty("conflicts"));return b;}
    public CompoundTag save(CompoundTag t){t.put("changes",changes.copy());t.put("conflicts",conflicts.copy());return t;}
    static BlockPos position(int index){int i=index%CELLS;return new BlockPos(i%65-32,78+i/(65*65),i/65%65-32);}
    static void place(ServerLevel level,int cursor){
        var pos=position(cursor);var b=get(level);String key=Long.toString(pos.asLong());int phase=cursor/CELLS;
        if(phase==0){
            var before=expected(pos,false);var after=expected(pos,true);var actual=level.getBlockState(pos);
            if(before.equals(after))return;
            if(actual.getBlock()!=before.getBlock()||level.getBlockEntity(pos)!=null){b.conflicts.putString(key,pos.toShortString());b.setDirty();return;}
            var e=new CompoundTag();e.put("before",NbtUtils.writeBlockState(actual));e.put("after",NbtUtils.writeBlockState(after));b.changes.put(key,e);b.setDirty();
        }else if(phase==1){
            // Flush the entire planned journal before the first world mutation.
            if(cursor==CELLS)level.getDataStorage().saveAndJoin();
            if(!b.changes.contains(key))return;
            var e=b.changes.getCompoundOrEmpty(key);var registry=level.holderLookup(net.minecraft.core.registries.Registries.BLOCK);
            var before=NbtUtils.readBlockState(registry,e.getCompoundOrEmpty("before"));var after=NbtUtils.readBlockState(registry,e.getCompoundOrEmpty("after"));
            var actual=level.getBlockState(pos);
            if(actual.equals(after))return;
            if(actual.getBlock()!=before.getBlock()||level.getBlockEntity(pos)!=null){b.conflicts.putString(key,pos.toShortString());b.setDirty();return;}
            // Shapes are fixed in the final pass, after supports and both door halves exist.
            level.setBlock(pos,after,2);
        }else GeneratedConnections.repair(level,pos);
    }
    static BlockState expected(BlockPos p,boolean modern){
        int x=p.getX(),y=p.getY(),z=p.getZ();var state=HubDesign.block(x,y,z);
        for(var s:NpcServices.LEGACY){
            int dx=x-s.pos().getX(),dz=z-s.pos().getZ();
            var market=modern?stall(s,dx,y,dz):MarketStalls.legacyState(s,dx,y,dz);
            if(market!=null)state=market;
        }
        if(x==-22&&z==9&&y>=80&&y<=84)state=Blocks.AIR.defaultBlockState();
        if(!modern)return state;
        // Foundations and a flared entrance rail enclose the entire void-facing junction.
        if(y==78)return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        if(x>=29&&Math.abs(z)==4&&y>=80&&y<=82)return Blocks.IRON_BARS.defaultBlockState();
        if(x>=29&&Math.abs(z)==5&&y>=80&&y<=89)return (y==86?Blocks.CHISELED_DEEPSLATE:Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        // This is a secured cell wing, visibly closed by bars, not a false open entrance.
        if(Math.abs(x)<=5&&z>=17&&z<=26&&y>=80){
            if(y>=90)return Blocks.AIR.defaultBlockState();
            if(y==89)return Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
            if(Math.abs(x)==5)return (y==88?Blocks.CHISELED_STONE_BRICKS:Blocks.STONE_BRICKS).defaultBlockState();
            if(z==20&&y<=87)return Blocks.IRON_BARS.defaultBlockState();
            if(z==20&&y==88)return Blocks.CHISELED_DEEPSLATE.defaultBlockState();
        }
        // Real iron doors with solid jambs and a button on each side of every cell front.
        if(z==17&&Math.abs(x)>=6&&Math.abs(x)<=23&&y>=86&&y<=88)return Blocks.STONE_BRICKS.defaultBlockState();
        for(int door:new int[]{-21,-15,-9,9,15,21}){
            if(x==door&&z==17&&y>=80&&y<=82){
                if(y==82)return Blocks.IRON_BARS.defaultBlockState();
                return Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING,Direction.NORTH).setValue(DoorBlock.HALF,y==80?DoubleBlockHalf.LOWER:DoubleBlockHalf.UPPER).setValue(DoorBlock.HINGE,DoorHingeSide.LEFT);
            }
            if(x==door+1&&z==17&&y>=80&&y<=85)return Blocks.STONE_BRICKS.defaultBlockState();
            if(x==door+1&&(z==16||z==18)&&y==81)return Blocks.STONE_BUTTON.defaultBlockState().setValue(ButtonBlock.FACE,AttachFace.WALL).setValue(ButtonBlock.FACING,z==16?Direction.NORTH:Direction.SOUTH);
        }
        return state;
    }
    static java.util.List<String> report(ServerLevel level){var b=get(level);var lines=new java.util.ArrayList<String>();lines.add("Legacy revision 6 • preserved conflicts: "+b.conflicts.size());b.conflicts.keySet().stream().limit(12).forEach(k->lines.add("Preserved at "+b.conflicts.getStringOr(k,"")));lines.add("Full backup is stored in prisonrankup-backups beside your saves.");return lines;}
    static BlockState stall(NpcServices.Service s,int dx,int y,int dz){
        var front=s.front();int x=front.getStepZ()*dx-front.getStepX()*dz,z=front.getStepX()*dx+front.getStepZ()*dz;
        if(Math.abs(x)>2||z< -2||z>2||y<80||y>85)return null;
        BlockState state=null;boolean nature=java.util.Set.of("pets","farms").contains(s.id());
        var color=switch(s.id()){case "crates","prestige","enchants"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:purple_wool"));case "pets","farms"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:green_wool"));case "shop","supplies"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:orange_wool"));default->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cyan_wool"));};
        if(Math.abs(x)==2&&(z==-2||z==1)&&y<=84)state=Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState();
        if(y==85&&z<=1)state=(Math.floorMod(x,2)==0?color:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:white_wool"))).defaultBlockState();
        if(y==84&&z==2)state=color.defaultBlockState();
        if(y==80&&z==1&&Math.abs(x)<=1)state=Blocks.SPRUCE_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP);
        if(y==80&&z==-2&&Math.abs(x)<=1)state=MarketStalls.display(s.id());
        if(y==81&&z==-2&&x==-1)state=(nature?Blocks.FLOWERING_AZALEA:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:iron_chain"))).defaultBlockState();
        if(y==84&&z==0&&x==1)state=Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        if(state==null)return null;
        Rotation rotation=switch(front){case NORTH->Rotation.CLOCKWISE_180;case EAST->Rotation.COUNTERCLOCKWISE_90;case WEST->Rotation.CLOCKWISE_90;default->Rotation.NONE;};
        return state.rotate(rotation);
    }
}
