# Release Process

Releases are **tag-driven** and fully automated: pushing a version tag publishes a GitHub
Release containing the downloadable mod JAR. Nothing needs to be clicked on GitHub.

## Versioning

- Versions follow [Semantic Versioning](https://semver.org/) as `X.Y.Z`, mirrored by the git tag
  `vX.Y.Z`.
- `mod_version` in `gradle.properties` is the source of truth for local/dev builds. Release
  builds override it from the tag (`./gradlew build -Pmod_version=X.Y.Z`), so the JAR in a
  release always matches the tag.
- The mod JAR is named `lava_infused_redux-<version>.jar` and attaches to the GitHub Release.

## Making a release

```bash
# 1. Prepare: bump mod_version in gradle.properties and update CHANGELOG.md on a release branch
git switch -c release/v1.1.0
# edit gradle.properties (mod_version=1.1.0) and CHANGELOG.md ([Unreleased] -> [1.1.0])
git commit -m "chore(release): prepare v1.1.0"
gh pr create --fill
gh pr merge --auto --squash release/v1.1.0

# 2. Publish: once merged, tag the trunk
git switch main && git pull
git tag v1.1.0
git push origin v1.1.0
```

The `Release` workflow then builds the JAR at that exact version and creates the GitHub Release
with the JAR attached and auto-generated release notes. The latest release is always at:
<https://github.com/skylark193/lava-infused-redux/releases/latest>

## Hotfixes

For a fix on top of an older release, branch from that release's tag, merge through a PR, and
tag the result (e.g. `v1.1.1`). Because releases are tags on any commit, no long-lived release
branches are needed — trunk stays the only long-lived branch.

!!! tip
    When AI agents (or you) ship a version, this whole sequence is done from the command line;
    maintainers never need to visit the GitHub website to cut a release.
