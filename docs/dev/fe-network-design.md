# FE Network Design

How the Forge Energy content actually works inside — the contract the gametests pin and
the traps that past bugs taught us. The player-facing behaviour lives in the
[user guide](../user/forge-energy.md).

## Capability wiring

All FE blocks expose NeoForge 26.1's **native `EnergyHandler` capability**
(`Capabilities.Energy.BLOCK`, id `neoforge:energy_handler`) via
`FeCapabilities.registerOn(modEventBus)`; the legacy `IEnergyStorage` is
deprecated-for-removal since 1.21.9, so do not build on it. Registration is **sided**
(one provider per `Direction`), and each block entity returns a per-face handler that
enforces that face's `EnergyIoMode`.

Key conventions:

- Transfers are **transactional**: wrap changes in `Transaction.open(null)` and commit,
  and pass a real `TransactionContext` to `insert`/`extract` — `SimpleEnergyHandler`
  journals through it and throws an NPE on `null`. Moves between handlers use
  `EnergyHandlerUtil.move(from, to, max, tx)`.
- Neighbour queries use `BlockCapabilityCache.create(Capabilities.Energy.BLOCK, level,
  pos, face)` (self-invalidating) — never a raw `level.getCapability` per tick.
- ⚠ **`SimpleEnergyHandler` clamps *every* operation to its `maxInsert`/`maxExtract`
  fields**, not just to capacity. Anything live-resizable (generator buffer, battery
  store) must re-set those clamps together with the capacity whenever config/tier
  changes — leaving them at the constructor value silently caps the whole machine at
  that rate at every tier (this was the audit's High finding behind
  `fe_generator_tier_rate`).

## Per-face I/O (`EnergyIoMode`)

`INPUT / OUTPUT / OFF / IN_OUT`, persisted as **two bits per face** (`pack`/`unpack`) in
one int — ordinals are load-bearing (saved blocks must keep decoding). GUI face rows
and in-world wrench hits cycle via `clickMenuButton`/`cycleIoMode`; the packed value
rides to the client in the menu's synced data.

- **Generators** only ever offer `OUTPUT ⇄ OFF` and their face handler refuses *every*
  insert regardless of mode — a generator is source-only, ever; legacy saved
  INPUT/IN_OUT faces normalise to OUTPUT on load.
- **Batteries** cycle `In/Out → Off → In → Out`; a battery *actively pushes* only out of
  pure OUTPUT faces, under its per-tier transfer budget. IN_OUT faces receive and answer
  extraction but never push — that asymmetry is what makes battery→battery and
  battery→cable→battery charging equalise instead of circulate.

## Generators

`serverTick`: burn → insert `generation × bonus` into the buffer (pausing the burn when
the buffer is full, so fuel is never wasted) → push from OUTPUT faces toward cached
neighbour handlers with a per-tick `transfer` budget. Buffer capacity is
`10 × max(generation, transfer)`; capacity **and clamp fields** are reconfigured every
tick from the live config.

## Cables: the network buffer

A connected cable run is one `CableNetwork`:

