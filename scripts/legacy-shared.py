#!/usr/bin/env python3
"""Builds targets/shared-<mc>/ from targets/forge-1.20.1/shared for older Minecraft versions.

The 1.20.1 code stays the single source; this script rewrites the APIs that changed.
Usage: legacy-shared.py 1.19.4|1.19.2|1.18.2|1.17.1|1.16.5
"""
import os, re, shutil, sys

mc = sys.argv[1]
v = tuple(int(x) for x in mc.split('.'))
root = os.path.join(os.path.dirname(__file__), '..', 'targets')
src = os.path.join(root, 'forge-1.20.1', 'shared', 'src', 'main', 'java')
dst_root = os.path.join(root, f'shared-{mc}')
dst = os.path.join(dst_root, 'src', 'main', 'java')
shutil.rmtree(dst_root, ignore_errors=True)
shutil.copytree(src, dst)
pkg = os.path.join(dst, 'dev', 'joaopvilela', 'endercompass')

old_registry = v < (1, 19, 3)
no_death = v < (1, 19)
C = 'dev.joaopvilela.endercompass.Compat'
old_text = v < (1, 19)
pose_items = v >= (1, 19, 4)


def rewrite(path, fn):
    with open(path, encoding='utf-8') as f: s = f.read()
    s2 = fn(s)
    with open(path, 'w', encoding='utf-8') as f: f.write(s2)


