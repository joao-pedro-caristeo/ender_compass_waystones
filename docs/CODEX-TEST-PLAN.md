# Ender Compass Waystones: in-game test plan (for Codex)

Goal: open every published jar in the real game on João's Mac, follow the checks below, take the gallery pictures and write a report.
Do not publish, upload, send or delete anything. Do not change the mod code. If something fails, note it in the report and move on.

## 1. What to test

Phase 1 is every published jar, on the Minecraft version written in its name.

| Minecraft | Forge | NeoForge | Fabric | Mod version | Where the jar is |
|---|---|---|---|---|---|
| 1.12.2 | yes | — | — | 1.2.0 | branch `jars-port` |
| 1.14.4, 1.15.2, 1.16.5, 1.17.1, 1.18.2 | yes | — | yes | 1.2.0 | branch `jars-port` |
| 1.19.2, 1.19.3, 1.19.4, 1.20.2 | yes | — | yes | 1.2.0 | branch `jars-port` |
| 1.20.4, 1.20.6 | yes | yes | yes | 1.2.0 | branch `jars-port` |
| 1.21.1 | yes | — | — | 1.2.0 | branch `jars-port` |
| 1.21.3, 1.21.4, 1.21.5, 1.21.8, 1.21.10 | yes | yes | yes | 1.2.0 | branch `jars-port` |
| 1.20.1 | yes | — | yes | 1.1.1 | CurseForge, Files tab |
| 1.21.1 | — | yes | yes | 1.1.1 | CurseForge, Files tab |
| 1.21.11, 26.2, 26.3, 26.4 | yes | yes | yes | 1.1.1 | CurseForge, Files tab |

Get the 1.2.0 jars with `git fetch origin jars-port && git checkout origin/jars-port -- .` in an empty folder, or download them from the branch on GitHub. `SHA256SUMS.txt` is next to them.

Phase 2 (later, when Claude ships 1.2.1 with wider version ranges): one extra patch per family, so the whole family can be tagged. Families: 1.14.2–1.14.4, 1.15–1.15.2, 1.16.1–1.16.5, 1.17–1.17.1, 1.18–1.18.2, 1.19–1.19.2, 1.20–1.20.1, 1.20.3–1.20.4, 1.20.5–1.20.6, 1.21–1.21.1, 1.21.2–1.21.3, 1.21.6–1.21.8, 1.21.9–1.21.10. Test the oldest patch of each. The 1.2.0 jars refuse other patches on purpose, so skip Phase 2 for now.

## 2. How to run

Use Prism Launcher (free, macOS) with one instance per version and loader, the matching Java (8 up to 1.16.5, 17 from 1.17 to 1.20.4, 21 from 1.20.5 to 1.21.11, 25 for 26.x), and only this mod plus Fabric API on Fabric. Game language English (US), GUI scale 3, window 1920x1080 for the pictures.

If an instance can't be set up, `./targets/gradlew -p targets -Ptarget=<loader>-<mc> :<loader>-<mc>:runClient` from the repo also works, but write in the report that it was a dev run, not the real jar.

Use one creative world for the checks and switch to survival for costs and damage. `/give @p minecraft:ender_pearl 16`, `/give @p minecraft:chorus_fruit 64`, `/xp add @p 10 levels`.

## 3. Checks for every jar

Write PASS, FAIL or N/A for each, and the exact text of any error.

1. The game starts and the world loads. No crash, no `endercompass` error in `latest.log`.
2. Compass: stacks to 1, shows a durability bar of 128 after first use, tooltip shows destinations and fuel.
3. Save a destination.
   - 1.16.5 and newer: place a Lodestone and a Banner named on an Anvil within 2 blocks, Shift + right-click the Lodestone with the Compass. It must cost the XP shown and 1 durability.
   - 1.12.2, 1.14.4, 1.15.2: Shift + right-click a Banner named on an Anvil. An unnamed Banner must show "Name the Banner on an Anvil first".
   - Nether, 1.16.5 and newer: a charged Respawn Anchor also saves.
