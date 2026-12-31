# Release Process

Releases are **automatic on merge**: every push to `main` publishes a GitHub Release
containing the downloadable mod JAR. Nothing needs to be clicked or tagged by hand.

## How the version is chosen

The `Release` workflow looks at all commits merged to `main` since the latest `vX.Y.Z` tag
and bumps the previous version according to [Conventional Commits][cc]:

| Commits since the last tag | Bump | Example |
|---|---|---|
| any breaking change (`feat!:` / `BREAKING`) | **major** | `v1.1.0` → `v2.0.0` |
| any `feat:` | **minor** | `v1.1.0` → `v1.2.0` |
| everything else (`fix`, `docs`, `ci`, …) | **patch** | `v1.1.0` → `v1.1.1` |

The computed tag (e.g. `v0.2.0`) is pushed by CI itself, the JAR is built at exactly that
version (`./gradlew build -Pmod_version=X.Y.Z`), and the GitHub Release gets the JAR plus
auto-generated release notes from the merged commits. The latest release is always at:
<https://github.com/skylark193/lava-infused-redux/releases/latest>

Because every merged PR is released, merge cadence is release cadence — squash-merging a
`feat:` PR publishes a new minor version moments later. Choose the type accordingly: new
player-facing features are `feat:` (minor); texture-only or cosmetic refreshes, wording, and
tool tweaks are `fix:`/`chore:` (patch).

## What `gradle.properties` and `CHANGELOG.md` are for now

- `mod_version` in `gradle.properties` is only the fallback for local/dev builds (and seeds
  versioning before the first tag exists). CI always overrides it.
- `CHANGELOG.md` stays a human-curated summary. Keep `## [Unreleased]` updated as you ship;
  fold it into a version section whenever convenient (a `docs(changelog): …` PR). GitHub
  Release notes are generated independently from the commit log.

## Hotfixes

Write the fix against the affected code, merge it to `main` through a `fix:` PR, and CI
publishes the next patch release automatically. Only the fix commit needs to land — no
long-lived release branches. `workflow_dispatch` on the `Release` workflow exists for safe
re-runs if a release attempt ever fails midway.

!!! tip
    Shipping a version is now just "merge the PR". AI agents (or you) never need to touch
    the GitHub website, and never need to remember to bump a version — the commit type
    decides it.

[cc]: https://www.conventionalcommits.org/
