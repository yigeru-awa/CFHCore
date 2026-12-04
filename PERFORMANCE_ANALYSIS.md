# CFHCore Modpack Performance Notes

Environment: Minecraft 1.21.1, Java 21, NeoForge 21.1.250 for development and NeoForge
21.1.268 for the test instance. These changes were made against verified versions.
Mod sizes and Mixin counts are not treated as measures of performance.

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

**Verification:** The build passed. `optimizationRegression` runs three fixed cases for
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

An earlier standalone regression compared NeoForge recipe matching results and predicate
call order and confirmed bit-for-bit output for 8-64 acoustic rays. Those cases are not
part of the current `optimizationRegression` task.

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
