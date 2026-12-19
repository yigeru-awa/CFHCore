# CFHCore Agent Instructions

Read [STANDARDS.md](STANDARDS.md) before planning, editing, or reviewing changes. It is the normative source for this repository. This file is a checklist, not a replacement for the standards.

- For CFHCore item or block texture work, read and apply [.agents/skills/cfh-pixel-art/SKILL.md](.agents/skills/cfh-pixel-art/SKILL.md).
- Inspect the working tree and preserve unrelated changes, including staged work. Keep the diff focused and do not change gameplay in a style-only patch.
- Use English in project-owned files and commit messages. Keep CFHCore-owned English and Simplified Chinese language keys and placeholders in sync. Follow the upstream resource and translation overlay rules in the standards.
- Use tabs and explicit imports in new or edited project-owned code. Preserve the layout of upstream ports; make and mark only the necessary adaptations.
- Register each new Mixin config in the NeoForge metadata template. Document injector targets and injection points. Keep optional integrations and client-only classes out of unguarded common paths.
- Keep scratch work in `.temp/`. Do not commit downloaded dependencies, generated resources, or build output.
- Use `mc_gradle` for Gradle tasks. If the tool is unavailable, run the same tasks and arguments
  directly through the repository wrapper from the project root. For verification, use `mc_gradle build`
  or, in fallback mode, `.\gradlew.bat build` on Windows or `./gradlew build` on macOS and Linux.
- Target Minecraft 1.21.1, NeoForge 21.1.x, and Java 21. Never launch a game client for verification,
  including through `runClient`. Keep regression checks targeted (at most ten unless the user directs otherwise).
- After each successful CFHCore mod update, deploy the newly built production JAR to the local Create Forge of Horizons modpack before reporting completion. Do this automatically without asking for another reminder or confirmation. Skip deployment for documentation-only changes.
  - The approved `mods` directory is `file:///D:/Create%20Forge%20of%20the%20Horizons/ModPack/.minecraft/versions/Create%20Forge%20of%20Horizons/mods`. Decode the file URI and verify the resolved path. If this instance is missing or running, report the blocker. Do not choose another instance or stop Minecraft.
  - Deploy the companion `horizonos-earlywindow.jar` alongside CFHCore and verify both SHA-256 hashes. For this instance, set `earlyWindowControl = true` and `earlyWindowProvider = "horizonos"` in `config/fml.toml`. Preserve other settings. Never bundle the early-window service in the gameplay JAR.
  - Directly replace the installed CFHCore JAR without keeping a backup. If the filename changes, install the new JAR and remove only the verified old CFHCore JAR so the instance does not load duplicate copies. Leave all other mods untouched. Check that the installed JAR's SHA-256 matches the build artifact and report the result.
- Review the final diff against the definition of done in the standards. Report any validation you could not run; do not claim it passed.
