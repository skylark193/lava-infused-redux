# Audit Report — Lava Infused Redux

Full end-to-end audit of the repository at `abc86a8`/v0.18.0 (75 Java files, 3 CI
workflows, docs site, texture tooling). Read-only pass first; fixes applied in
verified batches afterwards (see *Fix log* at the bottom). Scope per the audit
request: code quality/coherence/comments, security & multiplayer safety, FE
persistence edge cases, worldgen & auto-dust edge cases, performance, datagen
& asset completeness, GitHub repo security/automation, and a README + docs
rework (User vs Developer sections).

Verification actually run after the fixes: `./gradlew runData build` (BUILD
SUCCESSFUL), `./gradlew runGameTestServer` (**all 15 required tests passed** —
the 14 pre-existing plus the new `fe_generator_tier_rate`), dedicated-server
boots via `runServer` **with** JEI/Jade (Done 2.716s) and **without** them
(the two `localRuntime` lines temporarily removed; Done 0.340s, no
`NoClassDefFoundError`/mod-loading failure; change then reverted), and
`mkdocs build --strict` (exit 0). No Minecraft client was launched
(headless-only policy).

---

## Critical

*(none found — no crashes, no crashes-with-mods-absent, no class-loading
leaks, no secret exposure, no unbounded work on untrusted input)*

---

## High

### H1. Generator tiers are all silently throttled to 256 FE/t
`GeneratorBlockEntity.BufferHandler` is constructed as
`SimpleEnergyHandler(256, 256, 256, 0)` and `reconfigure()` only ever updates
`capacity` — `maxInsert`/`maxExtract` stay at 256 forever. NeoForge's
`SimpleEnergyHandler` (verified against the 26.1.2.130 bytecode) clamps every
operation: `insert ≤ min(free, amount, maxInsert)` and
`extract ≤ min(energy, amount, maxExtract)`. Consequences:

- a Diamond generator (1024 FE/t generation) accumulates only **256 FE/t**;
- pushing into cables/batteries is capped at 256 FE/t at every tier (the
  512/1024/2048 FE/t budgets in `serverTick` are never reachable);
- external machines extracting a generator face are also capped at 256/op.

Iron/Gold/Diamond generators therefore run at base-tier rates. The existing
gametests never catch it because the base tier's transfer is exactly 256.
**Fix:** `reconfigure` must also set `maxInsert = maxExtract =
transferFePerTick` live (insertion is the machine's own tick insert; external
inserts are refused by `FaceHandler` anyway).

### H2. Cable network buffer duplicates energy across chunk unloads
`CableNetwork` persists the pool by writing an equal share into every member
cable's NBT (`EnergyCableBlockEntity#saveAdditional`), but when a member's
chunk unloads **the live pool keeps the whole amount**:
`pruneMembers()` drops the dead member without shrinking the pool, and
`adoptNeighbour`/`rebuildAround` then re-inject the reloaded cable's
`pendingShareFe` — e.g. a 2-cable run charged with E becomes 1.5E after one
unload/reload cycle, 2.25E after the next, and so on (each cycle adds the
current half-share). Reachable by any long run crossing a chunk border that
the player walks out of and back into; repeatable, escalating.
**Fix (implemented in batch A):** track the exact value written to NBT per
cable (`lastSavedShareFe`, set in `saveAdditional`), deduct it from the pool
exactly once when a member goes stale — in `pruneMembers`, in the `detachAll`
pooling in `rebuildAround`, and in `adoptNeighbour` (which must first evict a
stale member at the same position). The reload re-adds the share through the
normal pending-share path, restoring the conserved total.

---

## Medium

### M1. Cable distribution dies after a chunk reload until something pokes it
`CableNetwork.scheduleDistribute()` schedules a vanilla block tick on the
leader cable; that tick survives chunk save/load. On reload the cable BEs are
fresh (`network == null`), so `EnergyCableBlock#tick` fails its
`cable.network != null` check and neither distributes nor reschedules — a
charged run sits idle (energy conserved, but not flowing) until some mod
happens to query a cable face (`ensureNetwork`). **Fix:** the scheduled tick
calls `cable.ensureNetwork()` (cheap when already formed) and distributes.

