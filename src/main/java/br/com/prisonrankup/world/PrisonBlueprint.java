package br.com.prisonrankup.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.state.BlockState;

/** Small deterministic blueprints: a cursor replaces a giant list of block edits. */
final class PrisonBlueprint {
    private final String kind;
    private final int id, centerX, centerZ, radius, minY, height, width, tier;
    PrisonBlueprint(String key) {
        String[] parts = key.split(":");
        kind = parts[0];
        id = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
        tier=parts.length>2?Integer.parseInt(parts[2]):1;
        centerX = (kind.equals("mine")||kind.equals("letter")) ? PrisonWorld.MINES.get(id).centerX() : 0;
        centerZ = kind.equals("plot")||kind.equals("extension") ? PrisonWorld.plotBaseZ(id) : 0;
        radius = kind.equals("hub") ? 32 : (kind.equals("mine")||kind.equals("letter")) ? 16 : kind.equals("extension")?26+5*(tier-1):26;
        minY = kind.equals("hub") ? 69 : kind.equals("letter")?85:kind.equals("mine") ? 64 : 78;
        height = kind.equals("hub") ? 32 : kind.equals("letter")?18: kind.equals("mine") ? 22 : kind.equals("extension")?4:10;
        width = radius * 2 + 1;
    }
    int volume() { return width * width * height; }
    void place(ServerLevel level, int cursor) {
        int x = cursor % width - radius;
        int z = cursor / width % width - radius;
        int y = minY + cursor / (width * width);
        BlockState block = switch (kind) {
            case "hub" -> hub(x, y, z);
            case "letter" -> letter(x,y,z);
            case "mine" -> mine(x, y, z);
            case "plot" -> plot(x, y, z);
            case "extension" -> extension(x,y,z);
            default -> throw new IllegalStateException("Unknown PRISON structure: " + kind);
        };
        if (block == null) return;
        BlockPos pos = new BlockPos(centerX + x, y, centerZ + z);
        // Only a new, protected structure has a running cursor. Completed plots never rerun.
        if(kind.equals("hub")&&level.getBlockEntity(pos) instanceof net.minecraft.world.Container)return;
        GeneratedConnections.place(level,pos,block);
        String[] lines = sign(x, y, z);
        if (lines != null && level.getBlockEntity(pos) instanceof SignBlockEntity entity) {
            SignText text = entity.getFrontText();
            for (int i = 0; i < Math.min(4, lines.length); i++) text = text.setMessage(i, Component.literal(lines[i]));
            entity.setText(text, true);
            entity.setText(text, false);
            entity.setWaxed(true);
        }
    }
    private BlockState extension(int x,int y,int z) {
        int edge=Math.max(Math.abs(x),Math.abs(z)),previous=radius-5;
        if(edge==previous&&x>=-2&&x<=2&&z==previous&&y>=80)return Blocks.AIR.defaultBlockState();
        if(edge<=previous||x>=27&&Math.abs(z)<=4)return null;
        if(y==78)return Blocks.BEDROCK.defaultBlockState();
        if(y==79)return (x>=-2&&x<=2?Blocks.STONE_BRICKS:Blocks.GRASS_BLOCK).defaultBlockState();
        if(edge==radius)return Blocks.OAK_FENCE.defaultBlockState();
        return null;
    }
    private BlockState hub(int x,int y,int z) { return HubDesign.block(x,y,z); }
    BlockState mine(int x, int y, int z) {
        int ax = Math.abs(x), az = Math.abs(z);
        if (sign(x, y, z) != null) return standingSign();
        if (y == 64) return Blocks.BEDROCK.defaultBlockState();
        if (y >= 65 && y <= 78 && (ax == 9 || az == 9) && ax <= 9 && az <= 9) {
            if (x == 9 && z == 0) return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);
            return trim();
        }
        if (x == 10 && z == 0 && y >= 65 && y <= 79) return trim();
        if (y == 79 && (ax > 8 || az > 8)) {
            if (x == 9 && z == 0) return Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST);
            return (ax == 10 || az == 10) ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:yellow_concrete")).defaultBlockState() : trim();
        }
        if ((ax == 16 || az == 16) && y >= 80 && y <= 82) {
            if (ax==16 && az<=2) return null;
            return Blocks.IRON_BARS.defaultBlockState();
        }
        // Gatehouse and material totems identify the quarry from the pedestrian road.
        if (ax==16 && az<=4 && y>=80 && y<=85) {
            if (az>=3 || y==85) return trim();
            return null;
        }
        if (ax == 13 && az == 13 && y >= 80 && y <= 84)
            return (y == 84 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE).defaultBlockState();
        if (y == 80 && z == 13 && ax <= 5) return PrisonWorld.MINES.get(id).material(ax * 47, 1);
        if (y == 83 && z == 14 && ax <= 6) return trim();
        return null;
    }
    private BlockState letter(int x,int y,int z) {
        if(x!=-16&&x!=-15)return null;
        if(z>=-7&&z<=6&&y>=85&&y<=102) {
            if(z==-7||z==6||y==85||y==102)return trim();
            boolean pixel=MineLetters.pixel(id,z+5,100-y);
            return (pixel?(x==-16?Blocks.SEA_LANTERN:Blocks.QUARTZ_BLOCK):net.minecraft.core.registries.BuiltInRegistries.BLOCK.getValue(br.com.prisonrankup.compat.Ids.of("minecraft:black_concrete"))).defaultBlockState();
        }
        return null;
    }
    private BlockState trim() {
        return switch (id / 5) {
            case 0 -> (id==0?Blocks.STRIPPED_OAK_LOG:id % 2 == 0 ? Blocks.STONE_BRICKS : Blocks.POLISHED_ANDESITE).defaultBlockState();
            case 1 -> Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            case 2 -> Blocks.PRISMARINE_BRICKS.defaultBlockState();
            case 3 -> Blocks.RED_NETHER_BRICKS.defaultBlockState();
            default -> Blocks.PURPUR_BLOCK.defaultBlockState();
        };
    }
    BlockState plot(int x, int y, int z) {
        int ax = Math.abs(x), az = Math.abs(z);
        if (sign(x, y, z) != null) return standingSign();
        if (y == 78) return Blocks.BEDROCK.defaultBlockState();
        if (y == 79) {
            if (x >= 8 && x <= 16 && z >= 8 && z <= 16)
                return (x == 8 || x == 16 || z == 8 || z == 16 ? Blocks.RED_NETHER_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS).defaultBlockState();
            if (x >= -16 && x <= -8 && z >= 8 && z <= 16)
                return x == -12 ? Blocks.WATER.defaultBlockState() : Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7);
            if (x >= -18 && x <= -6 && z >= -18 && z <= -6) return Blocks.POLISHED_ANDESITE.defaultBlockState();
            if (ax <= 1 || az <= 1) return Blocks.STONE_BRICKS.defaultBlockState();
            return (ax == 26 || az == 26 ? Blocks.STONE_BRICKS : Blocks.GRASS_BLOCK).defaultBlockState();
        }
        if (y == 80 && x >= -16 && x <= -8 && x != -12 && z >= 8 && z <= 16)
            return Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, 7);
        if ((ax == 26 || az == 26) && y <= 81) return Blocks.OAK_FENCE.defaultBlockState();
        if (ax == 23 && az == 23 && y <= 83)
            return (y == 83 ? Blocks.SEA_LANTERN : Blocks.STONE_BRICKS).defaultBlockState();
        if (x >= -18 && x <= -6 && z >= -18 && z <= -6) {
            if (y == 80 && z == -16) {
                if (x == -16) return Blocks.CHEST.defaultBlockState();
                if (x == -14) return Blocks.CRAFTING_TABLE.defaultBlockState();
                if (x == -12) return Blocks.FURNACE.defaultBlockState();
                if (x == -10) return Blocks.BARREL.defaultBlockState();
            }

        }
        if ((x == 8 || x == 16) && (z == 8 || z == 16) && y <= 82)
            return (y == 82 ? Blocks.LANTERN : Blocks.POLISHED_BLACKSTONE_BRICK_WALL).defaultBlockState();
        if (x == 16 && z == -14 && y <= 85) return Blocks.OAK_LOG.defaultBlockState();
        if (y >= 83 && y <= 86 && Math.abs(x - 16) + Math.abs(z + 14) <= (y == 86 ? 2 : 3))
            return Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        return null;
    }
    private BlockState standingSign() { return Blocks.OAK_SIGN.defaultBlockState().setValue(StandingSignBlock.ROTATION, 0); }
    private String[] sign(int x, int y, int z) {
        if (y != 80) return null;
        if (kind.equals("mine") && x == -4 && z == -12)
            return new String[]{"MINE " + (char) ('A' + id), PrisonWorld.MINES.get(id).name(), "/sell to sell", "/mine to leave"};
        if (kind.equals("mine") && x == -14 && z == -3)
            return new String[]{"MINE " + (char) ('A' + id), PrisonWorld.MINES.get(id).name(), "Requires Rank " + (char)('A'+id), "Enter from the walkway"};
        if (kind.equals("plot")) {
            if (x == -3 && z == -20) return new String[]{"YOUR PLOT", "Build and grow", "/prison menu", "/prison start"};
            if (x == 7 && z == 6) return new String[]{"BOSS ARENA", "Use your Ticket", "Goblin Slayer", "Right-click chest to open"};
            if (x == -17 && z == 6) return new String[]{"STARTER FARM", "Wheat and water", "Harvest and replant", "Building area"};
        }
        return null;
    }
}
