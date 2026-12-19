# CWI texture studies

Use the user-supplied `CWI.zip`, identified by `CWI` in its manifest. All paths below are relative to
`overrides/kubejs/assets/kubejs/textures/`. The observations describe this copy of the pack. Keep
CFHCore's one-pixel inventory margin, sharp boundaries and noise-free finish even when an example
fills the canvas. Use these notes without the archive when it is unavailable.

[Local sheets](#local-sheets) / [Metal forms](#metal-forms) / [Assembly stages](#assembly-stages) /
[Light and depth](#light-and-depth) / [Blocks and states](#blocks-and-states) /
[Collection measurements](#collection-measurements)

## Local sheets

From the repository root, run the [study script](../scripts/cwi_study.py) with Python and Pillow 10.1+
if the archive is available. Replace the example path with the actual file.

~~~text
python .agents/skills/cfh-pixel-art/scripts/cwi_study.py "path/to/CWI.zip"
~~~

The script reads selected PNGs in memory and writes four labeled sheets to `.temp/cwi-study/`.
Read the 1x example first and inspect the 5x view for construction. Keep the archive and previews
out of version control. Never run pack scripts, extract the whole archive or ship reference pixels.

## Metal forms

Read `metals.png` across a row for one material and down a column for one form.

- **Thickness.** Follow silver from ingot to sheet. The ingot has a deep shadowed side below its
  light top. The sheet keeps the sloping face and reduces the wall to a thin lip. For CFHCore's
  `iron_ingot_trace` and `iron_sheet_trace`, cover the brightest marks. The thickness of the sample
  should still identify the input. For `iron_pair`, leave the rear edge visible above a contact shadow.
- **Openings.** A rod has a continuous dark underside. A spring interrupts that rail at every turn
  and leaves a hollow end. Wire loops back with a free tail. In `tube_bundle`, reserve the three
  openings first. Break the bright copper at each joint so the mouths stay separate at 1x.
- **Material.** Compare the same ingot in industrial iron, stainless steel and silver. Their brightest
  colors are `#B3B0B0`, `#FFFFFF` and `#EFF8FA`. The darker faces also shift from warm gray to pale
  rose-gray to blue-gray. Carry the hue into a connected midtone patch. For CFHCore's standard disks,
  keep the steel case and arm fixed. Expose the identifying metal above the count.

Across `item/materials/`, all 23 rods share one alpha mask, all 28 springs another, and all 24 wires
another. Ingot and sheet masks vary. Reuse geometry where the fabrication is identical. To test a
new family, draw two metals in two forms. Hide the labels, identify each form in grayscale, then
restore color and identify each metal. Correct the failing dimension before drawing the rest.

## Assembly stages

Compare `item/incomplete_items/incomplete_<name>` with `item/machine_parts/<name>` in `stages.png`.
Mint marks newly occupied pixels, coral marks removed pixels, and gold marks changes on pixels
visible in both images. Counts are observations on the same 16x16 grid, without image alignment.

| Part | Added | Removed | Changed in place | What explains the stage |
| --- | ---: | ---: | ---: | --- |
| steel_bearing | 27 | 0 | 23 | An inner sleeve narrows the opening. The center remains clear. |
| planetary_gearbox | 0 | 0 | 30 | Three pinions appear in the dark spaces around the hub. |
| engine_cylinder | 8 | 0 | 18 | A slotted top closes the cylinder. The side reflection stays fixed. |
| integrated_electron_tube | 35 | 0 | 13 | A raised rear tube changes the top profile above the brass feet. |
| steam_apparatus | 27 | 12 | 77 | A piston rises from the seat and overlaps the near lip. |
| industrial_pump | 65 | 2 | 92 | A second housing extends the axis of the open barrel. |
| steel_ring | 17 | 5 | 52 | A flat blank becomes a ring with an open bore. |
| industrial_iron_blade | 0 | 0 | 63 | The whole blade changes finish on the same silhouette. |

Locate the operation before editing. For a fitted component, draw the empty seat first, then let
the new part cover its contact area. Preserve the untouched casing. For a surface treatment, keep
the substrate recognizable. On `coated_film` and `sensitive_film`, distinguish the working window
or exposed layer in grayscale. A global tint alone can be mistaken for a different metal.

## Light and depth

Read row one of `surfaces.png` from left to right. The amount of white follows the reflecting surface.

- **steel_bearing**. The light moves from the outer lip to the opposite inner wall. The peak is
  `#979F9C`. Shade the bore of `journal_bearing` separately from the front face.
- **engine_cylinder**. Its 21 pure white pixels include a broad vertical band with a dark flank.
  Run the reflection along the piston shaft. Stop it under the cap.
- **precise_optical_lens**. One white pixel sits in a blue cluster. The mount is quieter. Put the
  brightest point inside the glass on `precision_scanner`. Keep the bezel distinct.
- **integrated_electron_tube**. Four pure white pixels sit on the glass. Brass catches a warmer
  cream. Separate glass and metal on `data_reader` by reflection color and footprint.

To diagnose flat metal, scan `engine_cylinder` from x=4 through 11 on row y=8, counting from zero.
The eight pixels read `5C6060 FFFFFF FFFFFF FFFFFF B0B0B0 B0B0B0 D7D7D7 353535`. The wide reflection
and narrower return light sit inside two distinct edges. On a CFHCore shaft, group the bright pixels
on the lit side. If the shaft is too narrow, omit the return light before sacrificing the contour.

Use `recesses.png` to check depth. Compare each silver part with the same cavity in the three
`item/molds/` rows. A raised piece catches light on its upper face and casts a dark lower wall.
Inside the mold, the upper wall is dark and the opposite lip catches light. For a scanner socket,
reverse the light on the inner wall alone. For a real through-hole, open the center to the slot.
Avoid a second outline around either feature.

## Blocks and states

Read rows two through five of `surfaces.png`. Coordinates start at zero in each 16x16 face.

- **Frame braces.** The top-left face of `block/model/building_blocks/frames/brass_frame.png` in
  the 32x32 atlas has six connected pale pixels at x=5..10 on rows 1 and 14. The ends darken.
  Follow the beam with a short highlight inside the edge. Preserve open space between the braces.
- **Observer.** In `block/observer/observer_side` and `observer_side_on`, only 44 pixels change,
  all within x=2..13 and y=6..9. The lamp warms the nearest rim. The back pair changes 20 pixels.
  On a machine indicator, keep casing edges and fasteners registered between states.
- **Furnace.** Split `block/furnace_front_on.png` into six vertical frames. Only 33 positions vary,
  all within x=4..11 and y=9..15. The metadata specifies two ticks per frame and no interpolation.
  Compare each frame to the first. Remove stray changes outside the opening and its lit rim.
- **Gravel.** Rank each six-color palette by increasing R+G+B. The andesite, basalt, claystone,
  granite and quartzite gravel tiles in `block/stones/` share all 256 ranks by position. Keep the
  geology consistent within a form. Change the cluster shapes for cobble or shale. Check a 3x3 repeat.

## Collection measurements

These medians cover nonempty 16x16 PNGs directly in each directory. Colors and pixels count visible
texels only. Bounds use separate width and height medians. Never use these numbers as pass thresholds.

| Family | N | Colors | Pixels | Bounds |
| --- | ---: | ---: | ---: | --- |
| item/machine_parts | 20 | 11 | 121.5 | 14x14 |
| item/materials | 123 | 9 | 87 | 14x11 |
| item/tools | 54 | 14 | 70 | 13x14 |
| item/ores | 99 | 8 | 101 | 13x11 |
| block/stones | 23 | 6 | 256 | 16x16 |
| block/ores | 55 | 8 | 256 | 16x16 |
