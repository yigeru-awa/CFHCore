# Visual studies for CFHCore

Use the relevant study when planning a drawing or diagnosing a weak draft. The examples translate
the linked tutorials into local art decisions. CWI colors, transparent margins and chapter technology
are project choices. The guidance works offline.

## Read the references

Jasper Boerstra discusses consistency across a pack in the
[Minecraft texture interview](https://www.minecraft.net/en-us/article/try-new-minecraft-textures).
For CFHCore, compare how adjacent items handle light, edge thickness and apparent scale. A gauge
and a scanner can share brass and glass without sharing the same outline.

Study the installed Create JAR under `assets/create/textures/item/` in memory. Check which PNG the
model actually uses. A full square can be a sheet of UV regions. The
[Create component gallery](https://github.com/Creators-of-Create/Create/wiki/Crafting-Components)
provides historical examples. Use the installed version for the current artwork.

| Compare in Create 6.0.10 | Look for | Apply to a new drawing |
| --- | --- | --- |
| brass_ingot and brass_sheet | Deep side wall vs thin lip | Change thickness before changing hue. |
| brass_sheet and golden_sheet | Brown shadows vs yellow | Compare midtones with the brightest pixels covered. |
| incomplete_precision_mechanism and precision_mechanism | Same outer body | Show progress at the working center. |
| electron_tube and goggles | Glass in a subdued fitting | Keep the glint compact and the frame clear in shadow. |
| propeller and whisk | Clear gaps between blades and loops | Preserve gaps between tubes, spokes and handles. |

## Shape before finish

[16x16 icon study](https://creativefreedom.co.uk/icon-designers-blog/designing-small-icons-in-photoshop/)
and [Pedro Medeiros on cluster sketching](https://saint11.art/pixel_art_articles/article2/) suggest a
useful test. Choose the view that reveals the working feature and draw its largest connected shapes.
For a front-facing drive, reserve room for the platter, hub and moving arm. For a hand tool, let the
grip project beyond the housing. A realistic perspective can cost the only visible opening.

At 1x, hide the name, then inspect the silhouette. If it reads as a box, decide which edge a real
part would break. If a box is correct, as on a drive, check the grayscale interior instead.
Keep a cutout open against both slot backgrounds. Avoid accidental corner contact between two shapes.
For a slope of two across to one up, keep that rhythm until the plane turns. On a circular rim,
lengthen the runs near the horizontal tangent and shorten them into the diagonal.

## Value and edges

[Derek Yu's worked corrections](https://derekyu.com/makegames/pixelart2.html) start by simplifying
values. In grayscale, locate the darkest gap, the broad face and the brightest working edge.
If the case wins attention over the sample, reduce the frame's contrast or thickness. If two
materials merge, adjust the lightness of a whole plane before adding an outline.

Adapt [Derek Yu on selective outlines](https://www.derekyu.com/makegames/pixelart.html) and
[Pedro Medeiros on banding](https://saint11.art/pixel_art_articles/article5/) to CFHCore's sharp edges.
Tint the outline to match the material while keeping its value distinct. On a lit lip, move the
reflection one pixel inward. Where two staircase edges run side by side, shorten the inner reflection
or merge it into its own plane. Preserve the outer contour.

## Boundary examples

Scan a row across the suspect edge at integer zoom. Each cell should belong to the background, a
specific surface or a physical seam. A fully opaque intermediate shade used only to smooth the
transition still creates a halo. Check at 1x again after the correction.

| Location | Fuzzy transition | Clear transition |
| --- | --- | --- |
| Steel shell | Air, pale gray fringe, gray edge, silver face | Air, dark steel edge, silver face |
| Bearing bore | Gold fading through beige into the hole | Brass lip, dark inner edge, open hole |
| Lens in bezel | Blue-gray haze spanning metal and glass | Brass, one recessed edge, saturated glass |
| Disk label | Several similar gray rows below the metal | Metal tab, one contact shadow, steel body |

For example, read these steel cross sections from outside to inside. Each symbol is one texel.
The dot is transparent, D is dark steel, M is a midtone, H is the reflection and F is the face.

~~~text
..MMDMHFF   gray halo and stacked edge shades
..DHHFFFF   single contour and a short reflection inside the metal
..DFFFFFF   same boundary away from the highlight
~~~

On a diagonal, adjacent runs can meet at a corner. Preserve the step rhythm without filling the
corner with gray. A thick side wall is valid when it describes visible depth and turns with the form.
If it follows the entire silhouette at constant width, check whether it is an accidental second border.
The edge preview isolates opaque cells sharing a side with air, including holes. It cannot detect
blending between two opaque parts. Inspect those joins on the grayscale preview.

## Light and materials

[Medeiros on shading](https://saint11.art/pixel_art_articles/article4/) distinguishes the lit face
from the sharp reflection. His [color study](https://saint11.art/pixel_art_articles/article6/)
explains the role of temperature and saturation. Choose a midtone for the material, then a visible
light and shadow. Introduce an extra shade only where it describes a change of surface.

| Part | Place the light | Check at inventory size |
| --- | --- | --- |
| Bearing | Light the upper-left lip and opposite inner edge. | Keep the bore open and its near wall dark. |
| Piston or pipe | A narrow axial highlight beside a broad midtone | Shade the shaft under the collar. |
| Glass lens | Curve a pale glint over a tinted face. | Give a flat terminal a broader, quieter reflection. |
| Copper and brass | Red-brown to peach or brown to cream | Keep the light direction consistent across joins. |
| Cast housing | Keep planes subdued and glints on machined edges. | The dial or lens should draw the eye. |

The [metal study at GameDev Academy](https://gamedevacademy.org/metallic-pixel-art-tutorial/) shows
how a reflection follows a curved rim. Use that shape cue without adding decorative sparkles.

## Noise and small details

Apply the cluster and noise sections of
[Cure's Pixel Art Tutorial](https://pixeljoint.com/forum/printer_friendly_posts.asp?TID=11299)
and [Nitgo's texture guide](https://www.planetminecraft.com/blog/nitgo-s-guide-to-pixel-art-and-textures/).
Toggle a suspect pixel or small cluster off and on at 1x. Restore it if it clearly describes the
needle pivot, an opening, a curve turn or a justified reflection. Remove filler. Do not scatter
highlights or add a second pixel solely to satisfy a counter.

In Create 6.0.10, the review script counts 18 isolated pixels on precision_mechanism
and 5 on incomplete_precision_mechanism, with 151 occupied pixels on each. The counter measures
local adjacency. It cannot recognize a gear tooth, a deliberate glint or a distracting repeated stripe.

## Inventory checks

Use the study view from the skill entry point. Test difficult neighbors together before recoloring.
Try the revision only when the symptom appears in the current draft.

| Confusion | Diagnostic | Revision to try |
| --- | --- | --- |
| Coated and sensitive film | Same contour and diagonal glare | Reveal a window or clip a corner on the substrate. |
| Spectral traces | Bright frames look like buttons. | Recess the frame. Show thickness, a thin edge or two layers. |
| Reference disks | Count hides most of the mark | Place a tab above the count. Share the body across metals. |
| Gauge and scanner | Both read as medallions. | Contrast a needle and stem with a curved lens and grip. |
| Plate and bearing | Both read as a ring. | Show a thin cut edge on the plate and a deep bore in the bearing. |

For example, in one reference disk draft, only 20 pixels across the bottom two label rows changed
between metals. The simulated 64 and its shadow covered 11. Move a color cue onto an exposed edge
before adding extra shine. This is a preview example. Check the actual stack limit and ignore the
count on single-stack tools and data_disk.

## Tiles and UVs

Use the [Blockbench Minecraft Style Guide](https://www.blockbench.net/wiki/guides/minecraft-style-guide/)
for pixel density, item lighting and early tiling.
[SLYNYRD's tile studies](https://www.slynyrd.com/blog/2020/5/21/pixelblog-28-side-view-tiles)
show how cluster spacing and contrast affect a repeated surface.

- At two or three values, repeat a terrain tile 3x3. Follow seams across both axes and inspect the
  four-tile intersections. Move a conspicuous repeating landmark or lower its contrast. Keep larger
  rounded clasts for cobble, horizontal breaks for shale and smaller clusters for gravel.
- Compare ore and host together. Keep the host's value grouping intact. Let the vein read as a connected
  mineral shape instead of isolated colored flecks.
- Inspect a machine in its model. A one-unit lip normally samples one texel across its thickness.
  Check for stretched glints and inconsistent neighboring pixel sizes on top, sides and underside.
  A trim atlas or dial need not tile. Use geometry for silhouette changes and paint for shallow seams.
