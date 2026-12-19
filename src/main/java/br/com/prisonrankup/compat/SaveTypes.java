package br.com.prisonrankup.compat;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.util.function.Function;
import java.util.function.Supplier;

/** Keeps each validated legacy NBT payload intact inside the new SavedData codec API. */
public final class SaveTypes {
    private SaveTypes() {}
    private static final java.util.Map<String,SavedDataType<?>> TYPES = new java.util.HashMap<>();
    @SuppressWarnings("unchecked")
    public static synchronized <T extends SavedData> SavedDataType<T> of(String name,Supplier<T> factory,Function<CompoundTag,T> load,Function<T,CompoundTag> save) {
        // SavedDataStorage keys its cache by the complete type, including codec identity.
        return (SavedDataType<T>)TYPES.computeIfAbsent(name,key->new SavedDataType<>(Ids.of("prisonrankup",key),factory,CompoundTag.CODEC.xmap(load,save)));
    }
}