def common(s):
    s = re.sub(r'(\w+)\.copyWithCount\(1\)', C + r'.one(\1)', s)
    if v < (1, 20):
        s = re.sub(r'\.level\(\)', '.level', s)
        s = s.replace('.serverLevel()', '.getLevel()')
    if no_death:
        s = re.sub(r'([\w.]+)\.getLastDeathLocation\(\)', C + r'.death(\1)', s)
        s = re.sub(r'([\w.]+)\.setLastDeathLocation\(', C + r'.setDeath(\1, ', s)
        s = s.replace('buffer::writeGlobalPos', 'pos -> ' + C + '.writePos(buffer, pos)')
        s = s.replace('data.readGlobalPos()', C + '.readPos(data)')
        s = re.sub(r'ModComponents\.echo\((\w+(?:\(\))?)\)\.is\(Items\.RECOVERY_COMPASS\)', 'true', s)
        s = s.replace('return !internal.getItem(2).isEmpty();', 'return true;')
        s = s.replace('filtered(2, 80, 51,', 'filtered(2, -10000, 51,')
        s = s.replace('TeleportChannelService.tick(player);', C + '.watch(player); if (player.isDeadOrDying()) return;\n        TeleportChannelService.tick(player);')
        s = re.sub(r'\n[^\n]*Items\.RECOVERY_COMPASS[^\n]*endercompass\$setMaxStackSize[^\n]*', '', s)
        s = re.sub(r'\n\s*setItemField\(Items\.RECOVERY_COMPASS[^\n]*', '', s)
        s = s.replace(' ||\n                Items.RECOVERY_COMPASS.getMaxStackSize() != 1', '')
        s = s.replace('new ItemStack(Items.RECOVERY_COMPASS)', 'new ItemStack(Items.COMPASS)')
        s = s.replace('Items.RECOVERY_COMPASS', 'Items.AIR')
    if old_registry:
        s = s.replace('import net.minecraft.core.registries.Registries;', 'import net.minecraft.core.Registry;')
        s = s.replace('Registries.DIMENSION', 'Registry.DIMENSION_REGISTRY')
    if v >= (1, 20, 2):
        s = s.replace('public boolean mouseScrolled(double mouseX, double mouseY, double scrollY)', 'public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY)')
        s = s.replace('super.mouseScrolled(mouseX, mouseY, scrollY)', 'super.mouseScrolled(mouseX, mouseY, scrollX, scrollY)')
        s = re.sub(r'computeIfAbsent\((\w+)::load, (\w+)::new, ', r'computeIfAbsent(new SavedData.Factory<>(\2::new, \1::load, null), ', s)
        s = s.replace('renderBackground(g);', 'renderBackground(g, mouseX, mouseY, partial);')
    if v < (1, 19, 4):
        s = s.replace('player.damageSources().fall()', 'net.minecraft.world.damagesource.DamageSource.FALL')
        s = s.replace('DataResult.error(() -> ', 'DataResult.error(')
    if v < (1, 19):
        s = re.sub(r'StringRepresentable\.fromEnum\((\w+)::values\)',
                   r'StringRepresentable.fromEnum(\1::values, n -> java.util.Arrays.stream(\1.values()).filter(e -> e.getSerializedName().equals(n)).findFirst().orElse(null))', s)
    if v < (1, 17):
        s = s.replace('.getInventory()', '.inventory')
        s = re.sub(r'([\w.]+(?:\(\))?)\.is\(Items\.(\w+)\)', r'(\1.getItem() == Items.\2)', s)
        s = s.replace('candidate.is(item)', 'candidate.getItem() == item')
        s = s.replace('addRenderableWidget(', 'addButton(')
        s = s.replace('dynamic.forEach(this::removeWidget);', 'dynamic.forEach(w -> { buttons.remove(w); children.remove(w); });')
        s = s.replace('new ClientboundContainerSetSlotPacket(ClientboundContainerSetSlotPacket.PLAYER_INVENTORY, 0, ', 'new ClientboundContainerSetSlotPacket(-2, ')
        s = re.sub(r'style\.withColor\(([A-Z_]+)\)', r'style.withColor(net.minecraft.network.chat.TextColor.fromRgb(\1))', s)
        s = re.sub(r'StringRepresentable\.fromEnum\((\w+)::values\)', r'com.mojang.serialization.Codec.STRING.xmap(n -> java.util.Arrays.stream(\1.values()).filter(e -> e.getSerializedName().equals(n)).findFirst().orElse(null), \1::getSerializedName)', s)
        s = re.sub(r'computeIfAbsent\((\w+)::load, (\w+)::new, (\w+)\)', r'computeIfAbsent(\2::new, \3)', s)
        m = re.search(r'class (\w+) extends SavedData \{', s)
        if m:
            cls = m.group(1); field = 'identities' if cls == 'AnchorSavedData' else 'deaths'
            s = s.replace(m.group(0), m.group(0) + f'\n    public {cls}() {{ super(NAME); }}\n    @Override public void load(CompoundTag tag) {{ {field}.putAll(read(tag).{field}); }}', 1)
            s = s.replace(f'private static {cls} load(CompoundTag tag)', f'private static {cls} read(CompoundTag tag)')
            s = s.replace(f'{cls} data = new {cls}();', f'{cls} data = new {cls}();')
        s = s.replace('RenderSystem.setShaderColor(', 'RenderSystem.color4f(')
        s = s.replace('@Override public void clicked(int slot, int button, net.minecraft.world.inventory.ClickType type, Player player) {\n        if (!management || !stillValid(player) || (type == net.minecraft.world.inventory.ClickType.SWAP && button == compassSlot)) return;\n        super.clicked(slot, button, type, player);\n        saveInternal();\n    }',
                      '@Override public ItemStack clicked(int slot, int button, net.minecraft.world.inventory.ClickType type, Player player) {\n        if (!management || !stillValid(player) || (type == net.minecraft.world.inventory.ClickType.SWAP && button == compassSlot)) return ItemStack.EMPTY;\n        ItemStack result = super.clicked(slot, button, type, player);\n        saveInternal();\n        return result;\n    }')
        s = s.replace('Tag.TAG_COMPOUND', '10').replace('Tag.TAG_STRING', '8')
        s = re.sub(r'new ClientboundContainerSetSlotPacket\(\s*ClientboundContainerSetSlotPacket\.PLAYER_INVENTORY, 0, ', 'new ClientboundContainerSetSlotPacket(-2, ', s)
        s = s.replace('b.getBaseColor()', 'b.getBaseColor(b::getBlockState)')
        s = s.replace('player.getYRot()', 'player.yRot').replace('player.getXRot()', 'player.xRot')
        s = s.replace(' && !body.is(Blocks.POWDER_SNOW)', '')
        s = s.replace('@Override protected void containerTick() {', '@Override public void tick() {').replace('super.containerTick();', 'super.tick();')
        s = s.replace('org.slf4j.LoggerFactory.getLogger(', 'org.apache.logging.log4j.LogManager.getLogger(')
    if old_text:
        s = s.replace('net.minecraft.network.chat.Component.translatable(', 'Component.translatable(')
        s = s.replace('net.minecraft.network.chat.Component.literal(', 'Component.literal(')
        s = s.replace('Component.translatable(', 'dev.joaopvilela.endercompass.Compat.tr(')
        s = s.replace('Component.literal(', 'dev.joaopvilela.endercompass.Compat.lit(')
    return s


