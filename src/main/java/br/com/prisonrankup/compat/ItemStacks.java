package br.com.prisonrankup.compat;

import com.mojang.serialization.Dynamic;
import net.minecraft.SharedConstants;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.util.datafix.DataFixers;
import net.minecraft.util.datafix.fixes.References;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/** Full component serialization for escrow, recovery archives and pending deliveries. */
public final class ItemStacks {
    private ItemStacks() {}
    private static net.minecraft.resources.RegistryOps<net.minecraft.nbt.Tag> ops() {
        var server=ServerLifecycleHooks.getCurrentServer();
        if(server==null)throw new IllegalStateException("Item persistence requires the running server registry.");
        return server.registryAccess().createSerializationContext(NbtOps.INSTANCE);
    }
    public static String save(ItemStack stack) {
        var envelope=new CompoundTag();
        envelope.putInt("DataVersion",SharedConstants.getCurrentVersion().dataVersion().version());
        envelope.put("DeepItem",ItemStack.OPTIONAL_CODEC.encodeStart(ops(),stack).getOrThrow());
        return envelope.toString();
    }
    public static ItemStack load(String snbt) {
        try {
            var envelope=TagParser.parseCompoundFully(snbt);
            // Legacy pending entries are unchanged 1.20.1 ItemStack compounds.
            var item=envelope.contains("DeepItem")?envelope.getCompoundOrEmpty("DeepItem"):envelope;
            int sourceVersion=envelope.getIntOr("DataVersion",3465);
            var fixed=DataFixers.getDataFixer().update(References.ITEM_STACK,new Dynamic<>(NbtOps.INSTANCE,item),sourceVersion,SharedConstants.getCurrentVersion().dataVersion().version());
            return ItemStack.OPTIONAL_CODEC.parse(ops(),fixed.getValue()).getOrThrow();
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException ex) {
            throw new IllegalStateException("Invalid pending item; the original entry was preserved.",ex);
        }
    }
}
