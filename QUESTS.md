# CFHCore quests and teams

CFHCore builds and initializes the `core`, `quests` and `teams` modules under
`com.onehumanawa.cfhcore.content.slate`. They come from the Slate 1.1.0 NeoForge releases.
See `src/main/resources/LICENSE_slate-*` for their MIT license notices.

## Quest book

On first startup, `CampaignImport` reads `config/cfhcore/quests.json` if it exists.
Otherwise it loads the bundled `data/cfhcore/quests/book.json`. After import, use the quest
editor or edit `book.json`, `chapters/` and `lang/zh_cn.json` under `config/slate/quests/`.
These files take precedence over the original campaign.

The quest graph and editor preview draw connections without arrowheads.

Precision instruments call `QuestsApi.progress` for `custom` objectives with a
`value` of `cfhcore:precision/<action>`.

## Progress migration

On the first migration, CFHCore reads the world's `data/cfhcore_quests.dat` and writes
progress and individual reward claims to `slate/quests/progress/<UUID>.json`. It leaves
the original file in place and skips migration if the progress directory already exists.
Each member inherits their former team's shared counts. Players must recreate their teams.

## Verification

Run `gradlew questRegression` to check the bundled campaign. Add
`-PslateInstance=<instance-directory>` to test migration using a copy of the
`Chapter One Test` save.
