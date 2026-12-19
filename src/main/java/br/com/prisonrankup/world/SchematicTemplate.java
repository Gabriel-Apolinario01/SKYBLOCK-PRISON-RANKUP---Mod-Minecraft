package br.com.prisonrankup.world;

import java.io.*;
import java.security.*;
import java.util.*;
import java.util.concurrent.*;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

/** Bounded asynchronous decoding; placement visits actual blocks instead of millions of air cells. */
public final class SchematicTemplate {
    private static final ExecutorService READER=Executors.newSingleThreadExecutor(r->{var t=new Thread(r,"deep-prison-schematics");t.setDaemon(true);return t;});
    private static final Map<String,CompletableFuture<SchematicTemplate>> CACHE=new LinkedHashMap<>(8,.75F,true);
    private final SchematicCatalog.Definition definition;
    private final String[] palette;
    private final int[] positions,states;
    private final int[] placementOrder;
    private final Map<Integer,CompoundTag> blockEntities;
    private BlockState[] resolved;
    private SchematicTemplate(SchematicCatalog.Definition definition,String[] palette,int[] positions,int[] states,Map<Integer,CompoundTag> blockEntities){
        this.definition=definition;this.palette=palette;this.positions=positions;this.states=states;this.blockEntities=blockEntities;
        // Keep each chunk together, while retaining the source order for provenance lookup.
        int width=definition.dimensions()[0],length=definition.dimensions()[2];
        long[] sorted=new long[positions.length];
        for(int i=0;i<positions.length;i++){int at=positions[i],chunk=(at%width>>4)+(at/width%length>>4)*64;sorted[i]=((long)chunk<<32)|i;}
        Arrays.sort(sorted);placementOrder=new int[sorted.length];for(int i=0;i<sorted.length;i++)placementOrder[i]=(int)sorted[i];
    }
    public static synchronized CompletableFuture<SchematicTemplate> request(String id){
        var existing=CACHE.get(id);if(existing!=null)return existing;
        var pending=CompletableFuture.supplyAsync(()->read(SchematicCatalog.get(id)),READER);CACHE.put(id,pending);
        if(CACHE.size()>4){var iterator=CACHE.entrySet().iterator();while(CACHE.size()>4&&iterator.hasNext()){var entry=iterator.next();if(entry.getValue().isDone()&&!entry.getKey().equals(id))iterator.remove();}}
        return pending;
    }
    private static SchematicTemplate read(SchematicCatalog.Definition def){
        try(var input=SchematicCatalog.stream(def.file())){
            byte[] bytes=input.readNBytes(4*1024*1024+1);if(bytes.length>4*1024*1024)throw new IOException("Schematic compressed size exceeds limit.");
            String hash=HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            if(!hash.equals(def.sha256()))throw new IOException("Schematic checksum mismatch: "+def.id());
            var root=NbtIo.readCompressed(new ByteArrayInputStream(bytes),NbtAccounter.create(128L*1024*1024));
            if(root.contains("Schematic"))root=root.getCompoundOrEmpty("Schematic");
            if(root.getIntOr("Version",0)!=3||root.getIntOr("DataVersion",0)!=4903)throw new IOException("Unsupported schematic version.");
            int width=root.getShortOr("Width",(short)0)&65535,height=root.getShortOr("Height",(short)0)&65535,length=root.getShortOr("Length",(short)0)&65535;
            if(!Arrays.equals(new int[]{width,height,length},def.dimensions()))throw new IOException("Schematic bounds differ from manifest.");
            int volume=Math.multiplyExact(Math.multiplyExact(width,height),length);if(volume<1||volume>20_000_000)throw new IOException("Schematic volume exceeds limit.");
            var blocks=root.getCompoundOrEmpty("Blocks");var nbtPalette=blocks.getCompoundOrEmpty("Palette");
            if(nbtPalette.size()<1||nbtPalette.size()>8192)throw new IOException("Invalid palette size.");
            String[] palette=new String[nbtPalette.size()];
            for(String state:nbtPalette.keySet()){int id=nbtPalette.getIntOr(state,-1);if(id<0||id>=palette.length||palette[id]!=null)throw new IOException("Invalid palette ID.");palette[id]=state;}
            Set<Integer> markers=new HashSet<>();for(var m:def.markers()){var p=m.position();markers.add(p[0]+p[2]*width+p[1]*width*length);}
            int[] positions=new int[def.nonAir()],states=new int[def.nonAir()];int count=0,index=0,value=0,shift=0;
            for(byte raw:blocks.getByteArray("Data").orElseThrow()){
                int b=raw&255;value|=(b&127)<<shift;
                if((b&128)!=0){shift+=7;if(shift>28)throw new IOException("Invalid palette varint.");continue;}
                if(value<0||value>=palette.length||index>=volume)throw new IOException("Invalid block index.");
                String state=palette[value];
                if(markers.contains(index)&&!state.contains("sign["))throw new IOException("Marker no longer points at a sign.");
                if(!markers.contains(index)&&!Set.of("minecraft:air","minecraft:cave_air","minecraft:void_air").contains(state)){
                    if(count>=positions.length)throw new IOException("Non-air count exceeds manifest.");positions[count]=index;states[count++]=value;
                }
                index++;value=shift=0;
            }
            if(index!=volume||shift!=0||count!=def.nonAir()-markers.size())throw new IOException("Schematic block count mismatch.");
            if(!root.getListOrEmpty("Entities").isEmpty())throw new IOException("Unexpected embedded entities require explicit import rules.");
            Map<Integer,CompoundTag> entities=new HashMap<>();
            for(Tag tag:blocks.getListOrEmpty("BlockEntities")){
                if(!(tag instanceof CompoundTag entity))throw new IOException("Invalid block entity.");
                int[] p=entity.getIntArray("Pos").orElseThrow();if(p.length!=3)throw new IOException("Invalid block entity position.");
                int at=p[0]+p[2]*width+p[1]*width*length;if(markers.contains(at))continue;
                var data=entity.getCompoundOrEmpty("Data").copy();data.putString("id",entity.getStringOr("Id",""));entities.put(at,data);
            }
            return new SchematicTemplate(def,palette,Arrays.copyOf(positions,count),Arrays.copyOf(states,count),entities);
        }catch(Exception ex){throw new IllegalStateException("Cannot import "+def.id()+": "+ex.getMessage(),ex);}
    }
    public int size(){return positions.length;}
    public boolean matchesState(int cursor, BlockState state) { return resolved[states[placementOrder[cursor]]].equals(state); }
    public boolean originalAir(BlockPos local){
        int width=definition.dimensions()[0],length=definition.dimensions()[2];
        return Arrays.binarySearch(positions,local.getX()+local.getZ()*width+local.getY()*width*length)<0;
    }
    public BlockPos position(int cursor,BlockPos origin){int index=positions[placementOrder[cursor]],width=definition.dimensions()[0],length=definition.dimensions()[2];return origin.offset(index%width,index/(width*length),index/width%length);}
    public void resolve(ServerLevel level){
        if(resolved!=null)return;
        BlockState[] result=new BlockState[palette.length];
        try{for(int i=0;i<palette.length;i++)result[i]=BlockStateParser.parseForBlock(level.holderLookup(Registries.BLOCK),palette[i],false).blockState();}
        catch(com.mojang.brigadier.exceptions.CommandSyntaxException ex){throw new IllegalStateException("Schematic references an unavailable block state.",ex);}
        resolved=result;
    }
    public void place(ServerLevel level,int cursor,BlockPos origin){
        BlockPos pos=position(cursor,origin);int source=placementOrder[cursor];var state=resolved[states[source]];
        // Exact facing and connection properties already exist in the schematic. Do not update unfinished neighbors.
        if(!level.getBlockState(pos).equals(state))level.setBlock(pos,state,2|16|32);
        var nbt=blockEntities.get(positions[source]);
        if(nbt!=null){var entity=level.getBlockEntity(pos);if(entity==null)throw new IllegalStateException("Missing block entity at "+pos);var copy=nbt.copy();copy.putInt("x",pos.getX());copy.putInt("y",pos.getY());copy.putInt("z",pos.getZ());br.com.prisonrankup.compat.EntityNbt.loadBlock(entity,copy);entity.setChanged();}
    }
}
