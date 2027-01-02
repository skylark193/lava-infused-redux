# Contributing & Releases

This repository uses **trunk-based development** with heavy automation so day-to-day work
needs minimal manual GitHub interaction.

## The trunk: `main`

- `main` is the single trunk. It must always build — the `Build` workflow runs
  `./gradlew build` on every push to `main` and every pull request, and is a **required
  status check** on the trunk.
- Work goes through **short-lived branches** (hours, not days) merged quickly, or directly
  pushed to `main` for small, checked changes.

| Prefix | Use |
|---|---|
| `feat/` | new mod features (e.g. `feat/molten-ore`) |
| `fix/` | bug fixes (e.g. `fix/tab-icon-crash`) |
| `chore/` | tooling, CI, scaffolding |
| `docs/` | documentation only |

## Conventional Commits

Every commit message (and PR title, because PRs are **squash-merged**) follows
[Conventional Commits](https://www.conventionalcommits.org/):

```
feat: add molten ore block and its loot table
fix: correct config translation key for magic number
docs: document the datagen pipeline
ci: pin setup-gradle action to v4
chore: bump gradle.properties dev fallback version
refactor: split lava rendering into its own class
test: add gametest for molten ore drops
```

Allowed types: `feat`, `fix`, `docs`, `refactor`, `chore`, `test`, `ci`, `build`, `perf`.
Breaking changes use a `!` (e.g. `feat!: rename molten ore to magma core`). Commit
bodies should describe *what* the commit contains and *why*.

The commit type is load-bearing beyond linting: it decides the next release version
(`feat` → minor, `!` → major, everything else → patch — see below). Cosmetic/asset-only
tweaks are **not** `feat` — label them `fix`/`chore` so they patch-bump.

## Pull requests: fully automated

PRs are created and merged from the command line / automation, never by hand on the
website:

```bash
git switch -c feat/molten-ore
# ... commit with conventional messages ...
git push -u origin feat/molten-ore
gh pr create --fill        # title/body from commits
gh pr merge --auto --squash feat/molten-ore   # GitHub merges once checks pass
```

`gh pr merge --auto` schedules the squash-merge the moment the required checks are green
— no manual clicking. Branches are deleted automatically after merge (repository
setting).

## What the workflows automate

| Workflow | Trigger | Result |
|---|---|---|
| `Build` (`build.yml`) | push to `main`; every PR | compiles the mod (required check on `main`); PRs also get the strict `Docs build` check and commit/PR-title linting |
| `Deploy Docs` (`docs.yml`) | push to `main` touching `docs/`, `mkdocs.yml`, or requirements | rebuilds and deploys the docs site to GitHub Pages |
| `Release` (`release.yml`) | every push to `main` | derives the next SemVer from the Conventional Commits merged since the last tag, tags `main`, builds the JAR at that version, and publishes a GitHub Release with the JAR and generated notes |

Hardening notes: all third-party actions are **SHA-pinned** (Dependabot keeps the pins
current), every workflow declares least-privilege `permissions`, and `.github/dependabot.yml`
also tracks Gradle dependency updates. Dependabot PRs are raised with
`commit-message: style: conventional` (`build(deps): bump ...`) so their commits and PR
titles pass the `Lint Commits` check — without it Dependabot's default "Bump X from Y to Z"
messages fail linting and the PRs can never auto-merge. Existing Dependabot PRs pick the
new style up with a `@dependabot rebase` comment once the config change is on `main`.
Report security issues privately per
[SECURITY.md](https://github.com/skylark193/lava-infused-redux/blob/main/SECURITY.md),
not in public issues.

## Releases: automatic on merge

Releases are **automatic on merge**: every push to `main` publishes a GitHub Release
containing the downloadable mod JAR. Nothing needs to be clicked or tagged by hand.

The `Release` workflow looks at all commits merged to `main` since the latest `vX.Y.Z`
tag and bumps the previous version:

| Commits since the last tag | Bump | Example |
|---|---|---|
| any breaking change (`feat!:` / `BREAKING`) | **major** | `v1.1.0` → `v2.0.0` |
| any `feat:` | **minor** | `v1.1.0` → `v1.2.0` |
| everything else (`fix`, `docs`, `ci`, …) | **patch** | `v1.1.0` → `v1.1.1` |

The computed tag (e.g. `v0.19.0`) is pushed by CI itself, the JAR is built at exactly
that version (`./gradlew build -Pmod_version=X.Y.Z`), and the GitHub Release gets the
JAR plus auto-generated release notes from the merged commits. The latest release is
always at:
<https://github.com/skylark193/lava-infused-redux/releases/latest>

Because every merged PR is released, merge cadence is release cadence — squash-merging a
`feat:` PR publishes a new minor version moments later. Choose the type accordingly.

### Hotfixes

Write the fix against the affected code, merge it to `main` through a `fix:` PR, and CI
publishes the next patch release automatically. Only the fix commit needs to land — no
long-lived release branches. `workflow_dispatch` on the `Release` workflow exists for
safe re-runs if a release attempt ever fails midway (a re-run that computes an
already-existing tag skips cleanly).

## `gradle.properties` and `CHANGELOG.md`

- `mod_version` in `gradle.properties` is only the fallback for local/dev builds (and
  seeds versioning before the first tag exists). CI always overrides it. Keep it near
  the shipped version so dev jars aren't wildly mislabelled.
- `CHANGELOG.md` stays a human-curated summary. Keep `## [Unreleased]` updated as you
  ship; fold it into a version section whenever convenient (a `docs(changelog): …` PR).
  GitHub Release notes are generated independently from the commit log.

!!! tip
    Shipping a version is now just "merge the PR". AI agents (or you) never need to touch
    the GitHub website, and never need to remember to bump a version — the commit type
    decides it.
