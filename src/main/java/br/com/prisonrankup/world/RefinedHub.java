package br.com.prisonrankup.world;

import br.com.prisonrankup.npc.NpcServices;
import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.*;

/** Original guild citadel: a centered compass court, arcaded service halls and corner spires. */
final class RefinedHub {
    static BlockState stone(int x,int y,int z){return (Math.floorMod(x*7+y*11+z*3,19)==0?Blocks.MOSSY_STONE_BRICKS:Math.floorMod(x+y+z,13)==0?Blocks.CRACKED_STONE_BRICKS:Blocks.STONE_BRICKS).defaultBlockState();}
    public static BlockState block(BlockPos p){
        int x=p.getX(),y=p.getY(),z=p.getZ(),ax=Math.abs(x),az=Math.abs(z);
        if(ax>56||az>56||ax+az>106)return Blocks.AIR.defaultBlockState();
        boolean edge=ax==56||az==56||ax+az==106;
        if(y==78)return Blocks.COBBLED_DEEPSLATE.defaultBlockState();
        if(y==79){
            int circle=x*x+z*z;boolean axes=ax<=4||az<=4, ring=circle>=240&&circle<=340;
            if(edge)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            if(circle<=64)return ((ax==az||ax==0||az==0)?Blocks.POLISHED_DIORITE:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:purple_terracotta"))).defaultBlockState();
            if(ax==5||az==5||circle>=225&&circle<240||circle>340&&circle<370)return Blocks.SMOOTH_STONE.defaultBlockState();
            if(!axes&&!ring&&ax>=8&&ax<=23&&az>=8&&az<=21)return Blocks.GRASS_BLOCK.defaultBlockState();
            return axes||ring?stone(x,y,z):Blocks.ANDESITE.defaultBlockState();
        }
        if(edge&&!(x==56&&az<=4)&&y<=82)return y==82?Blocks.STONE_BRICK_WALL.defaultBlockState():stone(x,y,z);
        // Circular low plinth at the actual origin; arrivals stand on the unobstructed south approach.
        int r2=x*x+z*z;
        if(y==80&&r2>=25&&r2<=40)return Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
        
        
        
        for(int gx:new int[]{-19,19})for(int gz:new int[]{-17,17}){var tree=GuildTree.block(p,gx,gz);if(tree!=null)return tree;}
        if(y==80&&ax>=8&&ax<=23&&az>=8&&az<=21&&Math.floorMod(x*17+z*13,23)==0)return Blocks.ALLIUM.defaultBlockState();
        for(int lx:new int[]{-26,26})for(int lz:new int[]{-12,12}){var b=lamp(p,new BlockPos(lx,80,lz),lx<0?Direction.EAST:Direction.WEST);if(b!=null)return b;}
        for(int lx:new int[]{-12,12})for(int lz:new int[]{-24,24}){var b=lamp(p,new BlockPos(lx,80,lz),lz<0?Direction.SOUTH:Direction.NORTH);if(b!=null)return b;}
        // Four supported watch spires, with stepped roofs instead of floating light bars.
        for(int tx:new int[]{-47,47})for(int tz:new int[]{-47,47}){
            int dx=Math.abs(x-tx),dz=Math.abs(z-tz),m=Math.max(dx,dz);
            if(m>4)continue;
            if(y<=97){if(m==4)return (y==80||y==91||y==97?Blocks.POLISHED_DEEPSLATE:dx==4&&dz==4?Blocks.POLISHED_DIORITE:Blocks.STONE_BRICKS).defaultBlockState();if(y==96)return Blocks.SPRUCE_PLANKS.defaultBlockState();}
            if(y>=98&&y<=106&&m<=Math.max(0,4-(y-98)/2))return Blocks.DARK_PRISMARINE.defaultBlockState();
            if(y==107&&m==0)return Blocks.LANTERN.defaultBlockState();
        }
        if(x>=30&&x<=56&&az<=4){
            if(x>=50&&x<=52&&y>=88-az/2&&y<=88)return stone(x,y,z);
            if(y<=87)return Blocks.AIR.defaultBlockState();
        }
        if(x>=50&&x<=52&&az==5&&y<=86)return (y==80?Blocks.POLISHED_ANDESITE:Blocks.QUARTZ_PILLAR).defaultBlockState();
        if(x==50&&az<=5&&y>=89&&y<=93)return (az==5||y==89||y==93?Blocks.DARK_OAK_LOG:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cyan_terracotta"))).defaultBlockState();
        // A closed, supported northern heraldic facade fills the former Storage station.
        if(ax<=8&&z>=-43&&z<=-36){
            if(z==-43&&y<=96)return stone(x,y,z);
            if(ax==7&&y<=95)return Blocks.QUARTZ_PILLAR.defaultBlockState();
            if(z==-36&&y>=91&&y<=95)return (y==91||y==95||ax==8?Blocks.DARK_OAK_LOG:net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:purple_terracotta"))).defaultBlockState();
            if(y==96)return Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState();
        }
        for(var s:NpcServices.REVISION9){var b=hall(s,p);if(b!=null)return b;}
        // Curtain walls frame the service ring while leaving the east mine road open.
        if((ax==53||az==53)&&!(x==53&&az<=4)&&y<=90){
            if(y==90&&Math.floorMod(x+z,3)==0)return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            if(y<=88)return y==87?Blocks.SMOOTH_STONE.defaultBlockState():stone(x,y,z);
        }
        return Blocks.AIR.defaultBlockState();
    }
    static BlockState lamp(BlockPos p,BlockPos base,Direction direction){
        int dx=p.getX()-base.getX(),dz=p.getZ()-base.getZ(),y=p.getY();int u=direction.getStepX()*dx+direction.getStepZ()*dz,v=direction.getStepZ()*dx-direction.getStepX()*dz;
        if(v!=0)return null;
        if(u==0&&y<=83)return (y==80?Blocks.CHISELED_STONE_BRICKS:Blocks.STONE_BRICK_WALL).defaultBlockState();
        if(u>=0&&u<=2&&y==85)return Blocks.DARK_OAK_SLAB.defaultBlockState();
        if(u==0&&y==84)return Blocks.DARK_OAK_FENCE.defaultBlockState();
        if(u==2&&y==84)return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        return null;
    }
    static BlockState hall(NpcServices.Service s,BlockPos p){
        var f=s.front();int dx=p.getX()-s.pos().getX(),dz=p.getZ()-s.pos().getZ(),x=f.getStepZ()*dx-f.getStepX()*dz,z=f.getStepX()*dx+f.getStepZ()*dz,y=p.getY(),a=Math.abs(x);
        if(a>8||z< -10||z>3||y<80||y>102)return null;
        Block accent=switch(s.id()){case "farms","pets","plot"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:green_terracotta"));case "crates","prestige","enchants"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:purple_terracotta"));case "bosses","spawners","swords"->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:red_terracotta"));default->net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:cyan_terracotta"));};
        BlockState b=null;
        if(y==80&&z==-8&&a<=5)b=Blocks.SPRUCE_PLANKS.defaultBlockState();
        if(z==-4&&y==80&&a==5)b=Blocks.BARREL.defaultBlockState();
        if(z==-9&&y>=81&&y<=83&&a==4)b=Blocks.BOOKSHELF.defaultBlockState();
        if((a>=7||z==-10)&&y<=96)b=stone(x,y,z);
        if((a==7||z==-10)&&y==88)b=Blocks.POLISHED_ANDESITE.defaultBlockState();
        if(z==-10&&a<=5&&y>=90&&y<=94)b=Blocks.SPRUCE_PLANKS.defaultBlockState();
        if(z==2&&a==7&&y<=95)b=Blocks.SMOOTH_QUARTZ.defaultBlockState();
        if((a==6&&(z==2||z==-7))&&y<=94)b=(y==80||y==90||y==94?Blocks.SMOOTH_QUARTZ:Blocks.QUARTZ_PILLAR).defaultBlockState();
        int arch=94-(a>=5?3:a>=3?1:0);
        if(z==2&&a<=6&&(y==arch||y==arch+1))b=Blocks.SMOOTH_QUARTZ.defaultBlockState();
        if(z==2&&a>=3&&y==95)b=accent.defaultBlockState();
        if(y==96&&z>=-10)b=Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        int roof=101-a/2;
        if(y>=97&&y<roof&&(z==-10||z==2))b=Blocks.SPRUCE_PLANKS.defaultBlockState();
        if(y==roof&&z<=3)b=(a==0?Blocks.DEEPSLATE_TILE_SLAB:Blocks.DEEPSLATE_TILE_STAIRS).defaultBlockState();
        if(y==roof&&a>0&&z<=3)b=b.setValue(StairBlock.FACING,x<0?Direction.EAST:Direction.WEST);
        if(y==97&&a>=7)b=Blocks.DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.HALF,Half.TOP).setValue(StairBlock.FACING,x<0?Direction.WEST:Direction.EAST);
        if(z==1&&y==80&&a<=2)b=Blocks.DARK_OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE,SlabType.TOP);
        if(z==-3&&y==80&&a<=3)b=FantasyHub.station(s,f.getStepZ()*x+f.getStepX()*z,y,-f.getStepX()*x+f.getStepZ()*z);
        if(z==-7&&y>=82&&y<=87&&a<=4)b=accent.defaultBlockState();
        if(z==1&&a==4&&y==89)b=Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true);
        if(z==1&&a==4&&y>=90&&y<=93)b=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:iron_chain")).defaultBlockState();
        // Labels are mounted on this framed signboard, below the eaves.
        if(z==3&&y>=91&&y<=95&&a<=5)b=(y==91||y==95||a==5?Blocks.DARK_OAK_LOG:accent).defaultBlockState();
        return b==null?null:b.rotate(switch(f){case NORTH->Rotation.CLOCKWISE_180;case EAST->Rotation.COUNTERCLOCKWISE_90;case WEST->Rotation.CLOCKWISE_90;default->Rotation.NONE;});
    }
}