### M2. Furnace/Infuser with `cookingTotalTime == 0` never finishes a cook
Both replicated ticks guard with `cookingTotalTime > 0` before comparing
(`LavaFurnaceBlockEntity:246`, `LavaInfuserBlockEntity:247`). If a machine
holds input + fuel while the total is 0 — old/partially-written saves, the
pre-v0.7 key-missing path — progress accumulates but never completes (and
int-overflows after ~5 days). Normal flows always set the total, so this only
bites legacy data, but it's a silent one-way dead state. **Fix:** self-heal —
when the total is 0 while a recipe matches, seed it from the matched recipe.

### M3. Stale class comment contradicts v0.18 behaviour — `BatteryTier`
Javadoc still says "a battery only ever pushes FE to *non-cable,
non-battery* neighbours". Battery→battery charging is now an explicit feature;
the comment describes the removed anti-loop rule and misleads anyone touching
the FE package. **Fix:** rewrite.

### M4. Developer docs describe a removed gametest and old FE design
`docs/development-guide.md` still documents "anti-looping is structural:
batteries never push into EnergyCableBlock/BatteryBlock, cables are
zero-buffer…" and lists the gametest `fe_battery_anti_loop`, which no longer
exists (replaced by `fe_battery_battery_charge` in v0.18). **Fix:** fold into
the docs rework (dev section gets the current network-buffer design).

### M5. README Forge Energy paragraph is stale (fixed by Phase 5 rework)
Lines 36–37: "built-in **anti-looping** (batteries never feed cables or other
batteries; cables are zero-buffer…)". Contradicts v0.18. The README rework
replaces the detailed feature dump with a short entry point + links, which
removes the drifting copy.

### M6. `mod_version` fallback drifted
`gradle.properties` has `mod_version=0.2.4` while releases are at v0.18.0.
It's only the local/dev fallback (CI overrides with `-Pmod_version`), but
dev-built jars mislabel themselves 14 minor versions behind. **Fix:** bump to
`0.18.0` and keep it near-releases.

---

## Low

### L1. Stale face-cycle javadoc on the FE menus/blocks
`GeneratorMenu` ("cycles… In → Out → In/Out → Off"), `BatteryMenu` (same),
`GeneratorBlock` ("(In / Out / In-Out / Off)"), `BatteryBlock` (same).
Generators are Out⇄Off only; batteries cycle In/Out → Off → In → Out from
their default. Comments-only drift.

### L2. `FeCapabilities` class comment: "cables: forwarding, zero buffer"
Cables now share a 2×-transfer buffer; the capability javadoc predates v0.18.

### L3. Config comments: generator "push out and accept across all faces"
Generator faces are source-only; the `…GeneratorTransfer…` comments still
promise accepting. (Comments only; ranges/defaults verified correct.)

### L4. `CableTransferMode#orderedTargets` javadoc references the removed
"face the energy came in on" concept — the network-buffer rewrite made all
non-cable faces targets. Behaviour is fine; the doc predates the rewrite.

### L5. Dead code: `EnergyIoMode.canAccept()` / `canGive()`
No call sites (the face handlers switch on the mode directly). Removed.

### L6. `dust_history.txt` lines are not validated
`DustItems` reads one material per line and registers
`lava_infused_redux:dust_<material>`; a hand-corrupted line (uppercase,
illegal char) would throw while building the Identifier during registry load.
Not a path-traversal/secret issue (registry ids never touch the filesystem),
but a malformed config shouldn't crash boot. **Fix:** validate each line with
`Identifier.isValidPath` and skip + warn.

### L7. CI hardening (no current vulnerability)
- `build.yml` runs the full Gradle build twice per PR (once from `push` on the
  feature branch, once from `pull_request`). Restrict `push` to `main`.
- All third-party actions are major-tag-pinned (`checkout@v7`,
  `setup-java@v6`, `setup-gradle@v6`, `softprops/action-gh-release@v3`,
  `wagoid/commitlint-github-action@v6`, `amannn/action-semantic-pull-request@v6`),
  not commit-SHA-pinned. **Fix:** SHA-pin + add Dependabot so pins stay fresh.
- `docs.yml` deploys with `mkdocs gh-deploy` under `contents: write`.
  It works and is loop-safe (no `workflow_dispatch` recursion; branch-filtered
  push trigger), but the least-privilege pattern is
  `pages: write` + `id-token: write` with `actions/upload-pages-artifact` +
  `actions/deploy-pages`. Kept gh-deploy (single moving part), but added a
  **docs build check on PRs** (`mkdocs build --strict`) so broken nav/docs can
  never reach `main` — previously nothing built the docs until deploy.
