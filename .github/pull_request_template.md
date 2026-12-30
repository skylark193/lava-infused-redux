<!-- PR titles must follow Conventional Commits — the title becomes the squash-merge commit message:
     feat: ... | fix: ... | docs: ... | refactor: ... | chore: ... | test: ... | ci: ... | build: ... | perf: ... -->

## Summary

- What this pull request contains and why.

## Checklist

- [ ] `./gradlew build` passes locally (CI runs it automatically; merge is blocked until checks are green)
- [ ] New/changed player-facing strings have translations in `src/main/resources/assets/lava_infused_redux/lang/en_us.json`
- [ ] Data-driven content regenerated with `./gradlew runData`, if applicable
- [ ] `CHANGELOG.md` updated under `[Unreleased]`, if user-visible
