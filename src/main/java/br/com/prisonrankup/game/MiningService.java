package br.com.prisonrankup.game;

import br.com.prisonrankup.core.*;
import br.com.prisonrankup.data.PrisonData;
import br.com.prisonrankup.world.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.registries.BuiltInRegistries;
import java.util.*;

public final class MiningService {
    public static final int BLOCKS_PER_TICK = 64;
    private record Job(UUID player, int rank, Deque<BlockPos> positions) {}
    private static final Map<MinecraftServer, Deque<Job>> JOBS = new WeakHashMap<>();
    private static final Map<UUID, Long> NOTICE = new HashMap<>();
    private MiningService() {}
    public static boolean mine(ServerPlayer player, BlockPos pos, boolean manual) {
        ServerLevel level = player.level();
        Mine mine = PrisonWorld.mineAt(pos);
        if (mine == null || !PrisonWorld.canMine(level,pos) || !PrisonItems.valid(player,player.getMainHandItem())) return false;
        PrisonData data = PrisonData.get(level);
        PlayerProfile p = data.profile(player);
        if (p.rank < mine.rank() || !p.initialized || player.isCreative() || player.isSpectator()) return false;
        var block = level.getBlockState(pos);
        if(AutomationService.enabled(p,"auto_sell")&&Balance.usedCapacity(p)>=Balance.capacity(p))Economy.sell(p);
        String blockId=net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(block.getBlock()).toString();
        long baseValue=ResourcePrices.value(blockId,Balance.mineValue(mine.rank()) * Math.max(1, mine.value(block) / mine.baseValue()));
        if(AutomationService.enabled(p,"auto_smelt")&&(blockId.contains("iron_ore")||blockId.contains("gold_ore")||blockId.contains("copper_ore"))) {
            blockId=blockId.replace("deepslate_","").replace("nether_","").replace("_ore","_ingot");baseValue=Balance.scaled(baseValue,120,100);
        }
        int basicKeys=p.keys.getOrDefault("common",0);
        long beforeUnits=Balance.usedCapacity(p);
        if (!Economy.mine(p, mine.rank(), blockId,baseValue)) {
            if (manual && level.getGameTime() - NOTICE.getOrDefault(player.getUUID(), -100L) > 40) {
                NOTICE.put(player.getUUID(), level.getGameTime());
                GameActions.tell(player, "Backpack full. Use /sell. The block was kept.");
            }
            return false;
        }
        if(p.keys.getOrDefault("common",0)>basicKeys){
            GameActions.tell(player,"Found a Basic Key! Check your inventory.");
            level.playSound(null,player.blockPosition(),net.minecraft.sounds.SoundEvents.NOTE_BLOCK_CHIME.value(),net.minecraft.sounds.SoundSource.PLAYERS,.7F,1.4F);
        }
        PrisonWorld.consume(level, pos);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
        MiningNotices.add(player,blockId,Balance.usedCapacity(p)-beforeUnits);
        data.setDirty();
        PrisonItems.update(player.getMainHandItem(),p);
        if (manual) { br.com.prisonrankup.collection.PhysicalKeys.mined(player,mine.rank()); activate(player,p,mine,pos); }
        return true;
    }
    private static void activate(ServerPlayer player, PlayerProfile p, Mine mine, BlockPos origin) {
        long tick = player.level().getGameTime();
        for(String extra:List.of("coin_storm","lucky_miner")) {
            int lv=p.enchants.getOrDefault(extra,0);
            if(lv>0&&p.abilityCooldowns.getOrDefault(extra,0L)<=tick&&player.getRandom().nextInt(10000)<EnchantDescriptions.chance(extra,lv)){
                Economy.earnedReward(p,extra.equals("coin_storm")?Balance.multiply(Balance.mineValue(mine.rank()),10,"Coin Storm"):0,0,extra.equals("lucky_miner")?1:0);
                p.abilityCooldowns.put(extra,tick+100);player.level().sendParticles(ParticleTypes.HAPPY_VILLAGER,origin.getX(),origin.getY(),origin.getZ(),12,.7,.7,.7,.03);
                GameActions.tell(player,Balance.ENCHANTS.get(extra).name()+" activated!");
            }
        }
        var jobs = JOBS.computeIfAbsent(player.level().getServer(), ignored -> new ArrayDeque<>());
        if (jobs.stream().anyMatch(j -> j.player.equals(player.getUUID()))) return;
        for (String id : List.of("nuke","dragon_burst","layer_breaker","slicer","zeus","laser","meteor","jackhammer","explosive","ore_magnet")) {
            int level = p.enchants.getOrDefault(id,0);
            if (level == 0 || p.abilityCooldowns.getOrDefault(id,0L) > tick || player.getRandom().nextInt(10000) >= EnchantDescriptions.chance(id,level)) continue;
            LinkedHashSet<BlockPos> targets = new LinkedHashSet<>();
            switch (id) {
                case "jackhammer" -> { for (int y=mine.minimum().getY();y<=mine.maximum().getY();y++) targets.add(new BlockPos(origin.getX(),y,origin.getZ())); }
                case "laser" -> { for (int x=mine.minimum().getX();x<=mine.maximum().getX();x++) for (int y=0;y<2;y++) targets.add(new BlockPos(x,origin.getY()+y,origin.getZ())); }
                case "zeus" -> { for (int dx=-3;dx<=3;dx+=3) for (int y=mine.minimum().getY();y<=mine.maximum().getY();y++) targets.add(new BlockPos(origin.getX()+dx,y,origin.getZ())); }
                case "layer_breaker" -> { for (int x=mine.minimum().getX();x<=mine.maximum().getX();x++) for (int z=mine.minimum().getZ();z<=mine.maximum().getZ();z++) targets.add(new BlockPos(x,origin.getY(),z)); }
                case "slicer" -> {for(int y=mine.minimum().getY();y<=mine.maximum().getY();y++)for(int z=mine.minimum().getZ();z<=mine.maximum().getZ();z++)targets.add(new BlockPos(origin.getX(),y,z));}
                case "ore_magnet" -> {for(var direction:net.minecraft.core.Direction.values())for(int n=1;n<=Math.min(3,1+level/4);n++)targets.add(origin.relative(direction,n));}
                case "dragon_burst" -> {var direction=player.getDirection();for(int n=1;n<=8;n++)for(int a=-n/3;a<=n/3;a++)for(int y=-1;y<=1;y++)targets.add(origin.relative(direction,n).relative(direction.getClockWise(),a).above(y));}
                case "nuke" -> { for (int i=0;i<mine.volume();i++) targets.add(mine.position(i)); }
                default -> {
                    int radius = id.equals("meteor") ? 3 : 2;
                    BlockPos center = id.equals("meteor") ? origin.above(2) : origin;
                    for (int x=-radius;x<=radius;x++) for (int y=-radius;y<=radius;y++) for (int z=-radius;z<=radius;z++)
                        if (x*x+y*y+z*z<=radius*radius) targets.add(center.offset(x,y,z));
                }
            }
            targets.removeIf(pos -> !mine.contains(pos));
            jobs.add(new Job(player.getUUID(),mine.rank(),new ArrayDeque<>(targets)));
            p.abilityCooldowns.put(id,tick + (id.equals("nuke") ? 1200 : 100));
            if (id.equals("explosive")) p.explosiveActivations = Balance.add(p.explosiveActivations,1,"Explosive");
            if (id.equals("nuke")) p.nukeActivations = Balance.add(p.nukeActivations,1,"Nuke");
            player.level().sendParticles(id.equals("zeus") ? ParticleTypes.ELECTRIC_SPARK : id.equals("laser") ? ParticleTypes.END_ROD : ParticleTypes.EXPLOSION,
                origin.getX()+.5, origin.getY()+.5, origin.getZ()+.5, 12, 1, 1, 1, .1);
            GameActions.tell(player, Balance.ENCHANTS.get(id).name() + " activated!");
            player.level().playSound(null,origin,net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE.value(),net.minecraft.sounds.SoundSource.PLAYERS,.4F,id.equals("laser")?1.8F:1F);
            return; // Area breaks never recursively trigger another ability.
        }
    }
    public static void tick(MinecraftServer server) {
        Deque<Job> jobs = JOBS.get(server);
        if (jobs == null) return;
        int budget = BLOCKS_PER_TICK;
        while (budget > 0 && !jobs.isEmpty()) {
            Job job = jobs.peek();
            ServerPlayer player = server.getPlayerList().getPlayer(job.player);
            if (player == null || !player.isAlive() || !player.level().dimension().equals(PrisonWorld.KEY)
                || PrisonData.get(player.level()).profile(player).rank < job.rank) { jobs.remove(); continue; }
            while (budget > 0 && !job.positions.isEmpty()) {
                BlockPos pos = job.positions.remove(); budget--;
                if (!player.level().hasChunkAt(pos) || player.distanceToSqr(pos.getX(),pos.getY(),pos.getZ()) > 48*48) continue;
                try {
                    if (Balance.usedCapacity(PrisonData.get(player.level()).profile(player)) >= Balance.capacity(PrisonData.get(player.level()).profile(player))) { job.positions.clear(); break; }
                    mine(player,pos,false);
                } catch (IllegalArgumentException ex) { GameActions.tell(player,ex.getMessage()); job.positions.clear(); }
            }
            if (job.positions.isEmpty()) jobs.remove();
        }
    }
}