4. Right-click the Compass in the air: the destination list opens. Go points the needle at it (check in hand and in an item frame). ↑ ↓ reorder, × forgets.
5. Shift + right-click the Compass in the air: the fuel screen opens. Pearls up to 16, Chorus Fruit up to 64, Shift-click sends items to the right slot, Back returns to the list.
6. Teleport in the same dimension: about 3 s, lands on a safe block, 2.5 hearts of fall damage, 10 s cooldown, uses 1 pearl and 1 durability. Moving 3 blocks or taking damage during the wait cancels it.
7. Teleport to another dimension: needs 8 Chorus Fruit, about 5 s, 30 s cooldown, 4 durability.
8. Signal lost: break the Lodestone (or rename or break the Banner on 1.12.2–1.15.2). The row shows Signal lost and Teleport is greyed out with a tooltip.
9. Last death: die, respawn. The Last Death row appears at the top (1.19 and newer only with a Recovery Compass in the fuel screen; 1.18.2 and older without one). Go points to it, Teleport takes you there, × forgets it, and it clears when you reach the spot.
10. Dedicated server, only for Forge 1.12.2, Fabric 1.16.5, NeoForge 1.21.4 and Forge 26.4: start a server with the mod, join, repeat checks 3, 6 and 9.

## 4. Pictures for the CurseForge gallery

Real in-game captures, English UI, no other mods visible, 1920x1080 PNG, saved in `docs/gallery/` with these names. Take them on 1.21.4 Fabric unless the name says otherwise.

| File | What it shows |
|---|---|
| `01-destinations.png` | Destination list with 4 or 5 named destinations, one active, the Last Death row on top |
| `02-fuel.png` | Fuel screen with pearls and Chorus Fruit in their slots |
| `03-lodestone-banner.png` | A Lodestone with a named Banner next to it, Compass in hand |
| `04-teleport.png` | During the teleport wait, portal particles around the player |
| `05-needle.png` | Compass in hand pointing at a saved destination, in daylight |
| `06-banner-1.12.2.png` | 1.12.2: a named Banner being saved with the Compass |
| `07-nether-anchor.png` | Nether, a charged Respawn Anchor saved as a destination |

GIFs, 10 s or less, 960 px wide, saved as `docs/gallery/gif-*.gif`: saving a destination, a full teleport, and the Last Death row from death to return.

## 5. Report

Write `docs/test-report-1.2.0.md` with one table: version, loader, jar file name, how it ran (Prism or dev run), the result of checks 1–10, and a notes column. Under the table, list every FAIL with the version, the steps and the log lines. Commit the report and the pictures to a new branch `test-1.2.0` and push it. Don't merge it into `main`.

## 6. Version 1.3.0 (after the 1.2.0 report)

Run this part only when João asks. Jars: branch `jars-1.3.0` (same names, version 1.3.0). Test one jar per loader in these versions: 1.12.2, 1.15.2, 1.16.5, 1.20.1, 1.21.1, 1.21.11 and 26.4. Repeat checks 1, 3, 6 and 7 from section 3, then:

11. Teleport loading: after Teleport, the Compass screen stays open, the list disappears and purple waves grow from the four edges of the screen. Near the end the screen flashes light purple, then you arrive. Same dimension takes about 3 s, other dimension about 5 s.
12. Esc during the waves closes the screen and cancels: "Teleport channeling cancelled.", no pearl or durability used. Clicking where the buttons were does nothing.
13. Glow on save: saving a Lodestone (Banner on 1.12.2–1.15.2) sends purple enchantment glyphs into the block with a few white sparkles and the enchanting table sound. On 1.20.6 and newer the Lodestone also shines with the moving enchantment glint for about 1.5 s.
14. Glow while holding: with the Compass in either hand, within 48 blocks, the active destination keeps the enchantment glint (1.20.6 and newer) or gives off a few glyphs (older). It stops within about 1 s after you put the Compass away, and nothing is left on the block after leaving and rejoining the world.

Record a GIF of 11 and of 13 at 1920x1080 for the gallery (`docs/gallery/08-teleport-loading.gif`, `09-lodestone-glow.gif`). Write `docs/test-report-1.3.0.md` with checks 1, 3, 6, 7 and 11–14 and push it to a new branch `test-1.3.0`. Don't publish, send or delete anything.
