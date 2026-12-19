package br.com.prisonrankup.world;

import com.google.gson.Gson;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import net.minecraft.core.BlockPos;

/** Validated, versioned marker coordinates from the player's original schematic signs. */
public final class SchematicCatalog {
    public record Marker(String id,String role,int[] position,float yaw) {
        public BlockPos local(){return new BlockPos(position[0],position[1],position[2]);}
    }
    public record Definition(String id,String file,String sha256,int[] dimensions,int dataVersion,int nonAir,List<Marker> markers,int[] pitMin,int[] pitMax,int[] arrival,float arrivalYaw) {
        public Marker marker(String id,String role){return markers.stream().filter(m->m.id.equals(id)&&m.role.equals(role)).findFirst().orElseThrow(()->new IllegalStateException("Missing "+role+" marker: "+id));}
        public BlockPos mineArrival(){return new BlockPos(arrival[0],arrival[1],arrival[2]);}
    }
    private static final Map<String,Definition> DEFINITIONS;
    static {
        try(var input=stream("manifest.json");var reader=new InputStreamReader(input,StandardCharsets.UTF_8)){
            var values=new Gson().fromJson(reader,Definition[].class);var result=new LinkedHashMap<String,Definition>();
            for(var value:values){if(result.put(value.id,value)!=null)throw new IllegalStateException("Duplicate schematic ID");}
            if(result.size()!=22)throw new IllegalStateException("Sky Prison requires 22 validated schematics.");
            DEFINITIONS=Map.copyOf(result);
        }catch(IOException ex){throw new ExceptionInInitializerError(ex);}
    }
    static InputStream stream(String file){
        var stream=SchematicCatalog.class.getResourceAsStream("/data/prisonrankup/schematics/"+file);
        if(stream==null)throw new IllegalStateException("Missing embedded schematic: "+file);
        return stream;
    }
    public static Definition get(String id){var value=DEFINITIONS.get(id);if(value==null)throw new IllegalArgumentException("Unknown schematic: "+id);return value;}
    public static Definition mine(int rank){if(rank<0||rank>=18)throw new IllegalArgumentException("Mine must be A–R.");return get("mine_"+(char)('a'+rank));}
    // A new reserved area preserves the previous lobby when updating existing worlds.
    static final String PREVIOUS_LOBBY_HASH="f0b9ee9147f5c45722ed6c936afc4b0b2ae82dbd57220a366ddd820c75f45443";
    static final int PREVIOUS_LOBBY_SIZE=112540;
    public static BlockPos lobbyOrigin(){return new BlockPos(-117,64,-12413);}
    public static BlockPos lobbyArrival(){return lobbyOrigin().offset(get("lobby").marker("lobby","arrival").local());}
    public static float lobbyYaw(){return get("lobby").marker("lobby","arrival").yaw();}
    static boolean previousLobbyContains(BlockPos pos){return pos.getX()>=-80&&pos.getX()<=153&&pos.getZ()>=-4161&&pos.getZ()<=-4029&&pos.getY()>=27&&pos.getY()<=164;}
    public static BlockPos mineOrigin(int rank){return new BlockPos(4096+rank*4096,40,-8192);}
    public static BlockPos plotOrigin(int id){validatePlot(id);return new BlockPos(-8192-(id%512)*4096,-49,(id/512)*4096);}
    public static BlockPos islandOrigin(int id){validatePlot(id);return new BlockPos(-12000000+(id%512)*8192,70,-12000000+(id/512)*8192);}
    public static BlockPos arenaOrigin(int id){validatePlot(id);return new BlockPos(8192+(id%512)*4096,68,8192+(id/512)*4096);}
    private static void validatePlot(int id){if(id<0||id>200000)throw new IllegalArgumentException("Invalid Plot ID.");}
    public static BlockPos npc(String id){return lobbyOrigin().offset(get("lobby").marker(id,"npc").local());}
    public static BlockPos visitor(String id){return lobbyOrigin().offset(get("lobby").marker(id,"arrival").local());}
    public static float npcYaw(String id){return get("lobby").marker(id,"npc").yaw;}
    public static float visitorYaw(String id){return get("lobby").marker(id,"arrival").yaw;}
}
