package dev.joaopvilela.endercompass.registry;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.component.CompassMemory;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModComponents {
    public static final DeferredRegister.DataComponents REGISTER =
            DeferredRegister.createDataComponents(EnderCompass.MOD_ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CompassMemory>> MEMORY =
            REGISTER.registerComponentType("memory", b -> b.persistent(CompassMemory.CODEC).networkSynchronized(CompassMemory.STREAM_CODEC).cacheEncoding());
    private ModComponents() {}
}
