# CFHCore Agent Instructions

Read [STANDARDS.md](STANDARDS.md) before planning, editing, or reviewing changes. It is the normative source for this repository. This file is a checklist, not a replacement for the standards.

- Inspect the working tree and preserve unrelated changes, including staged work. Keep the diff focused and do not change gameplay in a style-only patch.
- Use English in project-owned files and commit messages. Keep CFHCore-owned English and Simplified Chinese language keys and placeholders in sync. Follow the upstream resource and translation overlay rules in the standards.
- Use tabs and explicit imports in new or edited project-owned code. Preserve the layout of upstream ports; make and mark only the necessary adaptations.
- Register each new Mixin config in the NeoForge metadata template. Document injector targets and injection points. Keep optional integrations and client-only classes out of unguarded common paths.
- Keep scratch work in `.temp/`. Do not commit downloaded dependencies, generated resources, or build output.
- Verify with `mc_gradle build` for Minecraft 1.21.1, NeoForge 21.1.x, and Java 21. Do not invoke the wrapper from a shell or launch a game client for verification, including through `runClient`. Keep regression checks targeted (at most ten unless the user directs otherwise).
- Review the final diff against the definition of done in the standards. Report any validation you could not run; do not claim it passed.
