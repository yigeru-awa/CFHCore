---
name: cfh-pixel-art
description: Draw, restyle or review CFHCore 16x16 Minecraft item and block PNGs using CWI material ramps, clustered pixels and Create-era mechanical silhouettes. Use for ores, stones, metal parts, machine faces and variant families.
---

# CFHCore pixel art

Read STANDARDS.md. Inspect the current PNGs and the nearest chapter peers before changing them. For Chapter II compare the first four Chapter I parts (journal_bearing, brass_charge, tube_bundle, steam_piston). Preserve these anchors unless requested. Work on art only unless the request includes mechanics. Never duplicate item registrations to obtain color variants.

## Reference evidence

Measured from the supplied CWI.zip under overrides/kubejs/assets/kubejs/textures, direct nonempty 16x16 PNGs only. Columns give family, sample count, median visible RGBA colors, occupied pixels, and median width by height. These are guides, not pass criteria.

| Family | N | Colors | Pixels | Bounds |
| --- | ---: | ---: | ---: | --- |
| item/machine_parts | 20 | 11 | 121.5 | 14x14 |
| item/materials | 123 | 9 | 87 | 14x11 |
| item/tools | 54 | 14 | 70 | 13x14 |
| item/ores | 99 | 8 | 101 | 13x11 |
| block/stones | 23 | 6 | 256 | 16x16 |
| block/ores | 55 | 8 | 256 | 16x16 |

The archive is optional. If available, inspect individual PNGs in memory. Do not run pack scripts, extract whole archives or ship reference sprites. For a new part study steel_bearing, engine_cylinder and precise_optical_lens. For geological families compare cobbled_granite, shale and quartzite_gravel at native size.

## Draw

- Use Pillow at native 16x16 when requested for this project. Plot exact cells, with no smoothing, dithering, resampling or random grain. Use nearest-neighbor only to enlarge previews.
- For inventory sprites reserve one transparent pixel on every side. Block faces fill the tile. Preserve cutouts, animated strips, overlays and UV layouts when applicable.
- Begin with the silhouette. Distinguish operations by structure at 1x. Use a broad band for an ingot, a thin diagonal for a sheet and offset layers for paired records. Within one family keep geometry fixed across metals. Put material color on a tab or rim visible at 1x.
- Light from the upper left. Place a short connected reflection on the outward curve, midtones on the broad face and a darker lower lip. Shade the inner wall of a bore in reverse. Use the darkest local material shade on the silhouette. Reserve very dark pixels for contact gaps. Avoid uniform black outlines.
- Build low-tech machines from observable parts. Use a spindle and pivot arm on a drive, a needle on a dial, stacked drawers on an archive. Keep bright accents confined to functional details. Avoid neon screens in the steam and precision chapters.
- For rock, group adjacent values into irregular connected facets. Use larger rounded clasts for cobble, horizontal breaks for shale and smaller clusters for gravel. Check a 3x3 repeat for bright seams and obvious stripes. Keep ore veins distinct from the host by hue and connected shape.
- Sampled ramps below run from shadow to highlight. Select steps as needed. Steel is darker than iron. Keep copper shadows red-brown and brass highlights pale yellow. Mix materials only at actual part boundaries.

~~~text
steel   302f36 404045 585d60 7f8886 979f9c
iron    3b3a3b 626262 898989 b1b1b1 d8d8d8 f0f0f0 ffffff
brass   602f24 8b5238 b57849 cd9c52 fbcc68 ffeb94 fff9c7
copper  582525 7b3633 9d4641 c45d52 e27d5e ffc483 ffe1a3
~~~

## Review

From the repository root run the bundled script with Python and Pillow. Give a PNG or a directory of static PNGs. Use a separate output path under .temp.

~~~text
python .agents/skills/cfh-pixel-art/scripts/review.py item src/main/resources/assets/cfhcore/textures/item .temp/items.png
~~~

Use block mode for opaque tiles. Review the sheet at 1x and zoomed. Isolated colors are prompts for inspection, including intentional pins and glints. Merge stray speckles into neighboring clusters. Compare before and after on light and dark inventory backgrounds. Confirm that all intended variants remain readable and untouched files retain their bytes. Follow the repository build and deployment instructions.
