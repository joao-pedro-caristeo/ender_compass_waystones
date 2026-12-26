package dev.joaopvilela.endercompass.mixin;

import net.minecraft.world.item.Item;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Item.class)
public interface ItemAccessor {
    @Mutable @Accessor("maxStackSize") void endercompass$setMaxStackSize(int size);
    @Mutable @Accessor("maxDamage") void endercompass$setMaxDamage(int damage);
}
