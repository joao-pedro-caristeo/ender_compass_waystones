package dev.joaopvilela.endercompass.registry;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.component.CompassMemory;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import java.util.function.Supplier;

public final class ModComponents {
    private static final DataComponentType<CompassMemory> TYPE = DataComponentType.<CompassMemory>builder()
            .persistent(CompassMemory.CODEC).networkSynchronized(CompassMemory.STREAM_CODEC).cacheEncoding().build();
    public static final Supplier<DataComponentType<CompassMemory>> MEMORY = () -> TYPE;
    public static void register() {
        Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, ResourceLocation.fromNamespaceAndPath(EnderCompass.MOD_ID, "memory"), TYPE);
    }
    private ModComponents() {}
}
