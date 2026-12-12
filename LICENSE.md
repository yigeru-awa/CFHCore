# CFHCore License

Copyright (c) 2026 OneHumanAwa

The contents of this repository are licensed separately for "code" and "art assets," and include MIT-licensed content originating from third parties. The following terms shall prevail over any other statements in the repository; where an individual file carries its own license header, the statement in that file shall control.

| Content                | Scope                                                                                                                                                      | License                             |
|------------------------|------------------------------------------------------------------------------------------------------------------------------------------------------------|-------------------------------------|
| Source code            | `src/main/java`, `*.gradle`, `gradle.properties`, `settings.gradle`, data generation and scripts                                                           | CC BY-SA 4.0                        |
| Art and audio assets   | Models, textures, fonts, sound effects, music under `src/main/resources`; scene/animation data in `assets/**`; and the project logo and promotional images | All Rights Reserved                 |
| Third-party components | See Section 3 below                                                                                                                                        | Governed by their original licenses |

---

## 1. Code: CC BY-SA 4.0

SPDX-License-Identifier: `CC-BY-SA-4.0`

Except for the content expressly excluded in Sections 2 and 3, the source code of this project is licensed under the **Creative Commons Attribution-ShareAlike 4.0 International License**.

You are free to:

- **Share** — copy and redistribute the material in any medium or format;
- **Adapt** — remix, transform, and build upon the material;
- for any purpose, including commercial purposes.

Under the following terms:

- **Attribution** — You must give appropriate credit (naming the original author OneHumanAwa and the project CFHCore, and providing a link to this license), and indicate whether changes were made;
- **ShareAlike** — If you remix, transform, or build upon the code, you must distribute your contributions under the same license as the original;
- **No additional restrictions** — You may not apply legal terms or technological measures that legally restrict others from doing anything the license permits;
- **No warranties** — No express or implied warranties are provided.

Full license text (official legal code):
<https://creativecommons.org/licenses/by-sa/4.0/legalcode.en>

## 2. Art Assets: All Rights Reserved

SPDX-License-Identifier: `LicenseRef-All-Rights-Reserved`

The **art and audio assets** of this project (including but not limited to models, block/item textures, GUI textures, fonts, shaders, sound effects and music, scene and animation data under `src/main/resources`, as well as the project logo, icons, promotional images, and screenshots) are copyrighted by OneHumanAwa, and **all rights are reserved**.

Without the prior written permission of the copyright holder, you may not copy, distribute, modify, sublicense, publicly communicate, or use the aforementioned assets for commercial purposes. You may use this mod as a whole in modpacks and in video/livestream content creation, provided that the asset files are not modified and are not separately extracted and distributed, and that the mod name and author are credited.

> Note: The "All Rights Reserved" in this Section applies only to original assets of this project. Third-party assets listed in Section 3 remain governed by their original licenses and are not subject to this Section.

## 3. Third-Party Components and Acknowledgements

### 3.1 Burner Block's model & textures: Create Diesel Generators (MIT)

```
MIT License

Copyright (c) 2023 George VI

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```

### 3.2 Minecraft and NeoForge

This project is a Minecraft mod and depends on Minecraft (Mojang Studios) and NeoForge for operation. The relevant code, assets, and trademarks belong to their respective owners and are governed by their respective end-user license agreements (EULA) and license terms, and are not within the scope of the licenses granted in this document.

### 3.3 Other Mods

This project may reference APIs or optional compatibility logic of other mods. The copyrights and licenses of such components belong to their respective authors, and they are invoked solely through their public interfaces.

### 3.4 Xaero World Map Simplified Chinese supplemental translations (MIT)

The Xaero World Map language supplement uses and adapts translations from [XWM-Chinese](https://github.com/YangYuS8/XWM-Chinese/tree/9306540db1319accedf62b76670069c471650f8b), copyright (c) 2024 Dongsen Yang. The upstream translations and their adaptations remain MIT-licensed, with the original notice retained in [XWM-Chinese.txt](src/main/resources/META-INF/licenses/XWM-Chinese.txt) and included in the mod JAR.

### 3.5 CFH Orbit UI and CFH Orbit Han typefaces (SIL OFL 1.1)

- [CFH Orbit UI](src/main/resources/assets/cfhcore/font/orbit_ui.ttf) is a renamed static subset of [Inter](https://github.com/rsms/inter), version `4.001;git-66647c0bb`. Copyright 2020 The Inter Project Authors. The instance uses optical size 14 and weight 450. It includes the source's printable Latin, Greek, Cyrillic and symbol glyphs, excluding the regular space to keep Minecraft's native space advance. See [Inter-OFL.txt](src/main/resources/META-INF/licenses/Inter-OFL.txt).
- [CFH Orbit Han](src/main/resources/assets/cfhcore/font/orbit_han.ttf) is a renamed static subset of [Noto Sans SC](https://fonts.google.com/noto/specimen/Noto+Sans+SC), version `2.004-H2`. Copyright 2014-2021 Adobe, with Reserved Font Name 'Source'. The instance uses weight 500 and retains common Chinese characters (GB 2312 level 1), Chinese punctuation and selected additional characters used by Minecraft and the modpack. See [NotoSansSC-OFL.txt](src/main/resources/META-INF/licenses/NotoSansSC-OFL.txt).

Both modified fonts remain under the SIL Open Font License 1.1 and ship with their full original notices in the mod JAR. Original variable-font inputs were obtained from the [Google Fonts collection](https://github.com/google/fonts/tree/main/ofl) and identified by SHA-256:

- `ofl/inter/Inter[opsz,wght].ttf`: `29160a80ff49ddcab2c97711247e08b1fab27a484a329ce8b813d820dc559031`
- `ofl/notosanssc/NotoSansSC[wght].ttf`: `a3041811a78c361b1de50f953c805e0244951c21c5bd412f7232ef0d899af0da`

### 3.6 Galactic survey sky texture

The [galactic survey texture](src/main/resources/assets/cfhcore/textures/sky/galactic_survey.png) composites and grades the galactic-coordinate Milky Way and bright-star layers from [Deep Star Maps 2020](https://svs.gsfc.nasa.gov/4851/), visualized by Ernie Wright. Credit: NASA/Goddard Space Flight Center Scientific Visualization Studio. Gaia DR2: [ESA/Gaia/DPAC](https://gea.esac.esa.int/archive/documentation/GDR2/Miscellaneous/sec_credit_and_citation_instructions/). See [NASA's media usage guidelines](https://www.nasa.gov/nasa-brand-center/images-and-media/) and the [packaged attribution](src/main/resources/META-INF/licenses/DeepStarMaps2020.txt). No endorsement is implied.

## 4. Disclaimer

This software is provided "as is," without warranty of any kind, express or implied, including but not limited to the warranties of merchantability, fitness for a particular purpose, and noninfringement. In no event shall the authors or copyright holders be liable for any claim, damages, or other liability, whether in an action of contract, tort, or otherwise, arising from, out of, or in connection with the software or the use or other dealings in the software.