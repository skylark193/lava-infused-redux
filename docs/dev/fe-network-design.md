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
  2027-01; pinned by gametest `fe_power_line_scale`). Idle runs cost nothing.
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

## Game tests that pin this behaviour

`fe_chain`, `fe_battery_battery_charge`, `fe_cable_buffer`, `fe_generator_faces`,
`fe_menus_persistence`, `fe_in_out_faces`, `fe_cable_network`,
`fe_cable_connections`, `fe_generator_tier_rate` — extend them when touching transfer
logic. Note the chunk-unload share accounting is deliberately **not** gametested (real
chunk unload/reload can't be staged inside a gametest instance; vanilla level ops always
`setRemoved` a BE, which is the *other* prune branch) — it is guarded by the invariants
above; re-derive them before changing `pruneMembers`/`saveAdditional`.