for d, _, files in os.walk(dst):
    for name in files:
        if name.endswith('.java'): rewrite(os.path.join(d, name), common)


def screen(s):
    ch = '        if (channeling()) { portal.draw((x1, y1, x2, y2, c) -> g.fill(x1, y1, x2, y2, c), width, height, menu.channelLeft(), menu.channelTotal()); return; }\n'
    s = s.replace('float partial) {\n' + ch + '        renderBackground(g);', 'float partial) {\n        renderBackground(g);')
    s = s.replace('import net.minecraft.client.gui.GuiGraphics;', 'import com.mojang.blaze3d.vertex.PoseStack;')
    s = s.replace('import net.minecraft.client.gui.components.Tooltip;\n', '')
    s = s.replace('@Override protected void renderBg(GuiGraphics g, float partial, int mouseX, int mouseY) {',
                  '@Override protected void renderBg(PoseStack pose, float partial, int mouseX, int mouseY) {\n        G g = new G(this, pose);')
    s = s.replace('@Override protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {',
                  '@Override protected void renderLabels(PoseStack pose, int mouseX, int mouseY) {')
    s = s.replace('super.renderLabels(g, mouseX, mouseY)', 'super.renderLabels(pose, mouseX, mouseY)')
    s = s.replace('@Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {\n        renderBackground(g);\n        super.render(g, mouseX, mouseY, partial);\n        renderTooltip(g, mouseX, mouseY);',
                  '@Override public void render(PoseStack pose, int mouseX, int mouseY, float partial) {\n        G g = new G(this, pose);\n        renderBackground(pose);\n        super.render(pose, mouseX, mouseY, partial);\n        renderTooltip(pose, mouseX, mouseY);')
    s = s.replace('G g = new G(this, pose);\n        renderBackground(pose);', 'G g = new G(this, pose);\n' + ch + '        renderBackground(pose);')
    s = s.replace('GuiGraphics g', 'G g')
    # Button.builder(label, press).bounds(x, y, w, h).build()  ->  G.button(this, label, press, x, y, w, h, null)
    s = re.sub(r'Button\.builder\(((?:[^()]|\([^()]*\))*?), (b -> [^)]*\)?\)?)\)\s*\.bounds\(([^;]*?)\)\.build\(\)',
               lambda m: f'G.button(this, {m.group(1)}, {m.group(2)}, {m.group(3)}, null)', s)
    s = s.replace('Button.Builder builder = Button.builder(label, b -> click(id)).bounds(leftPos + x, y, width, ROW_H);\n        if (tooltip != null) builder.tooltip(Tooltip.create(tooltip));\n        Button button = builder.build();',
                  'Button button = G.button(this, label, b -> click(id), leftPos + x, y, width, ROW_H, tooltip);')
    return s


modern = v >= (1, 20)
if not modern: rewrite(os.path.join(pkg, 'client', 'CompassScreen.java'), screen)

item = ('Minecraft.getInstance().getItemRenderer().renderGuiItem(pose, stack, x, y)' if pose_items
        else 'Minecraft.getInstance().getItemRenderer().renderGuiItem(stack, x, y)')
deco = ('Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(pose, font, stack, x, y, text)' if pose_items
        else 'Minecraft.getInstance().getItemRenderer().renderGuiItemDecorations(font, stack, x, y, text)')
if v >= (1, 19, 3):
    button = ('Button.Builder b = Button.builder(label, press).bounds(x, y, w, h);\n'
              '        if (tooltip != null) b.tooltip(net.minecraft.client.gui.components.Tooltip.create(tooltip));\n'
              '        return b.build();')
else:
    button = ('return new Button(x, y, w, h, label, press, tooltip == null ? Button.NO_TOOLTIP\n'
              '                : (btn, pose, mx, my) -> screen.renderTooltip(pose, tooltip, mx, my));')
