package br.com.prisonrankup.compat;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.CustomModelData;

/** Persistent item identities use custom data; vanilla behavior uses real components. */
public final class ItemData {
    private ItemData() {}
    public static CompoundTag read(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? new CompoundTag() : data.copyTag();
    }
    public static boolean has(ItemStack stack) {
        // Includes names/enchantments when rejecting modified items from commodity sales.
        return !stack.getComponentsPatch().isEmpty();
    }
    public static void set(ItemStack stack, CompoundTag tag) {
        CustomData.set(DataComponents.CUSTOM_DATA, stack, tag);
    }
    public static Mutable mutable(ItemStack stack) { return new Mutable(stack); }
    public static final class Mutable {
        private final ItemStack stack;
        private Mutable(ItemStack stack) { this.stack = stack; }
        private CompoundTag current() { return stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag(); }
        private void change(Consumer<CompoundTag> update) { CustomData.update(DataComponents.CUSTOM_DATA, stack, update); }
        public int getIntOr(String key, int fallback) { return current().getIntOr(key, fallback); }
        public long getLongOr(String key, long fallback) { return current().getLongOr(key, fallback); }
        public String getStringOr(String key, String fallback) { return current().getStringOr(key, fallback); }
        public boolean getBooleanOr(String key, boolean fallback) { return current().getBooleanOr(key, fallback); }
        public boolean contains(String key) { return current().contains(key); }
        public <T> Optional<T> read(String key, Codec<T> codec) { return current().read(key, codec); }
        public <T> void store(String key, Codec<T> codec, T value) { change(tag -> tag.store(key, codec, value)); }
        public void putString(String key, String value) { change(tag -> tag.putString(key, value)); }
        public void putLong(String key, long value) { change(tag -> tag.putLong(key, value)); }
        public void putBoolean(String key, boolean value) {
            change(tag -> tag.putBoolean(key, value));
            if (key.equals("Unbreakable")) {
                if (value) stack.set(DataComponents.UNBREAKABLE, Unit.INSTANCE);
                else stack.remove(DataComponents.UNBREAKABLE);
            }
        }
        public void putInt(String key, int value) {
            change(tag -> tag.putInt(key, value));
            if (key.equals("CustomModelData"))
                stack.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(List.of((float)value), List.of(), List.of(), List.of()));
        }
        public void remove(String key) { change(tag -> tag.remove(key)); }
    }
}
