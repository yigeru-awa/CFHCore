# Create: Forge of Horizons

**Historical modpack analysis for Minecraft 1.21.1, 12 December 2026**

This review records the state of an earlier build, including features since retired.
For the current source tree and verification commands, start with the [project guide](../README.md).

> **CFHCore v1.0.9 update.** The local pack now includes LDLib2 2.2.49 and CFHCore 1.0.9
> among 54 top-level mod JARs. The pack repository tracks these JARs and the removal of the
> previous KubeJS and FTB files. The findings below describe the earlier 1.0.8 snapshot.
> The 1.0.9 build passed its regression checks. A client launch is still unverified.

> **15 December 2026 rendering update.** Iris handles world rendering. CFHCore provides a
> shortcut to its pack selector and [optional pipeline optimizations](performance.md).
> Complementary Unbound is installed locally as an independent, unmodified shader pack.

[Build](#which-build-was-inspected) | [Survival](#from-the-first-quarry-to-the-first-railway) |
[Compatibility](#compatibility-and-performance) | [Release checks](#release-checks-in-order) |
[Mod inventory](#inventory-by-role)

The pack puts factory construction, farming and transport in a single Overworld. Its strongest custom feature is
the terrain. CFHCore changes how players find their first building materials, then Create gives them a reason to
connect scattered worksites. The clearest gap comes when a player tries to turn copper and zinc into brass.

**Hold this snapshot for dependency and survival checks.** The existing saves demonstrate
that the terrain can supply early materials. The last recorded session predates changes to five JARs, and neither
save demonstrates a full survival playthrough.

| Priority | Finding | What would resolve it |
| --- | --- | --- |
| 1. Launch | Photon and KilaGraph lack `ldlib2`. | Resolve the dependency and verify a fresh launch. |
| 2. Progression | The recipe for `cfhcore:burner` is absent. | Verify a heat source available before brass. |
| 3. Content | 256 loot tables reference missing items. | Match loot conditions to optional color recipes. |
| 4. Distribution | Git omits mods and retains old scripts. | Pin tested files and review shipped configs. |

## Which build was inspected?

Paths beginning with `mods/`, `config/`, `saves/` or `logs/` refer to the local `Create Forge of Horizons` instance.
Source links refer to the CFHCore repository. The analysis uses the installed files as the current snapshot,
the 6 December log as historical evidence and the two Git histories to explain changes.

| Component | Installed instance | Development reference |
| --- | --- | --- |
| Minecraft and Java | 1.21.1, Java 21 required by the launcher profile | 1.21.1, Java 21 |
| NeoForge | 21.1.268, FML 4.0.45, client target | 21.1.250 in [gradle.properties](../gradle.properties) |
| Create | 6.0.10, bundled Flywheel 1.0.6 and Ponder 1.0.82 | 6.0.10-280 |
| CFHCore | 1.0.8, requires Create `[6.0.10,6.1.0)` | `edd68d0` plus local changes |
| Pack content | 53 top-level JARs, 106.65 MiB | Separate pack checkout at `d720917` with local changes |

The installed `mods/cfhcore-1.0.8.jar` and the existing `build/libs/cfhcore-1.0.8.jar` have identical SHA-256
digests, `4847a203df471c7d0d905e5ea9baa3434ba3373640dddd9ce50de5500dea725a`. This identifies the bytes on disk.
A shared version number alone cannot establish which build produced a log.

### Why the last successful session is insufficient

The launcher profile `Create Forge of Horizons.json` selects NeoForge 21.1.268. In `logs/latest.log` on
6 December, Java 21.0.7 started an integrated server at 14:33:46. It finished saving all dimensions at
14:35:33. The log ended at about 14:35:38. Five installed files have later modification times that day.

| Component | Logged session | Files inspected on 12 December |
| --- | --- | --- |
| KilaGraph | Absent from the mod list | 21.1.0.18, also bundled in Photon |
| Photon | Absent from the mod list | 2.2.12 |
| Create Cyber Goggles | 8.8.12 | 8.9.0 |
| Colorwheel | 1.3.2+mc1.21.1 | Filename says 1.3.2, internal metadata says 1.3.3+mc1.21.1 |
| CFHCore | 1.0.8 | Same label, installed file dated 16:56:10 |

The log lists **66 runtime entries**, including Minecraft, NeoForge and embedded libraries. The current
**53 files** include archives that bundle libraries or wrap other JARs. Count files for distribution and
resolved mod IDs for compatibility. Neither count measures performance.

### Dependency check

Photon's `META-INF/neoforge.mods.toml` requires `ldlib2` version `[2.2.49,)` and KilaGraph `[21.1.0.18,)`.
KilaGraph itself requires `ldlib2` version `[2.2.33,)`. Both requirements apply on both sides. A recursive scan
of the installed archives found no mod declaring that ID. The launcher profile contains no LDLib2 entry and
`config/fml.toml` has empty `dependencyOverrides`.

This is a **likely launch blocker**. If retaining both components, select a Minecraft 1.21.1 NeoForge build
of LDLib2 at least 2.2.49 and validate the resolved set. Photon's `META-INF/jarjar/metadata.json` already
lists KilaGraph 21.1.0.18. Check which copy the loader selects before changing the standalone file. The two
copies alone do not establish a conflict.

## From the first quarry to the first railway

### Terrain and resource supply

CFHCore filters the Nether and End while Minecraft assembles the dimension registry in
[MixinWorldDimensions.java](../src/main/java/com/onehumanawa/cfhcore/content/worldgen/mixin/MixinWorldDimensions.java).
`config/antiportals-common.toml` independently sets `AntiNether` and `AntiEnd` to true. Changing only the portal
switches would leave the registry filter in place. Both saves list just `minecraft:overworld` in their world
generation settings.

The shipped preset enables archipelagos and centers the spawn search on a continent. The Overworld spans
Y = -64 through 383, with sea level 63. These settings make coastal sites, elevation changes and transport
distances useful design constraints for a factory. The preset does not guarantee a particular spawn landscape.

Two observations explain why andesite is available despite the removal of its usual ore patches.

1. CFHCore excludes the Overworld from the vanilla `ore_andesite_upper` and `ore_andesite_lower` placements.
   Its own `cfhcore:strata` rule draws rock layers from `#cfhcore:rock`, which includes andesite, diorite,
   granite and stone.
2. Create also supplies the `create:striated_ores_overworld` feature with andesite. Its placement samples
   Y = -30 through 70 and `config/create-common.toml` keeps world generation enabled.

The following counts come from decoding the packed block states of every `minecraft:full` Overworld chunk
in the two local saves. Each cell counts chunks containing at least one matching block. The dates identify
the saves by `level.dat` modification time.

| Save date | Full chunks | Andesite | Andesite at Y >= 64 | Iron ore | Copper ore | Zinc ore |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| 5 Dec | 3,729 | 3,729 | 3,729 | 3,729 | 3,728 | 3,711 |
| 6 Dec | 1,369 | 1,369 | 1,216 | 1,369 | 1,369 | 1,365 |
| **Total** | **5,098** | **5,098** | **4,945** | **5,098** | **5,097** | **5,076** |

The ore columns count only `minecraft:iron_ore`, `minecraft:copper_ore` and `create:zinc_ore`. Deepslate
variants are excluded. Both worlds have Creative as their default game mode. The sample covers 57 region
files and excludes 4,729 incomplete chunks. A block above sea level can still be buried. The counts establish
local availability, without measuring time to mine, visibility or frequency across other seeds.

The relevant files inside CFHCore are `data/cfhcore/cfhcore/worldgen/preset/preset.json`,
`data/minecraft/dimension_type/overworld.json`, `data/minecraft/worldgen/noise_settings/overworld.json`
and `data/cfhcore/tags/block/rock.json`.

### A viable opening

The Create and Slice & Dice recipes support a first factory that can double its alloy yield before making brass.

| Stage | Recipe evidence | Player decision |
| --- | --- | --- |
| First alloy | Two andesite and two iron or zinc nuggets craft one alloy. | Use the metal found first. |
| Rotation | Two alloys yield eight shafts. One shaft and eight planks make a water wheel. | Save shafts for gears. |
| Sheet metal | A shaft, an andesite casing and an iron block make a press. | Press iron sheets for the whisk. |
| Bulk alloy | A mixer above a basin needs one andesite and one nugget per alloy. | Halve both inputs without heat. |
| Food | A cogwheel, andesite casing and turntable make the Slice & Dice slicer. | Add powered cutting before brass. |

Farmer's Delight adds village crops and compost heaps with the installed settings. Slice & Dice enables
sprinklers with a configured horizontal range of five, and its slicer consumes tool durability and requires
rotation. The basin cooking integration requires `HEATED`. A farm can therefore progress through planting,
cutting and irrigation even while heated basin processing is unresolved. Ordinary cooking remains a separate
path. See `config/farmersdelight-common.toml` and `config/sliceanddice-common.toml`.

### Where the brass route breaks

`create:mixing/brass_ingot` turns one copper ingot and one zinc ingot into **two brass ingots** under
`heated` conditions. The other direct ingot recipes convert existing brass blocks or nuggets. They cannot
produce the first unit. The usual trip to the Nether to capture a blaze is unavailable here.

CFHCore already has most of the alternative mechanism.

- The former `BurnerBlock.java` uses Create's `BlazeBurnerBlock.HEAT_LEVEL` property. Its block entity burns
  ordinary fuel and reaches `KINDLED` or `FADING`.
- In the installed Create JAR, `BasinBlockEntity.getHeatLevelOf` reads that property. Both fueled states
  pass `HeatCondition.testBlazeBurner` for `HEATED`. A passive heater reaches only `SMOULDERING` and fails.
- No recipe JSON in the inspected archives yields `cfhcore:burner`. Its own block loot table drops the
  existing block. The workbench recipe directory, both saves' datapack directories and the global datapack
  directory supply no replacement.

The pack's earlier commit `d720917` explains the missing step. In `kubejs/server_scripts/recipes/main.js`,
lines 376-383 crafted the burner with three iron ingots, two shafts, two andesite alloys and an iron sheet.
All are available before brass. The same script removed recipes broadly at line 4. Restoring the whole script
would change unrelated progression and require missing KubeJS content.

**Restore just the burner recipe** through one maintained source. Verify that a
survival player can craft and fuel it, mix brass and use the result in a deployer without commands. This is
a gap in the documented recipe route. Unexamined trades, mod code or an external server could offer other ways.

The effect extends beyond brass. Four brass sheets go into a brass hand, which goes into a deployer.
Track assembly needs two deploying steps and a pressing step. A precision mechanism needs five loops of
deploying a small cogwheel, a large cogwheel and an iron nugget. A brass casing also feeds mechanical crafters
and railway casings. The first successful heated mix links the starter factory to both rail and automation.

Two distinctions matter for balancing the next stage.

- Quartz has an Overworld route. `create:splashing/crushed_raw_gold` lists a 50% quartz byproduct.
  That helps with rose quartz and electron tubes. It does not supply the brass hand.
- Normal burner fuel cannot reach `SEETHING`. The superheated `create:mixing/lava_from_cobble` recipe
  would still require a separate design decision. The proposed burner addresses ordinary heat only.

## How the pack delivers its custom content

**Recipes and onboarding.** The operator command `/cfhcore recipes` requires permission level 2. The
workbench storage code in the former `RecipeStore.java` protects existing recipes and persists its own JSON under
`config/cfhcore/recipes/cfhcore/workbench/`. That directory is absent. The current CFHCore archive has no
`data/*/recipe/*.json` files. The authoring tool alone supplies no custom recipe progression.

The current instance lacks KubeJS, FTB Quests and their former script and quest directories.
`config/cfhgui/quests/chapters/0_start.json` contains a single checkmark task and `chapter.json` has no quests.
No active quest loader for these files was identified. Likewise, old Copycats and Distant Horizons configs
remain without corresponding installed mods. The best initial guide would show how to recognize rock layers,
power a press, improve the alloy yield and obtain basin heat. Each step can be verified by a craft.

**Interface and language.** The installed core includes custom menus, loading transitions, inventory artwork,
tooltips, connected textures and a galactic sky. Its original sky renderer yields when Iris has an active shader
pack. The instance selects `zh_cn`. The two CFHCore language files share 106 keys with matching `%s` and `%d`
placeholder sequences. The archive also carries Simplified Chinese files for 21 other namespaces.

Four optional resource ZIPs exist, including two quest themes. `options.txt` selects none of them. Iris has
`enableShaders=true` but an empty `shaderPack` setting, and `shaderpacks/` is empty. The December log also
reports shaders disabled. Visual checks with shaders enabled would exercise a different rendering path.

**Recipe browsing.** EMI and JEI were present together. The log records EMI loading the CFHCore and JEMI
plugins and processing JEI recipes. The recipe manager loaded 3,964 recipes, while EMI indexed 10,321 entries.
The two counts describe different systems. Neither establishes survival access. Removing JEI on the basis of
overlapping interfaces could lose categories, so compare Create and Slice & Dice displays first.

## Compatibility and performance

### Most errors share one cause

Of the 257 `ERROR` lines in the 6 December log, 256 are distinct `dndecor:blocks/*` loot tables that refer to
unknown item IDs. For all 256, the corresponding output recipes in Design n' Decor 2.2b require `dye_depot`,
while the loot tables lack that condition. Dye Depot is absent. For example, the recipe for
`solid_aqua_container` checks for Dye Depot, but the block loot table always requests the item.

This pattern points to a missing condition on the loot tables. Verify the optional
variants with their dependency absent and check that ordinary colored blocks still drop correctly. The log
does not establish 256 broken obtainable blocks. The remaining error was a Xaero World Map version-check
timeout. Separate warnings covered 48 `text_plate` blockstate variants and 26 sound files under `design_decor`.

### Settings that matter for a factory

| Area | Local evidence | Implication |
| --- | --- | --- |
| Kinetics | Stress enabled, maximum rotation 256 RPM | Ratios and stress capacity still constrain scaling. |
| Transport | Belts 20, chain conveyors 32, moving structures 2,048 blocks | Plan transfers between halls. |
| Rail | Track placement 32, assembly length 128, speed settings 28 and 40 | Leave room for curves. |
| Terrain | Render and simulation distances both 16, VSync on | Time stationary and moving views separately. |
| Saves | Smooth Chunk delays saves 300 seconds and limits unloads to 20 per tick | Time save completion. |
| Simulation | TT20 compensates fluid and random ticks but skips block entities | Track farm and machine rates. |

The settings come from `config/create-server.toml`, `options.txt`, `config/smoothchunk.json` and
`config/tt20/config.json`. A dedicated server can supply different values.

CFHCore declares 11 Mixin configurations with 82 entries across common and client lists. Its
[optimization plugin][optimization] checks exact versions before applying individual changes to kinetic
networks, fluid propagation, logistics, rendering and add-ons. The pack also includes Stellar Create
Optimization, CreateBetterFPS, Sodium and Iris. Three details affect future updates.

- Cyber Goggles 8.9.0 falls outside the throughput patch's accepted 8.8.5 and 8.8.12 versions. Expect that
  patch to be skipped. Check the target before extending the version list.
- Sodium Extra 0.9.6-beta.2 declares the exact installed Sodium build `0.8.14-beta.3+mc1.21.1`.
  Treat them as an update pair. The older session recorded two Flywheel fallbacks from Colorwheel instancing
  to Flywheel instancing with no shader pack selected.
- Lodestone 1.8.2 declares Minecraft `[1.21,1.21.1)` even though the earlier 1.21.1 log lists it as loaded.
  Check the loader's decision when reproducing this profile. The range alone is insufficient to diagnose a crash.

For a performance baseline, compare a stationary factory, travel into new chunks and a loaded logistics
network at fixed view distances. Record frame times, server milliseconds per tick and output per minute.
Repeat the same route after each change. No current FPS or tick-time measurements are available.
[The performance notes](performance.md) explain the existing patches and their verification limits.

## Release checks in order

1. **Reproduce the installation.** Resolve `ldlib2`, record resolved mod IDs and versions, and retain a file
   hash manifest. The pack's `.gitignore` excludes JARs and its tracked `downloads/log.json` is empty.
   A checkout of `d720917` also restores the older KubeJS and FTB content.
2. **Verify a clean survival start.** On a fresh world, establish power, press a sheet, build a mixer and
   produce brass from mined materials. Confirm that the intended heat source appears in the recipe viewer.
3. **Prove the automation loop.** Run a slicer and a heated food recipe, build a deployer, assemble track
   and complete a precision mechanism. Record any required resource without an Overworld route.
4. **Review data loading.** Compare the exact failing loot IDs before and after the optional-color fix.
   Check text plates, sounds and recipe categories separately.
5. **Prepare a multiplayer profile if needed.** Establish which files belong on each side. Test world creation,
   client joining, recipe synchronization and a save/reload cycle before treating the client as a server pack.
   Keep personal settings, caches, maps, local backups and saves outside the release.

## Inventory by role

Each top-level JAR appears once under its primary role. Versions follow internal mod metadata where available.
Some build suffixes are shortened. Embedded dependencies are excluded from this table.

| Role | Count | Components and versions |
| --- | ---: | --- |
| World rules and machinery | 3 | CFHCore 1.0.8, Create 6.0.10, AntiPortals 2.2.1 |
| Building and food | 3 | Design n' Decor 2.2b, Farmer's Delight 1.3.4, Slice & Dice 4.3.4 |
| Recipe lookup | 4 | EMI 1.1.24, JEI 19.76.1.484, Just Enough Characters 4.5.30, Polymorph 1.2.0 |
| Tooltips | 4 | AppleSkin 3.0.9, Better Advanced Tooltips 2101.1.0-build.5, Cyber Goggles 8.9.0, Jade 15.10.6 |
| Input and maps | 4 | IMBlocker 5.6.3, Mouse Tweaks 2.26.1, Xaero's Minimap 26.6.0, Xaero's World Map 1.47.0 |
| Renderer | 2 | Sodium 0.8.14-beta.3, Sodium Extra 0.9.6-beta.2 |
| Shaders | 3 | Iris 1.8.14-beta.1, Colorwheel 1.3.3, Iris Scale Fix 1.3.1 |
| Presentation | 3 | Modern UI 3.13.0.1, 3D Skin Layers 1.11.4, Sound Physics Remastered 1.21.1-1.5.2 |
| Create performance | 2 | CreateBetterFPS 1.1.5, Stellar Create Optimization 1.1.1fix |
| Frame rendering | 4 | BadOptimizations 3.0.1, Dynamic FPS 3.11.4, EntityCulling 1.12.2, ImmediatelyFast 1.6.15 |
| Startup | 2 | FastBoot 1.3.0, ModernFix 5.28.0 |
| Memory | 3 | All The Leaks 1.1.14, FerriteCore 7.0.3, GPU Memory Leak Fix 1.8 |
| Runtime and profiling | 5 | Connectivity 7.7, Lithium 0.15.4, Observable 5.4.4, Smooth Chunk 4.4, TT20 0.9.3 |
| General libraries | 4 | Architectury 13.0.12, Cloth Config 15.0.140, Cupboard 4.2, Curios 9.6.1 |
| Runtime and configuration | 4 | Kotlin for Forge 5.13.0, Melody 1.0.10, MezzConfig 0.7.1, Moonlight 3.9.2 |
| Visual libraries | 3 | KilaGraph 21.1.0.18, Lodestone 1.8.2, Photon 2.2.12 |
| **Total** | **53** | **Top-level files in `mods/`** |

### Evidence and limits

- The archive scan read `META-INF/neoforge.mods.toml` recursively, including nested JARs. It checked declared
  IDs and the relevant dependency ranges. The current installation still needs a loader test.
- The top-level mods contain 3,336 recipe JSON files under `data/<namespace>/recipe/`. Create provides 1,884,
  Design n' Decor 1,109, Farmer's Delight 333 and Slice & Dice 10. Conditions, generated recipes and vanilla
  resources explain why a file count and the recipe manager's count can differ.
- In the inspected `logs/latest.log`, lines 111-176 list loaded entries. Lines 996, 1012, 1222 and 1264
  record recipe loading, integrated server start, EMI indexing and save completion. The log rotates on launch.
- The review used existing files only. No client or server was launched, no recipes were installed and no
  saves were modified. The historical log cannot verify the present launch, dedicated server compatibility
  or a survival finish.

[optimization]: ../src/main/java/com/onehumanawa/cfhcore/foundation/optimization/OptimizationMixinPlugin.java