g = f'''package dev.joaopvilela.endercompass.client;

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
final class G {{
    private final Screen screen;
    private final PoseStack pose;

    G(Screen screen, PoseStack pose) {{ this.screen = screen; this.pose = pose; }}

    void fill(int x1, int y1, int x2, int y2, int color) {{ GuiComponent.fill(pose, x1, y1, x2, y2, color); }}
    int drawString(Font font, String text, int x, int y, int color) {{ return font.drawShadow(pose, text, x, y, color); }}
    int drawString(Font font, Component text, int x, int y, int color) {{ return font.drawShadow(pose, text, x, y, color); }}
    void drawCenteredString(Font font, Component text, int x, int y, int color) {{ GuiComponent.drawCenteredString(pose, font, text, x, y, color); }}
    void drawCenteredString(Font font, String text, int x, int y, int color) {{ GuiComponent.drawCenteredString(pose, font, text, x, y, color); }}
    void renderFakeItem(ItemStack stack, int x, int y) {{ {item}; }}
    void renderItemDecorations(Font font, ItemStack stack, int x, int y, String text) {{ {deco}; }}
    void setColor(float r, float g, float b, float a) {{ RenderSystem.{'color4f' if v < (1, 17) else 'setShaderColor'}(r, g, b, a); }}
    void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {{ screen.renderComponentTooltip(pose, lines, x, y); }}

    static Button button(Screen screen, Component label, Button.OnPress press, int x, int y, int w, int h, Component tooltip) {{
        {button}
    }}
}}
'''
if not modern:
    with open(os.path.join(pkg, 'client', 'G.java'), 'w', encoding='utf-8') as f: f.write(g)

text = ('    public static MutableComponent tr(String key, Object... args) { return new TranslatableComponent(key, args); }\n'
        '    public static MutableComponent lit(String text) { return new TextComponent(text); }\n') if old_text else ''
reg = 'net.minecraft.core.Registry.DIMENSION_REGISTRY' if old_registry else 'net.minecraft.core.registries.Registries.DIMENSION'
lvl = '.level' if v < (1, 20) else '.level()'
compat = f"""package dev.joaopvilela.endercompass;

import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.MutableComponent;
{'import net.minecraft.network.chat.TextComponent;' if old_text else ''}
{'import net.minecraft.network.chat.TranslatableComponent;' if old_text else ''}
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/** Small bridges to APIs that older Minecraft versions lack. Deaths are tracked by the mod before 1.19. */
public final class Compat extends SavedData {{
{text}    public static ItemStack one(ItemStack stack) {{ ItemStack copy = stack.copy(); copy.setCount(1); return copy; }}

    private static final String NAME = "endercompass_deaths";
    private static final Set<UUID> DYING = new HashSet<>();
    private static Optional<GlobalPos> client = Optional.empty();
    private final Map<UUID, GlobalPos> deaths = new HashMap<>();

    private static Compat data(ServerPlayer player) {{
        return player.server.overworld().getDataStorage().computeIfAbsent(Compat::load, Compat::new, NAME);
    }}
    public static Optional<GlobalPos> death(Player player) {{
        return player instanceof ServerPlayer server ? Optional.ofNullable(data(server).deaths.get(player.getUUID())) : client;
    }}
    public static void setDeath(Player player, Optional<GlobalPos> pos) {{
        if (!(player instanceof ServerPlayer server)) {{ client = pos; return; }}
        Compat data = data(server);
        if (pos.isPresent()) data.deaths.put(player.getUUID(), pos.get()); else data.deaths.remove(player.getUUID());
        data.setDirty();
    }}
    /** Called every server tick: records where the player died, once per death. */
    public static void watch(ServerPlayer player) {{
        if (!player.isDeadOrDying()) {{ DYING.remove(player.getUUID()); return; }}
        if (DYING.add(player.getUUID())) setDeath(player, Optional.of(GlobalPos.of(player{lvl}.dimension(), player.blockPosition())));
    }}
    public static void writePos(FriendlyByteBuf buf, GlobalPos pos) {{ buf.writeResourceLocation(pos.dimension().location()); buf.writeBlockPos(pos.pos()); }}
    public static GlobalPos readPos(FriendlyByteBuf buf) {{ return GlobalPos.of(ResourceKey.create({reg}, buf.readResourceLocation()), buf.readBlockPos()); }}

    private static Compat load(CompoundTag tag) {{
        Compat data = new Compat();
        for (Tag value : tag.getList("deaths", Tag.TAG_COMPOUND)) {{
            CompoundTag row = (CompoundTag) value;
            data.deaths.put(row.getUUID("id"), GlobalPos.of(ResourceKey.create({reg}, new ResourceLocation(row.getString("dim"))),
                    net.minecraft.core.BlockPos.of(row.getLong("pos"))));
        }}
        return data;
    }}
    @Override public CompoundTag save(CompoundTag tag) {{
        ListTag list = new ListTag();
        deaths.forEach((id, pos) -> {{ CompoundTag row = new CompoundTag(); row.putUUID("id", id);
            row.putString("dim", pos.dimension().location().toString()); row.putLong("pos", pos.pos().asLong()); list.add(row); }});
        tag.put("deaths", list); return tag;
    }}
}}
"""
with open(os.path.join(pkg, 'Compat.java'), 'w', encoding='utf-8') as f: f.write(common(compat))

