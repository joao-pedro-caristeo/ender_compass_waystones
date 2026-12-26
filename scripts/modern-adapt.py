#!/usr/bin/env python3
"""Rewrites the cloned 1.21.11 (or 1.21.1) code of the <loader>-<mc> targets for that Minecraft version.
Run after clone-target.py. Usage: modern-adapt.py <mc>"""
import os, re, sys
mc = sys.argv[1]
v = tuple(int(x) for x in mc.split('.'))
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'targets')


def fix(s, path):
    if v < (1, 21, 11):
        s = re.sub(r'\bIdentifier\b', 'ResourceLocation', s)
        s = s.replace('.identifier()', '.location()')
    if v < (1, 21, 6):
        s = s.replace('hurtServer(player.level(),', 'hurtServer(player.serverLevel(),')
        s = s.replace('(ServerLevel) player.level()', 'player.serverLevel()')
        if path.endswith('neoforge/network/ModPayloads.java') or ('neoforge-' in path and path.endswith('network/ModPayloads.java')):
            s = s.replace('registrar.playToClient(ClearDeathLocationPayload.TYPE, ClearDeathLocationPayload.CODEC);',
                          'registrar.playToClient(ClearDeathLocationPayload.TYPE, ClearDeathLocationPayload.CODEC,\n'
                          '                (payload, context) -> context.enqueueWork(() -> {\n'
                          '                    var player = net.minecraft.client.Minecraft.getInstance().player;\n'
                          '                    if (player != null) player.setLastDeathLocation(java.util.Optional.empty());\n'
                          '                }));')
        if 'neoforge-' in path and path.endswith('client/ClientEvents.java'):
            s = re.sub(r'\n    @SubscribeEvent public static void payloads\(RegisterClientPayloadHandlersEvent event\) \{.*?\n    \}\n', '\n', s, flags=re.S)
            s = s.replace('import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;\n', '')
    if v < (1, 21, 6):
        s = s.replace('g.blitSprite(RenderPipelines.GUI_TEXTURED, ', 'g.blitSprite(net.minecraft.client.renderer.RenderType::guiTextured, ')
        s = s.replace('import net.minecraft.client.renderer.RenderPipelines;\n', '')
        s = s.replace('g.setTooltipForNextFrame(', 'g.renderTooltip(')
    if v < (1, 21, 10) and '/forge-' in path:
        s = s.replace('event.player()', 'event.player')
    if v < (1, 21, 6) and '/forge-' in path:
        s = s.replace('context.getModBusGroup()', 'context.getModEventBus()')
        s = s.replace('GatherComponentsEvent.Item.BUS.addListener(', 'context.getModEventBus().addListener(')
        s = re.sub(r'\b[\w.]+\.BUS\.addListener\(', 'net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(', s)
        s = s.replace('FMLClientSetupEvent.getBus(context.getModEventBus()).addListener(event ->', 'context.getModEventBus().addListener((FMLClientSetupEvent event) ->')
        s = s.replace('hurtAndBreak(wear, player.level(),', 'hurtAndBreak(wear, player.serverLevel(),')
    if v < (1, 21, 5):
        s = re.sub(r'new ClientboundSetPlayerInventoryPacket\(([^,]+), ', r'new net.minecraft.network.protocol.game.ClientboundContainerSetSlotPacket(-2, 0, \1, ', s)
        s = s.replace('import net.minecraft.network.protocol.game.ClientboundSetPlayerInventoryPacket;\n', '')
        s = s.replace('getInventory().getSelectedSlot()', 'getInventory().selected').replace('AnchorSavedData::load), NAME)', 'AnchorSavedData::load, null), NAME)')
    if v < (1, 21, 2):
        s = re.sub(r'isOnCooldown\((?!\w+\.getItem\(\)\))(\w+(?:\.\w+\(\))?)\)', r'isOnCooldown(\1.getItem())', s)
        s = s.replace('player.getCooldowns().getCooldownGroup(stack)', 'stack.getItem()')
        s = s.replace('java.util.Set.of(), player.getYRot(), player.getXRot(), false)', 'java.util.Set.of(), player.getYRot(), player.getXRot())')
        s = re.sub(r'hurtServer\([^,]+, ', 'hurt(', s)
        s = s.replace('g.blitSprite(net.minecraft.client.renderer.RenderType::guiTextured, ', 'g.blitSprite(').replace('BuiltInRegistries.ITEM.getValue(', 'BuiltInRegistries.ITEM.get(')
    if v < (1, 21):
        s = s.replace('ResourceLocation.fromNamespaceAndPath(', 'new ResourceLocation(')
        s = s.replace('ResourceLocation.withDefaultNamespace(', 'new ResourceLocation(')
        s = re.sub(r'hurtAndBreak\(([^,]+), [^,]+, ((?:\([\w.]+\) )?[\w.()]+), ignored -> \{\}\)', r'hurtAndBreak(\1, (\2).getRandom(), \2, () -> {})', s)
        s = s.replace('DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ', 'DeferredRegister.createDataComponents(')
        s = s.replace('ServerLivingEntityEvents.AFTER_DAMAGE.register((entity, source, base, damage, blocked) -> {\n            if (damage > 0 && entity instanceof Player player) dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(player);\n        });',
                      'ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, damage) -> {\n            if (damage > 0 && entity instanceof Player player) dev.joaopvilela.endercompass.teleport.TeleportChannelService.cancel(player);\n            return true;\n        });')
        s = s.replace('LivingDamageEvent.Post event', 'LivingDamageEvent event').replace('event.getNewDamage()', 'event.getAmount()')
    return s


# Targets that shipped before the port are never rewritten.
RELEASED = {'fabric-1.21.1', 'neoforge-1.21.11', 'forge-1.21.11', 'fabric-1.21.11'}
for loader in ('neoforge', 'forge', 'fabric'):
    if f'{loader}-{mc}' in RELEASED: continue
    base = os.path.join(T, f'{loader}-{mc}', 'src', 'main', 'java')
    for d, _, files in os.walk(base):
        for n in files:
            if not n.endswith('.java'): continue
            p = os.path.join(d, n)
            s = open(p, encoding='utf-8').read()
            s2 = fix(s, p)
            if s2 != s: open(p, 'w', encoding='utf-8').write(s2)
ROOT = os.path.join(T, '..', 'src', 'main', 'java', 'dev', 'joaopvilela', 'endercompass')
if v < (1, 21, 5):
    for loader in ('neoforge', 'forge', 'fabric'):
        if f'{loader}-{mc}' in RELEASED: continue
        p = os.path.join(T, f'{loader}-{mc}', 'src', 'main', 'java', 'dev', 'joaopvilela', 'endercompass', 'anchor', 'AnchorSavedData.java')
        if os.path.isfile(p): open(p, 'w').write(open(os.path.join(ROOT, 'anchor', 'AnchorSavedData.java')).read().replace('AnchorSavedData::load), NAME)', 'AnchorSavedData::load, null), NAME)'))
print('adapted', mc)
