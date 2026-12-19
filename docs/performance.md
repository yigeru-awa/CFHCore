# CFHCore Modpack Performance Notes

Environment: Minecraft 1.21.1, Java 21, NeoForge 21.1.250 for development and NeoForge
21.1.268 for the test instance. These changes were made against verified versions.
Mod sizes and Mixin counts are not treated as measures of performance.

## Offline comparisons for the layout refactor (2026-12-19)

The reference was commit `62b341d`. These are local Java 21 microbenchmarks with warmed-up
code and median timings. Each row compares the same inputs in the same process.
The tests exclude drawing on the GPU, disk access, multiplayer latency and other mods'
per-tick work. Frame rate, server tick time and complete chunk generation remain unmeasured.

| Operation | Reference | Revised | What changed |
| --- | ---: | ---: | --- |
| Build edges for 64 blocks in a line | 157.6 us | 5.7 us | Emit the outer box directly |
| Build edges for 64 corner-touching blocks at `(-i, i, i)` | 735.5 ms | 0.68 ms | Store occupied edge neighborhoods instead of a growing voxel union |
| Sample 128 by 128 columns, Y 90 through -1 | 282.2 ms | 35.9 ms | Reject distant ellipsoids and reuse the horizontal distances for six Y levels |
| Emit a 117 by 32 rounded control with a gradient | 1.82 us | 1.19 us | Reuse the shared rim of adjacent segments |
| Wrap an 8,200-character unbroken quest link at width 60 | 48.9 ms | 0.66 ms | Advance through line boundaries once and bound substring copies |

The sparse diagonal and long identifier deliberately stress unusual inputs.
The long link uses fixed five-pixel Latin glyphs. Real fonts, typical descriptions
and irregular mining shapes have different costs. The line preview allocated about
3.7 KiB per build, down from 105 KiB, using the JVM's thread allocation counter.

The comparison also checked behavior before timing.

- The sampler matched the original at 3,932,160 positions across 128 seeds, including
  ascending columns. The regression task keeps four descending regions with signed
  coordinate and seed extremes.
- A vertex sink compared 5,367,344 positions and colors at five GUI scales. Java2D
  produced identical pixels for 48 startup frames across both languages.
- Text, geometry and links matched across 117,791 runs in 6,500 mixed-script layouts.
- The small recipe matcher returned the same assignments and predicate call order as
  NeoForge for all zero-to-four-input matrices and 8,192 seeded larger cases.

The [verification tasks](../gradle/regression.gradle) enforce correctness without timing
thresholds. The measurements above describe one workstation and are sensitive to JVM
warmup and system load.

## Iris renderer (2026-12-15)

