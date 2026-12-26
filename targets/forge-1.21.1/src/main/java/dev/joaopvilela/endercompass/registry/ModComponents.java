package dev.joaopvilela.endercompass.registry;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.component.CompassMemory;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraftforge.registries.DeferredRegister;
import java.util.function.Supplier;

public final class ModComponents {
    public static final DeferredRegister<DataComponentType<?>> REGISTER =
            DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, EnderCompass.MOD_ID);
    public static final Supplier<DataComponentType<CompassMemory>> MEMORY =
            REGISTER.register("memory", () -> DataComponentType.<CompassMemory>builder()
                    .persistent(CompassMemory.CODEC).networkSynchronized(CompassMemory.STREAM_CODEC).cacheEncoding().build());
    private ModComponents() {}
}
