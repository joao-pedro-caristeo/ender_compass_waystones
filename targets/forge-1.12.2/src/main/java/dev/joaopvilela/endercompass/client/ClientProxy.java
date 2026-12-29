package dev.joaopvilela.endercompass.client;

import dev.joaopvilela.endercompass.EnderCompass;
import dev.joaopvilela.endercompass.common.CompassContainer;
import dev.joaopvilela.endercompass.common.Logic;
import dev.joaopvilela.endercompass.common.Memory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.I18n;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.IItemPropertyGetter;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

public final class ClientProxy extends EnderCompass.CommonProxy {
    @Override
    public void preInit() {
        ResourceLocation angle = new ResourceLocation("angle");
        IItemPropertyGetter vanilla = Items.COMPASS.getPropertyGetter(angle);
        // The needle points at the chosen destination when it is in this dimension; otherwise vanilla behaviour.
        Items.COMPASS.addPropertyOverride(angle, (ItemStack stack, World world, EntityLivingBase holder) -> {
            int[] target = Memory.target(stack);
            Entity entity = holder != null ? holder : stack.getItemFrame();
            if (entity == null) entity = Minecraft.getMinecraft().player;
            if (target == null || entity == null || target[0] != entity.dimension)
                return vanilla == null ? 0f : vanilla.apply(stack, world, holder);
            double yaw = holder != null ? entity.rotationYaw : stack.getItemFrame() != null ? stack.getItemFrame().facingDirection.getHorizontalIndex() * 90 : 0;
            yaw = MathHelper.positiveModulo(yaw / 360.0, 1.0);
            double toTarget = Math.atan2(target[3] + .5 - entity.posZ, target[1] + .5 - entity.posX) / (Math.PI * 2);
            return (float) MathHelper.positiveModulo(0.5 - (yaw - 0.25 - toTarget), 1.0);
        });
        MinecraftForge.EVENT_BUS.register(this);
    }

    @Override
    public Object clientGui(EntityPlayer player, int slot, boolean management) {
        return new CompassGui(new CompassContainer(player, slot, management));
    }

    @SubscribeEvent
    public void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (!Logic.isCompass(stack)) return;
        if (!Memory.has(stack) || Memory.anchors(stack).isEmpty()) {
            event.getToolTip().add(TextFormatting.GRAY + I18n.format("tooltip.endercompass.empty_banner"));
            return;
        }
        event.getToolTip().add(I18n.format("tooltip.endercompass.destinations", Memory.anchors(stack).size(), EnderCompass.Settings.maxAnchors));
        event.getToolTip().add(I18n.format("tooltip.endercompass.fuel", Memory.pearls(stack), Memory.chorus(stack)));
        event.getToolTip().add(TextFormatting.DARK_GRAY + I18n.format("tooltip.endercompass.open"));
    }
}
