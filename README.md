# CFHCore

CFHCore implements the campaign, machines, world generation and interface for
**Create: Forge of Horizons**. The project targets Minecraft 1.21.1, NeoForge
21.1.x and Java 21. [Development standards](STANDARDS.md) cover changes to the
code and assets. The [quest guide](QUESTS.md) describes the campaign files and
how to preserve existing player progress.

## Building

Run `mc_gradle build` from the project root. When that tool is unavailable,
use `.\gradlew.bat build` on Windows or `./gradlew build` on macOS and Linux.
Gradle resolves the Java 21 toolchain. The build runs the headless checks below.
Keep game clients closed during deployment and never start a client for verification.

If the required world generation files are missing, the first build runs the
data generator before packaging. Later builds reuse `src/generated/resources`.
Run `mc_gradle runData` after changing a generator or preset to refresh that
directory. Handwritten resources take priority and generator caches stay out
of both archives.

Both artifacts in `build/libs/` belong in the instance's `mods/` directory.

| Artifact | Responsibility |
| --- | --- |
| `cfhcore-<mod_version>.jar` | NeoForge mod, game resources, data packs and compatibility hooks |
| `horizonos-earlywindow.jar` | FML window provider, startup labels, font and license |

The early window needs `earlyWindowControl = true` and
`earlyWindowProvider = "horizonos"` in `config/fml.toml`. FML discovers it before
the gameplay module loads. Keep the service descriptor in the separate JAR.

## Source map

Paths below start at [the main Java package](src/main/java/com/onehumanawa/cfhcore).

| Area | Entry point or directory |
| --- | --- |
| Startup and registration | `CFHCore`, `CFHAllContentRegistries`, `client/CFHClient` |
| Network protocol | `net/CFHPayloads` registers analysis reports and held mining modes |
| Campaign restrictions | `content/processing` filters recipes, loot, trades and viewer entries |
| Precision engineering | `content/precision/analysis` owns disk state and reports, `optics` owns belt processing, `client` owns rendering |
| Chain mining | `content/ultimine` shares shapes and eligibility rules, while the server rechecks every action |
| Interface | `content/gui/client` contains the shared shapes and controls, with `artwork`, `menu`, `inventory` and grouped Mixins |
| Ported features | `content/slate` for quests and teams, `content/worldgen` for terrain, `foundation/ctm` for connected textures |
| Integration | `compat/<mod>` contains optional adapters, `foundation/integration` provides early Mixin checks |
| Hot paths | `foundation/optimization/algorithm` contains testable algorithms, `mixin` connects them to version-checked targets |

Keep [assets and data](src/main/resources) under their resource namespaces.
Declare every Mixin configuration in the [NeoForge metadata template](src/main/templates/META-INF/neoforge.mods.toml).
Edit the two CFHCore language files together. The [early-window build](gradle/early-window.gradle)
selects the `cfhcore.boot.*` labels for [startup code](src/earlyWindow/java).
Generated resources and local dependencies stay outside version control.

## Verification

[Gradle dependency rules](gradle/dependencies.gradle) keep optional mods off the
gameplay runtime classpath. [Verification tasks](gradle/regression.gradle) run
from [src/regression/java](src/regression/java). The Gradle source set retains
the name `optimizationTest` for compatibility with existing task and IDE names.

| Task | Checks |
| --- | --- |
| `campaignRegression` | Campaign exclusions and processing output order |
| `precisionRegression` | Saved scans, trace recipes, reference disk models and archive ingredients |
| `questRegression` | Campaign import, Markdown line breaks, styles and link hit boxes |
| `miningRegression` | Mode order, traversal limits, charging, expiry and selected edges |
| `strataRegression` | Rock placement over seed and chunk boundaries |
| `commandControlsRegression` | Control states, panel geometry, hit targets and recipe crops |
| `optimizationRegression` | Create and NeoForge behavior including recipe assignments and routing |
| `irisRegression` | Render history handoff and fallback |
| `packagingRegression` | Class references, optional APIs, client boundaries, Mixins, world data, translations and services |

See [performance measurements](docs/performance.md) for test conditions and
[the historical pack review](docs/modpack-analysis.md) for the earlier modpack
snapshot. [License and attribution](LICENSE.md) cover the project and its ports.
