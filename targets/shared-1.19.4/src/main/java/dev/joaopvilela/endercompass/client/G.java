package dev.joaopvilela.endercompass.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** The few GuiGraphics calls the screen uses, for Minecraft versions before GuiGraphics existed. */
final class G {
    private final Screen screen;
    private final PoseStack pose;

    G(Screen screen, PoseStack pose) { this.screen = screen; this.pose = pose; }

    void fill(int x1, int y1, int x2, int y2, int color) { GuiComponent.fill(pose, x1, y1, x2, y2, color); }
    int drawString(Font font, String text, int x, int y, int color) { return font.drawShadow(pose, text, x, y, color); }
    int drawString(Font font, Component text, int x, int y, int color) { return font.drawShadow(pose, text, x, y, color); }
    void drawCenteredString(Font font, Component text, int x, int y, int color) { GuiComponent.drawCenteredString(pose, font, text, x, y, color); }
    void drawCenteredString(Font font, String text, int x, int y, int color) { GuiComponent.drawCenteredString(pose, font, text, x, y, color); }
    void renderFakeItem(ItemStack stack, int x, int y) { Minecraft.getInstance().getItemRenderer().renderGuiItem(pose, stack, x, y); }
    void renderItemDecorations(Font font, ItemStack stack, int x, int y, String text) { Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(pose, font, stack, x, y, text); }
    void setColor(float r, float g, float b, float a) { RenderSystem.setShaderColor(r, g, b, a); }
    void renderComponentTooltip(Font font, List<Component> lines, int x, int y) { screen.renderComponentTooltip(pose, lines, x, y); }

    static Button button(Screen screen, Component label, Button.OnPress press, int x, int y, int w, int h, Component tooltip) {
        Button.Builder b = Button.builder(label, press).bounds(x, y, w, h);
        if (tooltip != null) b.tooltip(net.minecraft.client.gui.components.Tooltip.create(tooltip));
        return b.build();
    }
}
