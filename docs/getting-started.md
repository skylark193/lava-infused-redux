# Getting Started

## Prerequisites

- **Git**
- **JDK 25** — the Gradle build uses the Foojay toolchain resolver and will provision a JDK
  automatically if one is not installed, but installing [Temurin JDK 25](https://adoptium.net/)
  locally is faster.
- No Gradle installation is needed — the project ships a Gradle wrapper (`./gradlew`).

## Clone and build

```bash
git clone https://github.com/skylark193/lava-infused-redux.git
cd lava-infused-redux
./gradlew build
```

The first build downloads Minecraft, NeoForge, and mapping artifacts — this can take a while.
The resulting mod JAR is written to `build/libs/lava_infused_redux-<version>.jar`.

## IDE setup

=== "IntelliJ IDEA"

    Open the project folder; IDEA imports the Gradle project automatically. Run
    configurations (`runClient`, `runServer`, `runData`, `runGameTestServer`) are registered
    by the ModDevGradle plugin.

=== "Eclipse"

    Run `./gradlew eclipse` (or import as a Gradle project) and use the generated launch
    configurations under `.eclipse/configurations/`.

## Gradle tasks

| Task | What it does |
|---|---|
| `./gradlew build` | Compiles the mod and builds the JAR |
| `./gradlew runClient` | Launches Minecraft with the mod (dev client) |
| `./gradlew runServer` | Launches a dev dedicated server |
| `./gradlew runData` | Runs data generation into `src/generated/resources` |
| `./gradlew runGameTestServer` | Runs gametests and exits |

!!! note
    Interactive run tasks (`runClient`, etc.) are for local development only. CI and release
    automation only ever run headless tasks such as `./gradlew build`.

!!! tip "Gametests"
    The mod ships its own in-world gametests in `com.skylark193.lava_infused_redux.gametest`
    (e.g. placing every machine, which catches block-entity construction bugs a plain compile
    cannot). They run automatically during `./gradlew runGameTestServer`; register new ones in
    `ModGameTests`.

## Next steps

Head over to the [Development Guide](development-guide.md) to see how the mod is structured and
where new content is registered.