- **One pool, no per-tick graph work.** The pool is a journaled `SimpleEnergyHandler`
  (capacity = `Σ 2 × transfer` over members, recomputed on demand). Insert through any
  face lands in the pool. A distribution pass is scheduled with
  `level.scheduleTick(leaderPos, block, 1)` **only while the pool holds energy**; each
  pass gives every cable its **fair share of the pool, capped by its tier transfer
  rate**, toward non-cable neighbours (mode ordering from `CableTransferMode`,
  `BlockCapabilityCache` lookups), and reschedules itself until empty. The share split
  matters: giving each cable the whole pool as its budget in member order starved every
  consumer past the first one whenever generation ran below consumer demand (fixed
  2027-01; pinned by gametest `fe_power_line_scale`). Idle runs cost nothing — and
  cable faces resolve their network **live, per call**, never capture it: neighbour
  machines cache the handler *object*, so a network-bound handler would outlive every
  rebuild as a stale reference into a dead pool (2027-01 audit; pinned by
  `fe_power_line_grow`, details under [Performance](#performance-2027-01-audit)).
- **Never face-to-face inside the run** — internal cable faces are skipped, so the pool
  is the only routing path; rings/meshes cannot loop.
- **Topology** changes (place/remove/split/merge) rebuild through a BFS
  (`rebuildAround`): affected pools are drained, fresh components seeded
  proportionally to capacity — energy is conserved. Cable block entities also
  self-heal: `onLoad()` schedules a one-shot block tick, and `ensureNetwork` joins
  the single adjacent run (`adoptSingleNeighbour`) or — when the cable bridges two
  separate runs — falls back to `rebuildAround` to merge both pools. Nothing in a
  run ever queries a cable's own capability, so without this a cable that missed
  formation (chunk-edge load, split aftermath) would strand everything beyond it.
- **Scheduled ticks survive chunk reloads:** the cable's `tick()` hook calls
  `onScheduledDistributeTick()`, which re-forms a lost network (cheap no-op while live)
  before distributing — a saved block tick must never dead-end on a transient
  `network == null`.

### Cross-chunk persistence (the accounting that must not duplicate)

The pool is persisted by writing an **equal share per member cable** into each BE's NBT
(`lava_cable_network_fe`; member index 0 absorbs the rounding remainder); a reload hands
it back as `pendingShareFe` and the next formation/adopt pools it into the live buffer.

The subtle half: when **only one member's chunk unloads**, the live pool still contains
that member's share while the NBT copy is on disk. So each cable also records
`lastSavedShareFe` at save time, and `CableNetwork.pruneMembers()` **deducts exactly
that amount once** when it drops a member that went stale by chunk loss (position no
longer hosts it, `isRemoved()` false). Members removed by block breaking never reload
from NBT, so they are pruned *without* deducting. Miss the deduction and every
unload/reload cycle of a long run inflates the pool by a share — the bug this design
exists to prevent. (`rebuildAround` and `adoptNeighbour` prune first for the same
reason.)

### Transfer modes

`FIRST_FOUND / ROUND_ROBIN / RANDOM` are **per network**, not per cable: cycling any
cable BFS-applies the mode across the whole run (mixed tiers included), and placement
inherits the adjacent run's mode. Connection arms sync through vanilla's neighbour
shape-update pass (`getStateForPlacement` + `updateShape`, the pane mechanism) — never
re-`setBlock` the cable from `onPlace`: with the state already changed, `Level#setBlock`
skips the neighbour notifications and the run stops connecting.

## Break/pick-block persistence

Stored FE and the six-face config ride as **data components** (`FeDataComponents`:
`fe_energy` `intRange(0, MAX_INT)`, `fe_io` `intRange(0, 0x0FFF)`) via
`collect/applyImplicitComponents` + the loot table's `copy_components`. Slot contents
deliberately spill instead (no duplication). Placement restore runs before the first
tick, so a block entity's transient buffers must already be tier-sized at construction
(the generator's `BufferHandler` is constructed with its tier capacity, not a default).

## Menus

Generator/battery menus: 1 machine slot + 36 player slots, a synced `ContainerData`
slice (energy, burn, packed io), and `clickMenuButton` ids `FACE_BUTTON_BASE + ordinal`
cycling the real block entity server-side; fallback (no-BE) constructors exist for the
`blockEntity == null` case with matching counts.

## Performance (2027-01 audit)

**Methodology.** A temporary nanoTime probe wrapped `distribute()`, `insertWith()` and
`rebuildAround()`, and a temporary gametest drove the **production path** (real
generators burning coal, real batteries as sinks, real self-scheduled block ticks —
no synthetic handlers) through layouts of 5→400 cables, 20-sink fan-out, a
no-consumer full pool, idle runs, cable tiers, and 1/4/16/64 separate networks, in
100-tick windows on `runGameTestServer` (dev machine, single sample, JVM warmed by the
rest of the suite first). Numbers are order-of-magnitude, not benchmarks — JIT/GC
outliers inflate averages by up to 10× on the biggest windows — but the *shape* of the
scaling is consistent. The probe and bench were removed after the run; re-instrument
the same three methods to re-measure.

### The distribution pass (only per-tick cost)

One pass per tick per **live** run (pool non-empty). Per pass, per cable: six
`getBlockState` face checks, capability lookups **only for non-cable faces** (cached,
hit-path is a field read), and at most one transactional move per accepting face.
So expected cost is **O(members)** per tick per active run, with a cheap constant.

Single run, base cables (1024 FE/t), one base generator (192 FE/t with the coal
bonus), battery at the far end — per-network pass stats:

| Run (cables) | Passes / 100 ticks | Mean µs / pass | µs / cable·pass |
|---|---|---|---|
| 5 | 103 | 38 | 7.6 (JIT-cold window) |
| 10 | 105 | 45 | 4.5 |
| 25 | 113 | 68 | 2.7 |
| 50 | 100 | 114 | 2.3 |
| 100 | 100 | 186 | 1.9 |
| 200 | 146 | 394 | 2.0 |
| 400 | 146 | 550 | 1.4 |

- Warm steady state is **~1.4–2.3 µs per cable per pass** for runs ≥ 50; the early
  rows are JIT warmup, not scaling.
- A supply-limited run whose pool drains early in the pass (the `stored <= 0` break)
  is far cheaper — 400-cable minimum pass was 9 µs, and 64 separate 25-cable runs
  (each gen ≤ its battery) totalled **~190 µs/tick for all 1600 cables**.
- A full pool with **no** consumer still passes every tick (nothing drains): 400-cable
  mean 59 µs/pass — pure face-scan floor ≈ 150 ns/cable.
- Sinks barely move the needle: 20 batteries spread over the 400-cable run raised the
  mean pass to ~163 µs (move work + a larger circulating pool), still ~1% of a tick.

### Network count

Per-network overhead is one scheduled block tick + one object — costs add by **total
cable count across live runs**, not by network count. 1/4/16/64 networks × 25 cables:
total distribution cost ~63 / 108 / 160 / 189 µs per tick (includes probe residual
traffic, so treat as ceilings).

### One-off (topology) costs

| Event | Measured |
|---|---|
| Place one cable joining a run of n | ~35–65 µs for n ≤ 50; ~170–830 µs mean for n ≈ 100–400 (single-tick worst outlier ~48 ms while JIT-warming) |
| Build a 400-cable run inside one tick | ~275 ms total (one tick stalled; hand-placing is per-click invisible) |
| Break one cable mid-run (split) | ~0.6–3 ms |
| Remove a 400-cable run | ~215 ms total |
| Chunk load a run | one self-heal block tick per cable, ~1–12 µs each, then zero |

The BFS itself is small; the growth comes from pooling/resharing the whole touched
run — fine at these µs–ms sizes, and it only ever runs on placement/removal ticks.

### Idle, insert and memory

- **Idle runs cost zero passes.** The self-scheduling chain idles out at an empty
  pool; `onLoad`'s one-shot self-check is the only per-cable event, once per load
  (measured idle 50-cable run: ~2 ms across its placement window, nothing after).
- **Insert path** (neighbour → pool): ~0.5 µs (25-cable runs) → ~2 µs (400-cable) per
  insert. It scales with run size because `insertWith` reconfigures the pool from
  `capacity()`, which **walks all members on every insert** — see improvement notes.
- **Memory**: one `CableNetwork` + one `SimpleEnergyHandler` per run; per cable a
  normal block entity with a lazily-populated 6-slot capability-cache map. No
  per-tick graph allocations beyond one small `ArrayList` per cable per pass. Tens of
  KB per thousand cables.

### What the audit found (fixed 2027-01)

`getEnergyHandler` used to return a face handler **bound to the `CableNetwork` object**
current at query time. Neighbouring machines look cables up through a
`BlockCapabilityCache`, which pins the returned **handler object** until the cable's
*block* changes — and any topology rebuild (extending/splitting/merging a run) swaps
the `CableNetwork` under every member **without touching any block**. The pinned
handler kept writing into the **dead** old pool: the generator's buffer filled,
generation paused, and the whole run silently stopped delivering the moment any cable
was added. Pinned by gametest **`fe_power_line_grow`**; the fix resolves the network
*live, per call* inside `NetworkFaceHandler` (the cache pinning behaviour itself is
general NeoForge — remember it for any capability that closes over mutable state).

### Improvement candidates (not yet done)

- Cache run capacity and invalidate on membership change, so `insertWith`/
  `distribute` stop walking members just to reconfigure the pool (inserts dominate
  for networks with many attached generators).
- Hoist/reuse the per-cable `ArrayList` of faces in the distribution loop (allocation
  churn proportional to cables × ticks).
- A pool that holds energy with no sink rescans forever at full pool; a cap (or
  parking producers) would silence that corner entirely.

## Game tests that pin this behaviour

`fe_chain`, `fe_battery_battery_charge`, `fe_cable_buffer`, `fe_generator_faces`,
`fe_menus_persistence`, `fe_in_out_faces`, `fe_cable_network`,
`fe_cable_connections`, `fe_generator_tier_rate`, `fe_power_line_grow` (extending a
live run must not kill its supply — see the performance audit above) — extend them
when touching transfer logic. Note the chunk-unload share accounting is deliberately **not** gametested (real
chunk unload/reload can't be staged inside a gametest instance; vanilla level ops always
`setRemoved` a BE, which is the *other* prune branch) — it is guarded by the invariants
above; re-derive them before changing `pruneMembers`/`saveAdditional`.
