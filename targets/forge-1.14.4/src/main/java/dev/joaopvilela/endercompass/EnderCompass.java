package dev.joaopvilela.endercompass;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeContainerType;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.network.NetworkEvent;
import net.minecraftforge.fml.network.NetworkHooks;
import net.minecraftforge.fml.network.NetworkRegistry;
import net.minecraftforge.fml.network.simple.SimpleChannel;

import java.lang.reflect.Field;
import java.util.function.Supplier;

@Mod("endercompass")
public final class EnderCompass {
    static MenuType<CompassMenu> TYPE;
    static final SimpleChannel NET = NetworkRegistry.newSimpleChannel(new ResourceLocation("endercompass", "main"), () -> "1", "1"::equals, "1"::equals);

    public static final class Button {
        final int id;
        Button(int id) { this.id = id; }
    }

    public EnderCompass() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        bus.addGenericListener(MenuType.class, this::registerMenus);
        bus.addListener(this::setup);
        bus.addListener(this::clientSetup);
        Platform.INSTANCE = new Platform() {
            @Override public void openMenu(ServerPlayer player, int slot, boolean management) {
                NetworkHooks.openGui(player, new SimpleMenuProvider((id, inventory, p) -> new CompassMenu(id, inventory, slot, management),
                        new TranslatableComponent("gui.endercompass.title")), buf -> { buf.writeVarInt(slot); buf.writeBoolean(management); });
            }
            @Override public void sendButton(int id) { NET.sendToServer(new Button(id)); }
            @Override public MenuType<CompassMenu> menuType() { return TYPE; }
        };
        NET.registerMessage(0, Button.class, (m, buf) -> buf.writeVarInt(m.id), buf -> new Button(buf.readVarInt()), EnderCompass::handle);
        MinecraftForge.EVENT_BUS.register(this);
    }

    private static void handle(Button message, Supplier<NetworkEvent.Context> context) {
        context.get().enqueueWork(() -> { if (context.get().getSender() != null) Core.button(context.get().getSender(), message.id); });
        context.get().setPacketHandled(true);
    }

    private void registerMenus(RegistryEvent.Register<MenuType<?>> event) {
        TYPE = IForgeContainerType.create((id, inventory, buf) -> new CompassMenu(id, inventory, buf.readVarInt(), buf.readBoolean()));
        TYPE.setRegistryName(new ResourceLocation("endercompass", "compass"));
        event.getRegistry().register(TYPE);
    }

    private void setup(FMLCommonSetupEvent event) {
        setItemField(Items.COMPASS, "field_77777_bU", "maxStackSize", 1);
        setItemField(Items.COMPASS, "field_77699_b", "maxDamage", 128);
    }

    private void clientSetup(FMLClientSetupEvent event) {
        DistExecutor.runWhenOn(Dist.CLIENT, () -> ClientSetup::run);
    }

    private static void setItemField(Item item, String srg, String named, int value) {
        try {
            Field field;
            try { field = ObfuscationReflectionHelper.findField(Item.class, srg); }
            catch (RuntimeException unavailable) { field = Item.class.getDeclaredField(named); }
            field.setAccessible(true);
            field.setInt(item, value);
        } catch (ReflectiveOperationException error) { throw new IllegalStateException("Cannot set vanilla compass " + named, error); }
    }

    @SubscribeEvent public void rightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (Core.useOnBlock(event.getPlayer(), event.getHand(), event.getPos())) { event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS); }
    }
    @SubscribeEvent public void rightClickItem(PlayerInteractEvent.RightClickItem event) {
        if (Core.use(event.getPlayer(), event.getHand())) { event.setCanceled(true); event.setCancellationResult(InteractionResult.SUCCESS); }
    }
    @SubscribeEvent public void hurt(LivingHurtEvent event) {
        if (event.getEntityLiving() instanceof Player) Core.hurt((Player) event.getEntityLiving(), event.getAmount());
    }
    @SubscribeEvent public void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer) Core.tick((ServerPlayer) event.player);
    }
}