# Per-loader sources of this version are copies; patch them in place.
forge_old_events = v < (1, 19)
def loader(path, s):
    s = common(s)
    if old_registry:
        s = s.replace('DeferredRegister.create(Registries.MENU,', 'DeferredRegister.create(net.minecraftforge.registries.ForgeRegistries.' + ('CONTAINERS,' if v < (1, 19) else 'MENU_TYPES,'))
        s = s.replace('BuiltInRegistries.MENU', 'Registry.MENU')
        s = s.replace('import net.minecraft.core.registries.BuiltInRegistries;\n', '')
        if 'Registry.MENU' in s and 'import net.minecraft.core.Registry;' not in s:
            s = s.replace('import net.minecraft.resources.ResourceLocation;', 'import net.minecraft.core.Registry;\nimport net.minecraft.resources.ResourceLocation;')
    if forge_old_events:
        s = s.replace('NetworkHooks.openScreen(', 'NetworkHooks.openGui(')
        s = s.replace('net.minecraftforge.event.level.', 'net.minecraftforge.event.world.')
        s = s.replace('event.getLevel()', 'event.getWorld()')
        s = s.replace('LivingDamageEvent event) {\n        if (event.getAmount() > 0 && event.getEntity()', 'LivingDamageEvent event) {\n        if (event.getAmount() > 0 && event.getEntityLiving()')
        if 'class CompassEvents' in s: s = s.replace('event.getEntity()', 'event.getPlayer()')
    if v >= (1, 20, 2) and '/forge-' in path:
        if path.endswith('Platform.java'):
            s = re.sub(r'NetworkHooks\.openScreen\(player, provider, data\)', 'player.openMenu(provider, data)', s)
            s = s.replace('import net.minecraftforge.network.NetworkHooks;\n', '')
        if path.endswith('ModPayloads.java'):
            s = FORGE_PAYLOADS
    return s

FORGE_PAYLOADS = '''package dev.joaopvilela.endercompass.network;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

import java.util.Optional;

public final class ModPayloads {
    private record ClearDeath() {}
    private static final SimpleChannel CHANNEL =
            ChannelBuilder.named(new ResourceLocation("endercompass", "main")).networkProtocolVersion(1).simpleChannel();

    public static void register() {
        CHANNEL.messageBuilder(ClearDeath.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((message, buf) -> {})
                .decoder(buf -> new ClearDeath())
                .consumerMainThread((message, context) -> ClientHandler.clear()).add();
    }
    public static void clearDeath(ServerPlayer player) { CHANNEL.send(new ClearDeath(), PacketDistributor.PLAYER.with(player)); }
    private static final class ClientHandler {
        private static void clear() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null) player.setLastDeathLocation(Optional.empty());
        }
    }
    private ModPayloads() {}
}
'''

for loader_name in ('forge', 'fabric', 'neoforge'):
    base = os.path.join(root, f'{loader_name}-{mc}', 'src', 'main', 'java')
    if not os.path.isdir(base): continue
    for d, _, files in os.walk(base):
        for name in files:
            if name.endswith('.java'):
                p = os.path.join(d, name)
                with open(p, encoding='utf-8') as f: s0 = f.read()
                with open(p, 'w', encoding='utf-8') as f: f.write(loader(p, s0))
    gradle = os.path.join(root, f'{loader_name}-{mc}', 'build.gradle')
    with open(gradle) as f: g0 = f.read()
    with open(gradle, 'w') as f: f.write(g0.replace("'forge-1.20.1/shared/src/main/java'", f"'shared-{mc}/src/main/java'"))
print('ok', dst_root)
