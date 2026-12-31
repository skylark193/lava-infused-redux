# Repository Workflow

This repository uses **trunk-based development** with heavy automation so day-to-day work needs
minimal manual GitHub interaction.

## The trunk: `main`

- `main` is the single trunk. It must always build — the `Build` workflow runs `./gradlew build`
  on every push and pull request, and is a **required status check** on the trunk.
- Work goes through **short-lived branches** (hours, not days) merged quickly, or directly pushed
  to `main` for small, checked changes.

## Branch naming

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
Breaking changes use a `!` (e.g. `feat!: rename molten ore to magma core`).
Commit bodies should describe *what* the commit contains and *why*.

The commit type is load-bearing beyond linting: it decides the next release version
(`feat` → minor, `!` → major, everything else → patch — see
[Release Process](release-process.md)).

Pull request commits and titles are linted automatically (`Lint Commits` job).

## Pull requests: fully automated

PRs are created and merged from the command line / automation, never by hand on the website:

```bash
git switch -c feat/molten-ore
# ... commit with conventional messages ...
git push -u origin feat/molten-ore
gh pr create --fill        # title/body from commits
gh pr merge --auto --squash feat/molten-ore   # GitHub merges once checks pass
```

`gh pr merge --auto` schedules the squash-merge the moment the required checks are green — no
manual clicking. Branches are deleted automatically after merge (repository setting).

## What the workflows automate

| Workflow | Trigger | Result |
|---|---|---|
| `Build` (`build.yml`) | every push and PR | compiles the mod; PRs also get commit/PR-title linting |
| `Deploy Docs` (`docs.yml`) | push to `main` touching `docs/`, `mkdocs.yml`, or requirements | rebuilds and deploys the docs site to GitHub Pages |
| `Release` (`release.yml`) | every push to `main` | derives the next SemVer from the Conventional Commits merged since the last tag, tags `main`, builds the JAR at that version, and publishes a GitHub Release with the JAR and generated notes |

See the [Release Process](release-process.md) for versioning automation details.