- `release.yml` is loop-safe: tag pushes don't match `branches: [main]`, and
  the skip-existing-tag guard makes re-runs idempotent; `concurrency` prevents
  double releases. Verified.
- No Dependabot config and no `SECURITY.md` existed. **Fix:** both added.
- No secrets anywhere: workflows use only `GITHUB_TOKEN` (scoped per file:
  `build.yml` `contents: read`, `release.yml` `contents: write`,
  `docs.yml` `contents: write`); `gradle.properties` clean; `git ls-files`
  shows no env/credential/keystore files; `.gitignore` covers `run/`,
  `build/`, `.gradle/`, `site/`, `.venv-tools/`, `repo/`.

### L8. Retrogen bookkeeping grows unbounded (acceptable, documented)
`RetrogenSavedData` stores one packed long per processed chunk per ore type
in level data. With retrogen enabled on a huge world this grows level.dat
linearly. Defaults-off and one-time-per-chunk make this acceptable; noted so
a future refactor can switch to a chunk-attachment/bitmap scheme.

### L9. Runtime recipe injection cost
`DustRecipeJsons` scans the full recipe map once per detected material at
every datapack load (~tens × thousands — fine, but worth knowing if recipe
counts explode in big packs). No change.

---

## Verified clean (no action)

- **Client/server separation.** All block tickers return `null` off
  `ServerLevel`; screens referenced only from `LavaInfusedReduxClient`
  (`@Mod(dist = CLIENT)`) and the client-only JEI plugin; no client imports in
  common code; `useItemOn`/`useWithoutItem` guard `isClientSide()` and open
  menus only for `ServerPlayer`.
- **Mods-absent boot.** JEI (`@JeiPlugin`) and Jade (`@WailaPlugin`) are
  annotation-discovered — plugin classes are never touched when the library is
  absent; deps are `compileOnly` + `localRuntime`; `neoforge.mods.toml` declares
  only `neoforge` + `minecraft` deps. Confirmed by booting the dedicated server
  with JEI/Jade stripped from the dev runtime (batch verification).
- **Menus.** All five menu families: `stillValid` (distance + BE-identity),
  `checkContainerDataCount`, bounded `clickMenuButton` ids,
  `quickMoveStack` slot ranges including the bonus/charge slots, fallback
  (no-BE) constructors with matching slot/data counts, and
  `SyncedContainerData` client caches so derived server stats (bonus speed,
  items-left, io-packed) never get recomputed client-side.
- **FE anti-loop / no-circulation (updated rules).** Pushes happen only from
  pure OUTPUT faces under a per-tick budget; cable runs never route
  face-to-face inside themselves; generators refuse every insert; battery
  chains equalise (bounded per hop) — the replacement for the v0.16 rule,
  matching what the docs/CHANGELOG now describe.
- **Transfer-mode targets when full/removed/unloaded.** Distribution uses
  `BlockCapabilityCache` (self-invalidating), skips cable neighbours, budgets
  per cable, and idles out when the pool empties; `pruneMembers` drops stale
  members (deduction fix added).
- **Drop/pick-block persistence.** FE + six-face config ride as data
  components via `collect/applyImplicitComponents` + `copy_components` loot;
  codecs are range-bounded; slot contents deliberately spill (no dupes);
  generator face config normalises legacy In/In-Out to Out on load.
- **Worldgen.** `BlockMatchTest(STONE/DEEPSLATE)` exact targets (never air,
  never player blocks); 25% replacement is a `random_selector` reusing the
  vanilla placements/streams; biome-modifier JSONs verified present in
  `src/main/resources`; retrogen is double-gated, overworld-only, server-only,
  skips new chunks, deterministic-random, and once-per-chunk via SavedData.
- **Auto-dust.** Census at creative-tab registry event (after all item
  registrations), `isBound()`-guarded tag access with concrete-id fallbacks
  (the v0.9 crash class stays fixed), coexisting/legacy dusts kept registered
  for save safety, crusher-only conversions so it never competes with other
  mods' crafting recipes.
- **Idle cost.** Battery/generator/cable ticks all short-circuit at zero
  stored FE; furnaces replicate vanilla's "no fuel without a fitting recipe"
  rule; cable distribution never runs at zero pool.
