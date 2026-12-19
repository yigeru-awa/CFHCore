---
name: cfh-pixel-art
description: Draw or review CFHCore 16x16 items, assembly stages and blocks in the style of Create and CWI.zip.
---

# CFHCore pixel art

Read STANDARDS.md. Keep art-only requests separate from gameplay, registration and recipe changes.
Inspect the current PNG, its model, overrides and any component-driven variants. Distinguish a generated
item sprite from a rendered block or a UV atlas. Edit only the requested assets.

## Establish a visual reference

- Compare the target at 1x with nearby chapter items on light and dark slots. For Chapter II include
  journal_bearing, brass_charge, tube_bundle and steam_piston. Preserve these anchors unless requested.
  For a redraw, compare with the last accepted examples as well as the working tree.
- Use the [CWI studies](references/cwi-studies.md) for the supplied CWI.zip and the
  [visual studies](references/visual-studies.md) for Create examples, remedies and tutorial sources.
  Pick a pair that differs in the feature being drawn. Identify what stays fixed, what changes and
  which surface takes the strongest light. Apply those decisions to original art.
- When a style is unsettled, test one demanding shape and a close neighbor before expanding a whole set.
  A bearing and a blank, or an ingot and a sheet, reveal different problems from a single polished icon.

## Choose a CWI comparison

- [Metal forms](references/cwi-studies.md#metal-forms). Keep the shape fixed to compare metals.
  Cover the glint and check the midtones. Keep the metal fixed to compare shapes. Check thickness,
  cut edges and overlaps in grayscale.
- [Assembly stages](references/cwi-studies.md#assembly-stages). Preserve untouched areas. Show the work
  at the bore, cap or socket. Break the silhouette when a new part projects.
- [Gloss and depth](references/cwi-studies.md#light-and-depth). Use a band on polished metal, a point
  on glass and reversed shading inside a recess.
- [Machine states](references/cwi-studies.md#blocks-and-states). Lock the casing, seams and UVs.
  Limit changes to moving parts, the active opening and light on its nearest lip.

Do not infer rust, dirt or noise from the pack name. Use the studies offline or regenerate the
[comparison sheets](references/cwi-studies.md#local-sheets) from the supplied pack.

## Draw at native size

1. Work on the 16x16 grid with exact pixel tools. Use Pillow or Blockbench as requested. Keep one
   transparent pixel around CFHCore inventory sprites. Preserve existing cutouts, animated strips,
   overlays and UV mappings. Avoid filtered scaling, resampled source art, random grain and dithering.
2. Block in the principal mass and cut out holes. Check the silhouette and the largest interior gap
   at 1x. Give the operation a structural cue, such as a handle, an open bore or two overlapping plates.
   Keep a straight diagonal on a regular step. Change run length gradually as a curve turns.
3. Establish [crisp boundaries](#crisp-boundaries) before shading. Light items from the upper left.
   Turn the shading around inside a bore. Cast a short shadow where a collar overlaps a shaft.
4. Reserve strong contrast for the part that explains the object. Wrap reflections around curved metal,
   put a short glint over tinted glass and leave matte surfaces quiet. Keep steam and precision devices
   mechanical. Check that a single light source explains the highlights across the assembly.
5. Keep the same base geometry for metal variants of the same part. Preserve a visible material patch
   away from the count overlay. Distinguish different operations even in grayscale. Reuse component
   models for variants. Do not add item registrations to recolor sprites.

For blocks, see [tiles and UVs](references/visual-studies.md#tiles-and-uvs) before detailing.
Test a 3x3 repeat early for terrain. Check a machine on its actual faces, including the inventory angle.
Keep the scale of a painted pixel consistent on adjacent faces.

## Crisp boundaries

The outer silhouette, holes and joints between distinct parts must read as clean cuts at 1x.

- Draw a continuous, one-pixel-wide contour on the solid side of an inventory silhouette. Use a dark
  local material color. Keep cutouts clear and the transparent margin intact. Use only 0 or 255 alpha
  on static item sprites. Never feather, blur, anti-alias or blend edge pixels toward the slot color.
- Check the opaque colors too. A fringe of intermediate gray, a second parallel rim or a highlight
  running along the outside can soften an edge even at full opacity. Remove the fringe and place
  reflections inside the contour. Turn curves by changing pixel runs, preserving the boundary color.
- At a material joint, make a direct value step. When two similar values touch, put one shared dark
  seam on the recessed side. Do not sandwich an intermediate color between the surfaces or outline
  both sides. Keep gradients within a single surface. Leave seamless tile borders open.
- Reject a draft if the rim disappears, doubles or looks fuzzy against either slot at native size.
  Repair the edge pixels before adding detail. See [boundary examples](references/visual-studies.md#boundary-examples).

## Material colors

These CWI material samples run from shadow to highlight. Select only steps that visibly separate surfaces.
Keep steel darker than iron, copper shadows red-brown and brass highlights pale yellow.

~~~text
steel   302f36 404045 585d60 7f8886 979f9c
iron    3b3a3b 626262 898989 b1b1b1 d8d8d8 f0f0f0 ffffff
brass   602f24 8b5238 b57849 cd9c52 fbcc68 ffeb94 fff9c7
copper  582525 7b3633 9d4641 c45d52 e27d5e ffc483 ffe1a3
~~~

## Review

Use Python and Pillow from the repository root. Pass one static PNG or a directory of peers.
Replace the example input paths with your sprites. The script sorts by filename. To group close
neighbors, stage numbered copies in a separate .temp/ directory. Keep preview files outside the input
directory. The default sheet shows both slot backgrounds.
Add --study for silhouette, grayscale, color and a simulated stack of 64 at native size and 4x.
Use the last view to test stackable items only. The actual font may differ. Block mode repeats opaque tiles.
Use --edges to compare the full item and its exposed contour on dark and light slots. Check interior
material boundaries in the full image and in grayscale. The contour view only shows contact with air.

~~~text
python .agents/skills/cfh-pixel-art/scripts/review.py item .temp/candidates .temp/items.png
python .agents/skills/cfh-pixel-art/scripts/review.py item .temp/candidates .temp/study.png --study
python .agents/skills/cfh-pixel-art/scripts/review.py item .temp/candidates .temp/edges.png --edges
python .agents/skills/cfh-pixel-art/scripts/review.py block .temp/tiles .temp/repeat.png
~~~

- At 1x, compare neighbors without filenames. Identify the form in grayscale and the metal in color.
  If a form is unclear, change the mass or gap first. If two parts merge, separate their values.
  For stackable items, check the material patch with the count visible.
- At 4x, inspect the continuity of highlights, corners, tangencies and stray marks. The isolated count
  only detects a color with no equal neighbor among eight adjacent pixels. A needle tip can be deliberate.
  A row of paired bright flecks can still look noisy. Never optimize for a count of zero.
- Recheck at 1x against the previous art and the rest of the family. Preserve intentional asymmetry,
  moving-part clearance, model references and unrelated files. Use the repository build and deployment
  instructions for mod updates.
