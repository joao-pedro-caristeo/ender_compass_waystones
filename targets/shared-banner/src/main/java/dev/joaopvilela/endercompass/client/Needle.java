package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.Core;
import dev.joaopvilela.endercompass.Memory;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemPropertyFunction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The needle points at the chosen destination when it is in this dimension; otherwise vanilla behaviour. */
public final class Needle {
    public static void install() {
        ResourceLocation angle = new ResourceLocation("angle");
        ItemPropertyFunction vanilla = Items.COMPASS.getProperty(angle);
        Items.COMPASS.addProperty(angle, (stack, level, holder) -> {
            int[] target = Memory.target(stack);
            Entity entity = holder != null ? holder : stack.getFrame();
            if (entity == null) entity = Minecraft.getInstance().player;
            if (target == null || entity == null || target[0] != entity.dimension.getId())
                return vanilla == null ? 0f : vanilla.call(stack, level, holder);
            double yaw = holder != null ? entity.yRot : stack.getFrame() != null ? stack.getFrame().getDirection().get2DDataValue() * 90 : 0;
            yaw = Mth.positiveModulo(yaw / 360.0, 1.0);
            double toTarget = Math.atan2(target[3] + .5 - Core.z(entity), target[1] + .5 - Core.x(entity)) / (Math.PI * 2);
            return (float) Mth.positiveModulo(0.5 - (yaw - 0.25 - toTarget), 1.0);
        });
    }
    private Needle() {}
}