- **Datagen/asset completeness.** 41 blocks ↔ 41 blockstates ↔ 41 loot tables;
  46 worldgen JSONs + 3 biome modifiers + fuel data map; recipes present under
  `recipe/` including `crushing/` and `infusing/` subdirs; block/item tags
  (mineable/needs_*), condense/unpack/smelting/blasting/crafting tables for
  every material, tool recipes per tier; lang covers all 42 config entries +
  6 sections, all container titles, face/mode names and JEI/Jade lines; the
  generated `en_us.json` matches `JeiDescriptions` (single source).
- **Config ↔ code ↔ docs parity.** Furnace/crusher 150/175/200/225, infuser
  100/125/150/175, generator 128–1024 FE/t (transfer ×2, buffer 10×),
  battery 256K–2.048M / 256–2048, cable 1024–8192 (buffer 2×), tools ×1.5
  durability / ×1.25 speed / enchant 22, bonus fuel 3200 t / +25% / 10%, ore
  replacement 25%, retrogen default-off — all three sources agree
  (`en_us.json`/Jade/JEI pages read the config live, so they can't drift).
- **Textures/tools.** `tools/lavavein/` is dev-only (not shipped), reads a
  user-supplied jar path, outputs PNG+mcmeta with frame-count consistent
  `.mcmeta`; `__pycache__` gitignored. Spot-checks of vein masks, alpha-bounded
  item output (`--item` alpha masking), and tileable torus wrap match the
  changelog claims.
- **Menus/recipes network safety.** Custom recipe serializers use bounded
  codecs (`Ingredient`, `ItemStackTemplate`, cooking codec helpers); no
  unbounded streams; data components range-checked.

---

## Fix log (applied after this report, each batch build- and test-verified)

| Finding | Fix | Verification |
|---|---|---|
| H1 | `BufferHandler.reconfigure` now also re-sets `maxInsert`/`maxExtract` to the live transfer rate **and** the constructor sizes the buffer for the tier immediately (fixing an adjacent pre-existing bug: high-tier generator drops re-planted before the first tick used to clamp their carried FE to 256); new gametest `fe_generator_tier_rate` pins golden-tier fill rate (>256/t within 3 ticks) and a >256 single-face extraction | `runGameTestServer` (15/15) |
| H2 | per-cable `lastSavedShareFe` recorded in `saveAdditional`; pool deducts it exactly once in `pruneMembers` (chunk-loss branch only — block-broken members prune without deducting), and `rebuildAround`/`adoptNeighbour` prune stale members before pooling | existing cable gametests still pass; the unload branch itself is not stageable inside a gametest instance (vanilla level ops always `setRemoved` the BE) — design invariant documented in `docs/dev/fe-network-design.md` |
| M1 | `EnergyCableBlock#tick` → `onScheduledDistributeTick()` re-forms the network (cheap no-op when live) before distributing | `runGameTestServer` (chain/buffer tests cover the live path) |
| M2 | furnace & infuser tick seeds `cookingTotalTime` from the matched recipe when ≤ 0 | `build` + existing cook gametests (infuser runs a real infusion) |
| M3–M5, L1–L4 | stale comments/javadoc rewritten (BatteryTier, FeCapabilities, Config ×4, GeneratorBlock/Menu, GeneratorScreen, CableTransferMode); old flat docs replaced by the user/dev split with corrected FE text | `mkdocs build --strict` exit 0 |
| M6 | `mod_version` → 0.18.0 | `build` |
| L5 | dead `canAccept`/`canGive` removed | `build` |
| L6 | dust-history lines validated (`Identifier.isValidPath`, warn + skip) | `build` + `runData` (census runs every load) |
| L7 | `build.yml` push trigger restricted to `main`; all actions SHA-pinned to the current majors; `dependabot.yml` (github-actions + gradle); `SECURITY.md`; PR docs-check job running `mkdocs build --strict` | local strict build ✓; workflow YAML mirrors existing green patterns |
| Phase 5 | README slimmed to an entry point; docs split into `docs/user/` (8 pages) + `docs/dev/` (7 pages); `mkdocs.yml` nav updated; CHANGELOG `[Unreleased]` current | `mkdocs build --strict` exit 0 |

*(Not applied, judgment calls documented in the report: L8 retrogen bitmap
rework — acceptable as-is; docs.yml migration from gh-deploy to the Pages
Actions — current form is loop-safe and low-risk, noted for the future.)*

**Not yet shipped** — all changes sit on the working tree awaiting review;
suggested split: `fix/audit-fe-correctness` (code + gametest + changelog fixes,
patch bump → v0.18.1) and `docs/audit-docs-restructure` (README/docs/CI, `docs:`).
