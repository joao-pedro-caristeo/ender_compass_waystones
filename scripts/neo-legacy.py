#!/usr/bin/env python3
"""NeoForge 1.20.2 / 1.20.4 targets: Forge loader code of the same version, moved to NeoForge packages.
Usage: neo-legacy.py <mc> <neoVersion> <pack>"""
import os, re, shutil, sys
mc, neo, pack = sys.argv[1:4]
T = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'targets')
src, dst = os.path.join(T, f'forge-{mc}'), os.path.join(T, f'neoforge-{mc}')
shutil.rmtree(dst, ignore_errors=True)
shutil.copytree(os.path.join(src, 'src'), os.path.join(dst, 'src'))
os.remove(os.path.join(dst, 'src', 'main', 'resources', 'META-INF', 'accesstransformer.cfg'))
pkg = os.path.join(dst, 'src', 'main', 'java', 'dev', 'joaopvilela', 'endercompass')
new_net = mc == '1.20.4'

def to_neo(s):
    s = s.replace('net.minecraftforge.common.MinecraftForge', 'net.neoforged.neoforge.common.NeoForge').replace('MinecraftForge.EVENT_BUS', 'NeoForge.EVENT_BUS')
    s = s.replace('net.minecraftforge.common.ForgeConfigSpec', 'net.neoforged.neoforge.common.ModConfigSpec').replace('ForgeConfigSpec', 'ModConfigSpec')
    s = s.replace('net.minecraftforge.common.extensions.IForgeMenuType', 'net.neoforged.neoforge.common.extensions.IMenuTypeExtension').replace('IForgeMenuType', 'IMenuTypeExtension')
    s = s.replace('import net.minecraftforge.registries.RegistryObject;\n', '')
    s = re.sub(r'RegistryObject<(MenuType<\w+>)>', r'net.neoforged.neoforge.registries.DeferredHolder<MenuType<?>, \1>', s)
    s = s.replace('net.minecraftforge.registries.', 'net.neoforged.neoforge.registries.')
    s = s.replace('net.minecraftforge.fml.', 'net.neoforged.fml.')
    s = s.replace('net.minecraftforge.eventbus.api.', 'net.neoforged.bus.api.')
    s = s.replace('net.minecraftforge.api.distmarker.', 'net.neoforged.api.distmarker.')
    s = s.replace('net.minecraftforge.event.', 'net.neoforged.neoforge.event.')
    s = s.replace('net.minecraftforge.network.', 'net.neoforged.neoforge.network.')
    return s

for d, _, files in os.walk(pkg):
    for n in files:
        p = os.path.join(d, n); s = open(p).read(); open(p, "w").write(to_neo(s))

plat = os.path.join(pkg, 'Platform.java'); s = open(plat).read()
if new_net:
    s = s.replace('NetworkHooks.openScreen(player, provider, data)', 'player.openMenu(provider, data)').replace('import net.neoforged.neoforge.network.NetworkHooks;\n', '')
else:
    s = s.replace('player.openMenu(provider, data)', 'net.neoforged.neoforge.network.NetworkHooks.openScreen(player, provider, data)')
open(plat, 'w').write(s)

if new_net:
    payloads = '''package dev.joaopvilela.endercompass.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.fml.javafmlmod.FMLJavaModLoadingContext;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlerEvent;

import java.util.Optional;

public final class ModPayloads {
    public record ClearDeath() implements CustomPacketPayload {
        public static final ResourceLocation ID = new ResourceLocation("endercompass", "clear_death");
        @Override public void write(FriendlyByteBuf buf) {}
        @Override public ResourceLocation id() { return ID; }
    }
    public static void register() { FMLJavaModLoadingContext.get().getModEventBus().addListener(ModPayloads::onRegister); }
    private static void onRegister(RegisterPayloadHandlerEvent event) {
        event.registrar("endercompass").play(ClearDeath.ID, buf -> new ClearDeath(),
                handler -> handler.client((payload, context) -> context.workHandler().execute(ClientHandler::clear)));
    }
    public static void clearDeath(ServerPlayer player) { PacketDistributor.PLAYER.with(player).send(new ClearDeath()); }
    private static final class ClientHandler {
        private static void clear() {
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null) player.setLastDeathLocation(Optional.empty());
        }
    }
    private ModPayloads() {}
}
'''
else:
    payloads = to_neo(open(os.path.join(T, 'forge-1.20.1', 'src', 'main', 'java', 'dev', 'joaopvilela', 'endercompass', 'network', 'ModPayloads.java')).read())
open(os.path.join(pkg, 'network', 'ModPayloads.java'), 'w').write(payloads)

toml = os.path.join(dst, 'src', 'main', 'resources', 'META-INF', 'mods.toml'); s = open(toml).read()
s = re.sub(r'loaderVersion="\[\d+,\)"', 'loaderVersion="[1,)"', s)
s = s.replace('modId="forge"', 'modId="neoforge"')
s = re.sub(r'(modId="neoforge"\nmandatory=true\nversionRange=)"\[\d+,\)"', rf'\1"[{neo},)"', s)
open(toml, 'w').write(s)
open(os.path.join(dst, 'build.gradle'), 'w').write(f'''plugins {{ id 'java-library'; id 'net.neoforged.moddev' version '2.0.151' }}
version = '1.1.1'
group = 'dev.joaopvilela.endercompass'
base {{ archivesName = 'endercompass-neoforge-{mc}' }}
java {{ toolchain {{ languageVersion = JavaLanguageVersion.of(17) }} }}
repositories {{ mavenCentral() }}
neoForge {{
    version = '{neo}'
    mods {{ endercompass {{ sourceSet sourceSets.main }} }}
}}
sourceSets.main.java.srcDir(rootProject.file('shared-{mc}/src/main/java'))
sourceSets.main.resources.srcDir(rootProject.file('../src/main/resources'))
tasks.named('processResources') {{ exclude 'META-INF/neoforge.mods.toml'; duplicatesStrategy = DuplicatesStrategy.EXCLUDE }}
tasks.withType(JavaCompile).configureEach {{ options.encoding = 'UTF-8' }}
''')
print('ok', dst)
