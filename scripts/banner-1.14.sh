#!/usr/bin/env bash
# Makes the 1.14.4 copy of the banner-era code and loader glue from the 1.15.2 one.
set -e; cd "$(dirname "$0")/../targets"
rm -rf shared-banner-1.14.4 && cp -r shared-banner shared-banner-1.14.4
f=shared-banner-1.14.4/src/main/java/dev/joaopvilela/endercompass
sed -i 's/return e.getX();/return e.x;/; s/return e.getY();/return e.y;/; s/return e.getZ();/return e.z;/; s/p.isShiftKeyDown()/p.isSneaking()/' $f/Core.java
sed -i 's/import com.mojang.blaze3d.systems.RenderSystem;/import com.mojang.blaze3d.platform.GlStateManager;/; s/RenderSystem\./GlStateManager./g' $f/client/CompassScreen.java
for L in forge fabric; do
  rm -rf $L-1.14.4 && cp -r $L-1.15.2 $L-1.14.4 && rm -rf $L-1.14.4/build
  sed -i 's/1\.15\.2-31\.2\.57/1.14.4-28.2.26/; s/minecraft:1\.15\.2/minecraft:1.14.4/; s/0\.28\.5+1\.15/0.28.5+1.14/; s/shared-banner\//shared-banner-1.14.4\//' $L-1.14.4/build.gradle
done
sed -i 's/\[31,)/[28,)/g; s/\[1\.15\.2\]/[1.14.4]/' forge-1.14.4/src/main/resources/META-INF/mods.toml
sed -i 's/"pack_format": 5/"pack_format": 4/' forge-1.14.4/src/main/resources/pack.mcmeta
sed -i 's/"minecraft": "1.15.x"/"minecraft": "1.14.x"/' fabric-1.14.4/src/main/resources/fabric.mod.json
python3 - <<'PY'
p='fabric-1.14.4/src/main/java/dev/joaopvilela/endercompass/EnderCompass.java'
s=open(p).read()
s=s.replace('''UseItemCallback.EVENT.register((player, level, hand) -> Core.use(player, hand)
                ? InteractionResultHolder.success(player.getItemInHand(hand)) : InteractionResultHolder.pass(player.getItemInHand(hand)));''',
 'UseItemCallback.EVENT.register((player, level, hand) -> Core.use(player, hand) ? InteractionResult.SUCCESS : InteractionResult.PASS);')
s=s.replace('import net.minecraft.world.InteractionResultHolder;\n', '')
open(p,'w').write(s)
PY
