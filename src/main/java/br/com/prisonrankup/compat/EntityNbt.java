package br.com.prisonrankup.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;

public final class EntityNbt {
    private EntityNbt() {}
    public static CompoundTag save(Entity entity) {
        var problems=new ProblemReporter.Collector();
        var output=TagValueOutput.createWithContext(problems,entity.registryAccess());
        entity.saveWithoutId(output);
        if(!problems.isEmpty())throw new IllegalStateException(problems.getReport());
        return output.buildResult();
    }
    public static void load(Entity entity,CompoundTag tag) {
        var problems=new ProblemReporter.Collector();
        entity.load(TagValueInput.create(problems,entity.registryAccess(),tag));
        if(!problems.isEmpty())throw new IllegalStateException(problems.getReport());
    }
    public static void loadBlock(net.minecraft.world.level.block.entity.BlockEntity block,CompoundTag tag) {
        var problems=new ProblemReporter.Collector();
        block.loadWithComponents(TagValueInput.create(problems,block.getLevel().registryAccess(),tag));
        if(!problems.isEmpty())throw new IllegalStateException(problems.getReport());
    }
}
