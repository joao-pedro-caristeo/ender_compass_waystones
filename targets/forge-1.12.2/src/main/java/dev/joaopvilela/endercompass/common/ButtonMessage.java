package dev.joaopvilela.endercompass.common;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/** A button press in the compass menu. Only the button id travels; the server decides everything else. */
public final class ButtonMessage implements IMessage {
    private int id;

    public ButtonMessage() {}
    public ButtonMessage(int id) { this.id = id; }

    @Override public void fromBytes(ByteBuf buf) { id = buf.readInt(); }
    @Override public void toBytes(ByteBuf buf) { buf.writeInt(id); }

    public static final class Handler implements IMessageHandler<ButtonMessage, IMessage> {
        @Override public IMessage onMessage(ButtonMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> {
                if (player.openContainer instanceof CompassContainer) ((CompassContainer) player.openContainer).button(player, message.id);
            });
            return null;
        }
    }
}