CFHCore injects client-only Mixins into Iris 1.8.14-beta.1+mc1.21.1. Other versions
keep their original implementation. The build contains no shader pack. Install
[Complementary Unbound r5.10.1 by EminGTR](https://modrinth.com/shader/complementary-unbound/version/6R8q1g3h)
through Modrinth and select the original ZIP in Iris. Keep the default HIGH settings
to use all three optimizations.

- A depth copy is skipped when every getter call was made for a rejected sampler.
  Missing usage information, active samplers and direct reads preserve the copy.
  Unbound uses depthtex1 and leaves depthtex2 unused.
- Each linked program receives custom uniforms once per Iris update. Assigning or
  remapping uniform locations invalidates this cache. Per-draw inputs remain live.
- The history optimization requires the original ZIP digest, no option overrides,
  the world0 program set, all three expected outputs and GL direct state access.
  The composite pass overwrites colortex7 and colortex1, and composite6 overwrites
  colortex2. After final, their old inputs become the next frame's write targets.
  The shared terrain buffer colortex4 keeps its copy. The log message
  `CFHCore enabled Iris history rotation` identifies the active path.

At 1920 by 1080 this avoids copying 5,184,000 texels per frame, including the
unused depth copy. Both physical textures in each pair remain allocated.

### Offline verification

Sponge Mixin transformed the nine target classes from the installed Iris JAR in a
standalone harness with client-side hooks selected. Iris loaded the original ZIP.
The Intel Arc GL 4.6 driver linked the transformed terrain, water, shadow, deferred,
composite and final programs. A synthetic changing scene exercised the eight
full-screen passes. Readbacks of the final output and three histories agreed for
six frames, including a resize to 720p and back. A separate check exercised two
programs, repeated uniform uploads, a snapshot change and location reassignment.

| 1080p comparison | Original median | Optimized median | Faster paired samples |
| --- | ---: | ---: | ---: |
| First run | 7.081 ms | 6.405 ms | 41 of 41 |
| Repeat after resize | 6.878 ms | 6.250 ms | 39 of 41 |

Each run alternated 41 pairs of four-frame GPU timer queries. The harness supplied
synthetic buffers and uniforms and drove the passes outside Minecraft. Other GPU
workloads caused timing spikes and an earlier shorter run showed a slowdown.
These timings cover the full-screen passes and buffer transfers only. In-game
FPS, shadow geometry, mod interactions and the 1/2/4 GB targets remain unverified.

## Factory and rendering changes (2026-12-13)

Create 6.0.10 belt inventories reuse segment coordinates for the same origin, block
state and length. The cache includes both endpoints and bypasses custom controllers
and belts over 128 segments. Funnel, processing and crusher checks still read the
world every time. Fluid networks avoid empty traversal iterators and size the temporary
identity map from the number of targets. Track graph splits use a FIFO and successful
path lookups no longer create an empty fallback map.

Quest definitions compile progress keys and parent indices once per book. Every event
reads a fresh completion snapshot before applying objectives in book order. Inventory
checks resolve an item or tag once per scan. No team or inventory results survive the event.

Connected textures reuse render frames per worker and precompute the 256 possible tile
layouts. Neighbour queries stay live. Direct vanilla simple models bypass the context
stack.
The existing rolling average and sound ray tables also support Create Cyber Goggles
8.11.0 and Sound Physics Remastered 1.21.1-1.5.5.

### Isolated measurements

CPU values are medians of seven warmed batches on Java 21. The belt case uses the
transformed Create classes in a NeoForge JUnit fixture. The remaining CPU cases isolate
the named operation. The wide queue case stresses head removal on a synthetic workload.

| Operation | Before | After |
| --- | ---: | ---: |
| One coordinate lookup on a warm 32-segment belt | 22.94 ns | 6.68 ns |
| One inventory event on 256 synthetic quests, excluding slot reads | 27.72 us | 5.48 us |
| Render frame push, lookup and pop | 108.1 ns | 46.4 ns |
| Direction math for 32 rays, excluding world traversal | 2.38 us | 0.10 us |
| Enqueue and drain 2,048 entries | 352.54 us | 21.23 us |

Per-thread allocations fell from 40,880 to 272 bytes for the quest event and from
168 to zero bytes for the warmed render frame operation. The GPU test used the bundled
survey texture, a 960 x 540 offscreen framebuffer and Intel Arc Graphics. A clear and
horizon draw took 42.75 us before and 32.15 us after, using the median of nine batches
of 32 draws. All 7,776,000 blended pixels matched across 15 camera and time combinations.
The Minecraft client and saved worlds were never opened. Whole-pack FPS and MSPT remain
unmeasured.

## Create and Add-on Hot Paths (2026-12-04)

CFHCore ships the patches without modifying third-party JARs, game settings, graphics
quality, or saves. The target Create release is 6.0.10 (development artifact 6.0.10-280).
Add-on patches are gated to their own tested versions.

- **Stress networks:** Read entry values in the original `HashMap` iteration order
  instead of looking them up again. Still validate block entity identity live, remove
  stale members, and call the original speed methods. Custom maps and network subclasses
  retain the original algorithm. Keep synchronization and `setChanged()` calls. After
  removal, use an iterator rather than a stream to mark the same next member dirty.
- **Machine block entities:** Basin recipe lookup avoids temporary arrays for empty or
  single-value nodes and reuses FastUtil entries on multi-branch nodes. Candidate order,
  simulation, save data, redstone, and synchronization are unchanged. Stellar's existing
  behavior scheduler is untouched.
- **Fluid networks:** Use a deque instead of removing the first element of an array list
  during pressure propagation and network resets after pipe edits. Keep breadth-first
  order, duplicate entries, pump notifications, and loaded-chunk checks. Steady-state
  flow and capability simulation and execution are unchanged.
- **Package networks:** Lazily build an identity index at 16 links to find the first use
  of a link. Small lists and custom subclasses keep the linear search. Grouping, request
  order, random draws, dispatch, and inventory refresh are unchanged. Separately, index
  and merge large chain conveyor routing tables in batches, preserving route ordering,
  timeouts, and list identity.
- **Create rendering:** Generate unique moving-contraption light section keys in the
  original order without repeated checks in `LongArraySet.add`. Section coverage and
  render distance are unchanged.
- **Stellar 1.1.1fix:** Reuse the caller's exclusive matrix snapshot in the dynamic
  machine VBO queue, saving one copy per enqueue on that path. No shadows or instances
  are skipped. Configurations that do not use this path do not benefit.
- **Add-ons:** Slice & Dice 4.3.4 matches cutting recipes in one pass without copying the
  candidates. Design n' Decor 2.2b uses binary search for combined inventory dispatch.
  Create Cyber Goggles 8.8.5 and 8.8.12 use a rolling sum, preserving the 60-sample window
  and the original smoothing formula.

**Verification:** The build passed. At the time, `optimizationRegression` ran three fixed cases for
routing, light sections, and inventory boundaries. An isolated NeoForge entry point
checked five more cases for stress, machine candidates, fluid queues, package links, and
goggle throughput. Earlier bytecode checks covered the Create lighting and Stellar
matrix injection points and were not rerun. No client or save was opened, and no in-game
FPS or MSPT was measured. CFHCore 1.0.8 was atomically installed in the test instance.
The built and installed JARs shared SHA-256
`8F462D6DCEEDD94E96460C86768D32121A1EE697BB9144B6B7102FF4B80872B2`.
The instance backup directory retained the previous JAR.

## Dimension Registration, Startup, and Frame Time (2026-12-02)

- Filter only `minecraft:the_nether` and `minecraft:the_end` when
  `WorldDimensions.bake` populates the final `LEVEL_STEM` registry. New worlds, existing
  saves, and data packs share this path. The Overworld, custom dimensions, and
  `DIMENSION_TYPE` are untouched. Overworld-only registration remains stable; custom
  dimensions retain vanilla lifecycle checks. Dimension directories are not deleted.
  Saving may update the active dimension list in `level.dat`, so a full save backup is
  the reliable rollback point.
- Limit the bundled EMI global compatibility Mixin to the 364 classes present in the
  JAR. Remove 37 absent targets, including the intentionally omitted standalone entry
  point. External EMI, JEI, and their bridge are unchanged. The old logs contain 3,663
  matching missing-class warnings: 1,517 before the first screen, 851 during world
  loading before login, 111 between login and the first slow-server warning, and 1,184
  later. These are old log counts, not new startup timings.
- Precompute terrain smoothing's circular offsets and weights for ordinary radii and
  reuse them across columns and passes. Preserve scan and floating-point addition order,
  in-place updates, erosion masks, and the fallback for unusual radii. All 126 comparison
  grids matched the old algorithm. This measures equivalence, not world-entry time.
- Stop copying the toast queue when empty. Allocate the bundled EMI context wrapper only
  for quantity rendering. Allocate a vein mining packet only when the tracked state
  changes. UI behavior, item checks, packet conditions, and graphics settings remain the
  same.

**Historical log baseline:** Cold startup to the first screen was 65.105 s, world entry
was about 9.174 s, and spawn preparation was 872 ms. The 1.205 s JEI stage overlapped the
3.660 s external EMI stage and cannot be added to it. The server later reported a
cumulative backlog of 59 ticks (2,957 ms), not the duration of one tick. This does not
attribute the backlog to dimensions or recipe indexing.

**Verification:** A headless NeoForge 21.1.250 check loaded the built JAR and verified
normal and superflat presets, data packs providing both vanilla dimensions, custom
entries, and repeated registration. The target class was byte-identical in 21.1.268.
Archive checks retained the previous 2,286 translations. All 101 save files were
individually verified on backup before atomic JAR replacement; the installed JAR had
 the same SHA-256 as the artifact used in the headless check. No client or original
world was opened. New startup, early-tick, and frame times were not measured.

## Earlier Third-Party Patches

- **Farmer's Delight 1.3.4 (server):** For up to six Cooking Pot ingredients, use primitive
  masks and queues. Keep matching results, predicate order, recipe order, and inventory
  semantics. Larger inputs use the original NeoForge matcher.
- **Sound Physics Remastered 1.5.2 (client):** Use read-only tables for the initial ray
  angles. Keep the original intermediate rounding, ray count, world ray tracing,
  reflection count, and reverb. Sound quality settings are unchanged.
- **Create 6.0.10 (both sides):** Fix the inheritance of the earlier kinetic network
  Mixin. Avoid one lookup for an existing non-null network while preserving null and
  first-creation semantics.
- Withdraw three non-equivalent overwrites. Restore Belt tick hook sites required by
  Design n' Decor and Stellar, kinetic block entity `setChanged()`, and per-member
  network synchronization.
- Enable patches only for verified mod versions. Five earlier settings changes were
  reverted. No feature or quality setting was disabled for this round.

## Verification Limits

The `optimizationRegression` task checks recipe matching and predicate call order,
the original trigonometric expressions for 8-64 acoustic rays, render frame nesting
and FIFO reuse.

An isolated startup log from before the client launch restriction showed the three
optimization Mixins applying without errors. Subsequent checks were offline; the client
was not started by `runClient` or any other method. No gameplay regression was run on the
save, and no MSPT or frame-time gains were measured.

Compare performance only with the same world, load, and sampling window. Prioritize
server median and P95 MSPT for representative conveyors, kinetic networks, and batch
cooking. Use comparable user-captured frame times for the client. Other mods have no
samples yet; class names and injection frequency are not proof of a bottleneck.

## Simplified Chinese Translation Overlays

The CFHCore JAR adds 2,286 keys across 21 namespaces, based on the installed mod JARs and
their nested dependencies. It does not modify those JARs or duplicate bundled Simplified
Chinese keys in the same namespace. Shared Xaero World Map and Minimap keys use the same
translations. Empty source entries were not filled; key abbreviations and formatting
patterns were retained where appropriate. The instance already used Simplified Chinese;
no external resource pack was required.

Offline checks compared the target key set, UTF-8 JSON, placeholders, style codes, and
line breaks, and checked the JAR resources byte for byte. They do not replace in-game
layout checks.
