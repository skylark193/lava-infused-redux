# Building & Testing

## Prerequisites

- **Git**
- **JDK 25** — the Gradle build uses the Foojay toolchain resolver and will provision a
  JDK automatically if one is not installed, but installing
  [Temurin JDK 25](https://adoptium.net/) locally is faster.
- No Gradle installation is needed — the project ships a Gradle wrapper (`./gradlew`).

## Clone and build

```bash
git clone https://github.com/skylark193/lava-infused-redux.git
cd lava-infused-redux
./gradlew build
```

The first build downloads Minecraft, NeoForge, and mapping artifacts — this can take a
while. The resulting mod JAR is written to `build/libs/lava_infused_redux-<version>.jar`.

## IDE setup

=== "IntelliJ IDEA"

    Open the project folder; IDEA imports the Gradle project automatically. Run
    configurations (`runClient`, `runServer`, `runData`, `runGameTestServer`) are
    registered by the ModDevGradle plugin.

=== "Eclipse"

    Run `./gradlew eclipse` (or import as a Gradle project) and use the generated launch
    configurations under `.eclipse/configurations/`.

## Gradle tasks

| Task | What it does |
|---|---|
| `./gradlew build` | Compiles the mod and builds the JAR |
| `./gradlew runClient` | Launches Minecraft with the mod (dev client) |
| `./gradlew runServer` | Launches a dev dedicated server (`--nogui`) |
| `./gradlew runData` | Runs data generation into `src/generated/resources` |
| `./gradlew runGameTestServer` | Runs gametests headless and exits |

!!! important "Headless-first policy"
    Interactive `runClient` is for manual play only — every automated verification in
    this repo (CI, release, and AI-agent workflows) uses **headless tasks only**:
    `build`, `runData`, `runGameTestServer`, and a booting `runServer`. CI never launches
    a client.

!!! tip "Gametests"
    The mod ships its own in-world gametests in
    `com.skylark193.lava_infused_redux.gametest.ModGameTests` (e.g. placing every
    machine, which catches block-entity construction bugs a plain compile cannot — the
    exact bug class that shipped in v0.7.0). They run automatically during
    `./gradlew runGameTestServer`; register new ones in `ModGameTests`. Tests live in the
    `lava_infused_redux` namespace; the suite covers placement/menus, the FE chain
    end-to-end, cable networks, face configs and persistence — extend them when touching
    transfer logic. Two conventions matter: the tests live in the **main** source set (the
    gametests package, not a test source set), and every test registers through the file's
    private `testData(batch, maxTicks)` helper — its padding is required, because the
    framework spaces tests only `template width + 5` apart while our code-placed layouts
    reach further than the 1×1×1 `empty` template implies (a collision that mimicked a
    cable-network bug until fixed).

## Standard verification loop

For any change, the established verification ladder is:

```bash
./gradlew runData build --no-daemon          # generated resources + compile + jar
./gradlew runGameTestServer --no-daemon      # full in-world regression suite
```

For changes touching worldgen, persistence, or capability registration, also smoke-test
a dedicated server boot:

```bash
./gradlew runServer --no-daemon              # accept the EULA in run/eula.txt once;
                                             # watch for "Done (n.887s)!" then stop
```

and, when changing compat code or dependency scope, boot once with the optional mod's
dev-runtime line commented in `build.gradle` to prove the mod loads without it.

## Docs

The site is plain MkDocs Material from `docs/` (`user/` and `dev/` sections):

```bash
pip install -r requirements.txt
mkdocs serve          # live preview
mkdocs build --strict # what CI checks on every PR (broken links/nav fail the build)
```

`mkdocs.yml`'s `nav:` must list every page; a new page without a nav entry fails
`--strict`.
