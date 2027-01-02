# Changelog

All notable changes to this project are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/). Releases publish automatically on merge
to `main` (version derived from Conventional Commits); this file stays the human-curated
summary — keep `Unreleased` current and fold it into a version section when convenient.

## [Unreleased]

### Added
- **The Lava-Infused Drill (test content — no crafting recipe yet)** — a 3D
  mining-drill tool that mines everything a diamond pickaxe, shovel **and** axe can
  mine (diamond speed 10.0) for exactly 1 attack damage. No durability: it spends
  **100 FE per block broken** from a 10,000 FE tank on the item, plus enchantment
  surcharges (+50 per Efficiency level, +100 per Fortune level, +200 Silk Touch) with
  Unbreaking discounting 10% per level up to a hard 40% cap. Uncharged means it won't
  mine at all; recharge it in any battery's charge slot (standard item energy
  capability, interop-ready). Animated lava veins on the housing, diamond tip, and a
  bit that spins while mining. Pinned by the new `drill_mining` gametest (tags, cost
  ladder incl. the cap, exact per-break billing, uncharged gate).
- **Gametest coverage sweep** — six new behaviour tests close the gaps left by early
  development: Lava-Infused Coal really burns as furnace fuel (`fuel_registration`), the
  generator's bonus-fuel output multiplier (`generator_coal_bonus`), full bonus-fuel kits
  that run one real job end-to-end on each machine family (`furnace_bonus_kit`,
  `crusher_bonus_kit`, `infuser_bonus_kit` — the infuser's needs ~640 ticks at the 125%
  bonus speed, pinned with a wider tick budget), and a placed cable inheriting its run's
  transfer mode (`cable_mode_inheritance`). The suite is 25 strong and green.
- **Batteries can charge batteries** — directly (an Out face against a neighbouring
  battery) and through cables (Out face → cable network → the next battery), so players
  can chain networks: generators → battery → cables → battery → machines. Every hop is
  capped by the tier transfer rate, so linked batteries equalise instead of
  circulating energy around a loop — no per-tick spinning, no runaway.
- **Cable runs now share a network energy buffer**: every cable in a connected run adds
  2× its transfer rate to one shared FE pool that drains toward attached consumers once
  per tick while it holds anything, so long runs ride out bursts without a battery at
  every drop-off. The pool is a small int ledger with a self-scheduling distribution
  tick that idles out when empty (zero cost while idle; cheaper than the old
  per-insert wave); it survives chunk unloads and is conserved across split/merge, is
  extractable by other mods, and shows as a **Network buffer** line in the cable's
  Jade tooltip.
- **Generator GUI burn-time indicator**: while fuel is lit, the remaining burn seconds
  print just below the fuel slot in the main GUI — no need to open the stats fly-out.
- **Jade shows the looked-at face's mode** on generators and batteries (new
  "Looking at <face> face: <mode>" line); cable tooltips gain the network buffer line.
- **Fly-out panels remember their open/closed state** across GUI re-opens, for every
  machine in the mod (furnace, crusher, infuser, generators, batteries — both the stats
  and the side-configuration fly-outs): open one, leave the GUI, and it's still open
  when you come back, until you close it yourself.
- **Generator internal buffer raised to 10× transfer** (base tier 512 → 2,560 FE; the
  whole ladder now 2,560/5,120/10,240/20,480 FE).
- **Face configuration moved into a side configuration fly-out** on the generator and
  battery GUIs. The six face buttons are gone from the panel itself; an "s" button beside
  the "i" stats button opens a fly-out listing all six faces with their mode, a
  mode-coloured chip and — when something is connected — a **preview icon of the block on
  that face** (hovering a row names the connected block; empty faces show a dash).
  Clicking a row cycles that face's mode on the real block, exactly like a wrench hit
  in-world. The fly-out paints above JEI and its screen area is registered as a JEI
  exclusion, so the JEI panel can never cover it.
- **Lava-Infused Wrench**: the service tool for the whole FE family, crafted from four
  Lava-Infused Iron Ingots laid out in a Y (its own silhouette). Right-click a machine
  face to cycle its energy mode, right-click a cable to cycle its run's transfer mode,
  and sneak right-click any FE machine or cable to break it **instantly** (stored FE and
  face setups ride the drop as usual). Left-clicking a machine face with the wrench also
  cycles that face — a wrench never mines the blocks it services. Registered in the
  shared `c:wrenches` tag and recognised through it (plus `neoforge:`/legacy `forge:`
  wrench tags), so other mods' wrenches configure these machines and this one works with
  mods that read the same tags. Veined, animated icon drawn by a new pipeline script.

- **`/lavaconfig` — every config option from chat.** Browse, inspect and change every
  option without opening the config screen or touching the TOML:
  `/lavaconfig list [section]`, `get <option>`, `set <option> <value>` and
  `reset <option>`, addressed by the dotted config path (e.g.
  `batteries.baseBatteryCapacityFe`) with tab-completion throughout. `list` lines are
  clickable and hover to the option's help text, default and range; integers are
  range-checked (bad values are refused, never half-applied); booleans take
  `true`/`false`. Changes apply immediately, save to the config file and are pushed to
  every connected client (GUIs, Jade and JEI read the new value right away). Needs
  OP-level permissions, like `/gamerule`. A gametest (`config_command_roundtrip`) pins
  that the command registry covers exactly the spec's options, so every future option
  becomes a command for free — or fails the build.
- **Bonus fuel is now configurable, per machine family.** The Lava-Infused Coal perks
  inside furnaces, crushers and infusers were hardcoded while the generators' coal
  bonus already had options — now they all do: `*CoalBonusBurnTicks` (burn time inside
  the family, 3200 default, 0 = normal burn), `*CoalBonusSpeedPercent` (extra speed
  while the coal's fuel cycle runs, default 25) and `*CoalBonusOutputChancePercent`
  (double-output roll, default 10) for `furnaces.`, `crushers.` and `infusers.`
  sections. All live like the rest: the machine fly-outs, Jade and JEI show the current
  values, and `/lavaconfig set furnaces.furnaceCoalBonusOutputChancePercent 25` works
  mid-game. JEI's crusher page also gained its (missing) bonus-fuel description.
- **Cable network performance report.** The full audit is in the docs: a player-facing
  "What cables cost" section in [Forge Energy](docs/user/forge-energy.md) and the
  measurement method, per-size tables and one-off topology costs in the developer
  [FE Network Design](docs/dev/fe-network-design.md). Headline: idle runs cost exactly
  nothing, and an actively-fed run costs ~1–2 µs per cable per tick (a 400-cable live
  line ≈ 1% of one game tick).

### Changed
- **Battery GUI redesigned:** the vertical bar became a wide horizontal gauge that fills
  left → right with the stored charge, the charge slot sits directly beneath it, and an
  exact **stored / total FE** read-out prints centred between the two — the panel's empty
  middle finally does something useful.
- **Generator burn-time read-out moved below the fuel slot** (was printed beside the
  flame, where it looked glued to the icon).
- **Dependabot PRs can now auto-merge.** `.github/dependabot.yml` asks for
  `commit-message: style: conventional` (their commits and PR titles come out as
  `chore(deps): bump ...`), and a new `commitlint.config.mjs` relaxes exactly the two rules
  those commits trip — capitalised subjects (`subject-case`) and the long dependency-list
  body lines (`body-max-line-length`). Previously every dependency PR failed the required
  `Lint Commits` check and sat blocked waiting for manual intervention.
- **All battery faces default to In/Out** (was In) — a freshly placed battery receives
  and answers extraction on every side out of the box; set the relay side to Out when
  chaining networks. Cycle order from the default is now In/Out → Off → In → Out.
- **Generators are source-only: faces offer just Out ⇄ Off.** In and In/Out are no
  longer selectable (in GUI or in-world sneak-click), every face refuses incoming
  inserts, and legacy saved/dropped In or In/Out faces normalise to Out on load — a
  generator can never be back-fed.
- Side-configuration fly-out footer text (and any long connected-block name) is now
  ellipsised to fit the panel instead of printing past its edge.
- **Cables now look like real power cables**: each tier is painted as a jacketed
  cross-section — protective sheathing tinted to the tier (red rubber for Base, grey for
  Iron, mustard for Gold, teal for Diamond) with the tier's metal as a wire running
  through the centre, and small lava veins flowing through the sheath, animated like
  every other block in the mod.
- **In-world side configuration moved from sneak right-click to the wrench.** Sneak
  right-clicking a generator/battery face or a cable with any item (or an empty hand)
  used to cycle modes — easy to trip by accident while building crouched, silently
  switching a face to Off. That gesture is gone: configure with a wrench right-click
  (or left-click on machine faces), break instantly with a wrench sneak right-click,
  and plain right-clicks keep opening GUIs. `fe_wrench_service` pins the wrench itself.

### Fixed
- **Lava-Infused tools accepted no enchantments at all** — not from the enchanting
  table, an anvil, or even `/enchant`, and JEI listed nothing compatible. Enchantment
  applicability is tag-driven: every `#minecraft:enchantable/*` tag pulls in vanilla's
  tool-type tags, and our tools were in none of them. They now register as the tool they
  are (`#minecraft:swords/pickaxes/axes/shovels/hoes` plus the matching `#c:` tags), so
  each accepts exactly its vanilla counterpart's enchantments and other mods' tool and
  enchantment addons see them correctly. Pinned by the new `tool_enchantability`
  gametest.
- **Extending a live cable run could kill the whole run's supply.** Neighbouring
  machines look cable faces up through self-invalidating capability caches that pin the
  returned handler *object* — and that handler was bound to the network object current
  at query time. Adding (or removing/splitting/merging) any cable re-forms the network
  under **every** member of the run without touching a single block, so every cached
  handler went on writing into the dead old pool: the generator's buffer filled and
  paused, batteries froze mid-charge, and tooltips showed nothing wrong. Cable face
  handlers now resolve their run **live, per call**, so rebuilds are invisible to
  neighbours. Pinned by the new gametest `fe_power_line_grow` (extend an energised
  line, both batteries must keep charging). Found by the cable-network performance
  audit.
- **The `fe_power_line_scale` gametest was intermittently failing on a phantom cable
  fault.** The framework spaces test structures only `template width + 5` apart, and
  vanilla's `empty` template is 1×1×1 — so neighbouring tests landed 6 blocks apart
  while our code-planned layouts reach +7 from the origin: another test's generator
  materialised on a power-line cable, isolating the end battery, and the test blamed
  the cable network. Every test now registers with 10 blocks of padding, which
  inflates its bounds (and the cleared space around it) so layouts can't overlap.
  A latent collision since the batch grew — it had only been losing the coin flip.
- **The crusher, infuser, generator, battery and cable config sections were silently
  nested under `furnaces`** in the TOML (a missing section-close in the builder chain).
  Everything loaded and applied, but the file and the config screen showed the wrong
  hierarchy, and any hand-edits under those nested headings no longer carry over — the
  corrected file puts every section at the top level, so bump any customised values back
  into place once after updating (the `/lavaconfig` commands make that quick).
- **Cables that joined a run late — across a chunk border, after a split, or when a
  chunk reloaded — never became part of the network.** Nothing inside a run ever
  queries a cable's own capability, so a cable that missed the formation pass just
  sat on its own invisible empty buffer: every device beyond it received nothing,
  which was the other half of the dead-battery report. Each cable now places a
  one-tick self-check when it loads: it joins the single adjacent run — or, if it
  happens to bridge two separate runs, the rebuild merges both pools together.
- **Batteries past the first one on a long cable run never charged** — the reported
  "generator lit, cable buffer empty, dead batteries" line was real, not a setup
  mistake. Each distribution pass let every cable try to export the run's **whole
  pool**, in member order: while the generator's per-tick output is smaller than what
  the first attached battery happily accepts, the first cable with a consumer drained
  the pool dry, and every consumer further along the run saw exactly 0 FE — forever.
  (The buffer still read nearly empty in Jade, because it emptied every pass.) The
  pass now splits the pool fairly: each cable exports up to its own tier rate, but
  only its proportionate share of what the run currently holds, so every attached
  device charges and they share a limited supply instead of being starved by cable
  order. A new gametest (`fe_power_line_scale`) pins the exact shape — a generator
  feeding a six-cable run with three batteries at the top, side and far end — and
  all three must be charging.
- **Mining a cable sprayed purple-and-black missing-texture fragments.** The generated
  cable block models are raw JSON element models, and unlike the templated models they
  never declared a `particle` texture slot — block-break particles sample that slot, and
  without it every fragment resolved to the missing-texture checkerboard. Every cable
  model now declares `"particle": "#cable"` (the same slot vanilla's own element models
  declare), so mining shows fragments of the real jacket texture.
- **The generator and battery GUIs were near-black.** They now use the vanilla GUI grey panel
  with a dark bevel like every other machine screen (the stats fly-out keeps the mod's dark
  style, as everywhere else).
- **The six face buttons were invisible dead outlines.** They were positioned with GUI-relative
  coordinates handed to the screen as absolute ones, so the actual buttons — label, sprite and
  click zone — rendered off in the top-left corner while only the mode-coloured outlines sat in
  the GUI. They now render as proper labelled buttons (U/D/N/S/W/E) exactly where the outlines
  are, and clicking cycles that face.
- **Cables did not connect to neighbours, and replacing a cable broke the connection look.**
  The block recomputed its connection properties inside `onPlace` with a manual `setBlock`,
  which — because the state at that position had already changed — *suppressed* vanilla's
  neighbour notification pass, so adjacent cables/machines were never told about the placement
  (and a manual update never notified them either). Cable connections now run through vanilla's
  neighbour shape-update mechanism (`getStateForPlacement` + `updateShape`, exactly what glass
  panes use): placement connects both sides immediately, removal retracts, and a replaced cable
  re-attaches. A new gametest (`fe_cable_connections`) pins all three.
- **Energy Cable items and held models were huge all-connected crosses** (the pane-style
  inventory model with all six arms), which also read flat in the inventory. They now show a
  small unconnected core stub — matching how a lone placed cable looks.
- **Battery items had broken (missing-texture) icons in the inventory on every tier.** A block
  item with no explicit item model falls back to the plain `block/<name>` model, and the
  batteries only ever generated their 16 per-charge-stage models — the plain base model was
  missing, so the icon resolved to nothing. Datagen now emits the plain cube-bottom-top base
  model for all four batteries (matching the charge=0 stage).
- **The lightning-bolt glyph on generator tops and battery sides didn't read as a bolt.** The
  procedurally drawn bolt was a broken diagonal smudge; the texture pipeline's glyph was
  redrawn as a proper connected zigzag (diagonal stroke, central jog, lower stroke) and all
  generator/battery textures were regenerated from it.
- **Cable items looked like flat 2D decals and cable joins looked off in-world.** The cable
  core/arm element models left their faces on default UVs, so each face sampled the whole
  16px texture — mostly the transparent padding around the sleeve band — rendering as a
  thin flat image. Every cable face now crops to the sleeve band's UVs, so items show a
  solid sleeve and arms butt cleanly against the core.
- **The JEI fuel lists showed the burn-time stats twice, once as a nameless ghost tooltip.**
  Each fuel card attached its stats both to the fuel slot's tooltip (with the item's name)
  and to the whole card via the category's tooltip hook — and JEI fires that hook everywhere
  in the card *except* over the slot, so sweeping the mouse above or below a fuel item
  popped up an unnamed "burnable item stats" block. The card-level copy is gone; hovering a
  fuel item shows one tooltip with its name and stats, and the empty card shows nothing.
- **Crushing and Infusing recipe cards were too cramped.** The 22px progress arrow overlapped
  the input slot and touched the output (input 5, arrow 15, output 38 in a 61px card). The
  cards now use vanilla smelting's layout — an 82px card with the arrow centred between the
  slots — so input, arrow and output have real gaps like furnace recipe cards.
- **The machine GUIs' progress arrow and flame were not clickable.** Every machine (furnace,
  crusher and infuser) registers JEI clickable areas for them — arrow opens the machine's
  recipes, flame opens its live fuel list — but the areas were handed to JEI as
  screen-absolute rectangles while JEI 29 queries handlers with mouse coordinates already
  relative to the GUI's top-left and offsets returned areas itself. The zones therefore only
  "hit" if the GUI happened to sit at (0,0) and the shortcuts never fired. The areas are now
  expressed relative to the GUI; hovering the arrow/flame shows JEI's "show recipes" tooltip
  and clicking opens the matching category.
- **Every generator tier above base silently ran at base-tier rates.** The internal FE
  buffer clamped inserts and extractions to its construction-time 256 FE/t regardless of
  tier, so Iron/Gold/Diamond generators accumulated and pushed at 256 FE/t instead of
  their configured 512/1024/2048. Buffer limits are now re-set with the tier/config
  every tick; a new gametest (`fe_generator_tier_rate`) pins the golden tier's real
  production and extraction rates.
- **Cable networks gained energy every time a member's chunk unloaded and reloaded.** The
  run's shared buffer was persisted as an equal share per cable but the live pool never
  gave a chunk-unloaded member's share back, so the reload's share stacked on top of it —
  escalating once per unload/reload cycle. Members now record exactly what they saved
  and the pool deducts it once when a stale member is pruned; totals are conserved
  across chunk boundaries.
- **A charged cable run could go silent after its chunk reloaded.** The saved
  distribution tick fired against a freshly-loaded cable whose network field was empty
  and did nothing; the tick hook now re-forms the network (a cheap no-op while the run
  is live) before distributing.
- **Furnaces/Infusers with a corrupted or partially-written save could cook forever
  without ever finishing** (a zero total cook time was never re-seeded). Progress now
  re-seeds from the matched recipe whenever the total is unset.
- **A high-tier generator broken while holding FE could lose that energy when placed
  back** — its buffer was only base-tier-sized until its first tick, but placed FE
  restores happen earlier. Buffers are now tier-sized from construction.
- **A hand-corrupted `dust_history.txt` line could crash startup** while building the
  dust id; invalid lines are now skipped with a warning.
- Dev-built JARs no longer mislabel themselves `0.2.4` — the local fallback version
  follows the shipped releases.

### Changed
- **Cable routing modes are per-network, not per-cable.** Sneak-right-clicking any cable now
  cycles the transfer mode of every cable in the connected run (tier-blind — mixed-tier runs
  switch together), and a cable placed against an existing run starts with that run's mode, so
  extending a network never leaves a rogue round-robin/direct cable in the middle.
- **Crushers now run at their same-tier furnace's pace.** One ore now takes as long as one
  smelt at the same speed setting (base 200 ticks at 100%, not 100), so a crusher processes
  items — and consumes fuel — at exactly the rate of the furnace it is named after: 12 ores
  per coal like a furnace smelts 12 items (16 with Lava-Infused Coal bonus fuel), where
  crushers previously worked twice as fast on double the fuel. Speed settings themselves
  (the 150/175/200/225% tier ladder and the config range) are unchanged — crushes just take
  twice as long at any given setting.

### Added
- **Generator and Battery GUIs.** Right-clicking a generator or battery (any tier) now opens a
  themed GUI instead of just accepting item clicks: a vertical energy bar fills with the block's
  internal buffer, and a **fuel slot** (generators — any furnace fuel) or **charge slot**
  (batteries — accepts any energy-bearing item and charges it at up to the tier's transfer rate,
  sharing the battery's per-tick budget with its outputs) sits in the panel. Like the other
  machines, an info flyout (also openable from JEI's description page) lists live stats — stored
  FE, generation/transfer rate, burn time, charging line and the per-side summary. Sneak-
  right-click still cycles the face you clicked.
- **GUI face configuration.** Each generator/battery GUI shows a 3×2 grid of labelled face
  buttons (U/D/N/S/W/E) around the energy bar; each button is outlined in its mode's colour and
  tooltip-updates every tick, and clicking cycles that face on the real block — no more blind
  sneak-clicking to find a face.
- **In/Out face mode.** The face cycle is now In → Out → In/Out → Off. An In/Out face both
  accepts energy pushed into it and lets neighbours extract through it. Safeguard: the block's
  own per-tick push only ever uses pure Out faces, and the battery anti-loop rule still applies,
  so an In/Out face can bridge a machine and an item without putting the block back onto a
  cable network it is already part of.
- **Generators and batteries keep their energy and side configuration when broken.** Stored FE
  and the six-face I/O config ride on the dropped block as data components (the vanilla
  shulker-box `copy_components` loot path), and placing the drop restores both — a charged,
  configured battery moved across a base stays charged and configured. Creative pick-block
  carries the same components automatically.
- Three new gametests cover the FE additions: menu wiring + component persistence through
  collect/apply, In/Out and INPUT/OFF face safeguards, and network-wide cable routing with
  placement inheritance.
- **Lava-Infusers** — four new tiers of smooth-stone machine (Lava-Infuser, Iron, Golden and
  Diamond Lava-Infuser at 100/125/150/175% configurable speed) that **infuse** vanilla Coal,
  Redstone, Lapis Lazuli, Diamond and Iron/Gold ingots into their glowing Lava-Infused copies.
  Infusers run only the new data-driven `lava_infused_redux:infusing` recipe type — never
  standard smelting — and are deliberately slow: 800 ticks per item at the base tier, so one
  coal powers **2 infusions** where a vanilla furnace smelts 8 (fuel burn still scales with
  speed by default, so every tier keeps the 2-per-coal pace). Furnace-shaped machinery: bonus
  output slot, Lava-Infused Coal bonus fuel (extended burn, +25% while burning, 10% second
  output), hopper I/O, stats fly-out, and JEI — an "Infusing" category, per-tier fuel lists,
  clickable arrow/flame, a themed description page, and Jade tooltips (speed, items left,
  fuel time and the bonus-fuel line) like the other machines. The base is crafted from a ring of
  new **Lava-Infused Smooth Stone** (the smelted form of Lava-Infused Stone) around a
  Lava-Infused Redstone; upgrades add Lava-Infused Redstone plus the tier's Lava-Infused
  storage blocks. Veined smooth-stone textures are colour-graded per tier with the furnace
  face cut into the front; the base tier's faces tile seamlessly with placed Smooth Stone.
  An in-world gametest covers placement, the bonus slot, recipe resolution and a live
  coal-fired infusion on the tick loop — the Lava-Infused result must appear and the input
  must be consumed. (Base-recipe centre note: the design's "Lava-Infused Redstone Dust" is
  the existing Lava-Infused Redstone item — the mod has no separate redstone dust.)
- Lava-Infused materials: **Coal, Redstone, Lapis Lazuli and Diamond** each as a glowing,
  veined ore block, a material item, and a storage block — exact copies of the vanilla
  counterparts (same hardness, tool tier, drop counts and Fortune/silk behaviour). All are
  in the creative tab.
- Ore vein replacement worldgen: **25% of every vanilla coal/redstone/lapis/diamond vein**
  in the overworld places the Lava-Infused ore instead — same positions, sizes and random
  stream (a data-driven `random_selector` swap, no new veins, vanilla ore density
  unchanged).
- Material recipes: condense 9 items → storage block, unpack block → 9 items (vanilla
  3×3/shapeless), smelt ore → 1 item (vanilla XP values), and crush ore block → 3 items in
  the Crusher — more total yield per vein than smelting, at the cost of the XP.
- **Bonus fuel**: Lava-Infused Coal in mod machines burns 16 items' worth (3200 ticks vs
  the standard 12-item/2400-tick value vanilla furnaces also see), runs the machine +25%
  faster while that fuel cycle burns, and rolls a 10% chance per finished recipe to also
  fill the machine's new **bonus output slot** (the fourth slot beside the normal output;
  hoppers drain it first). Recipes only start while both output slots have room, so bonus
  results are never voided. The stats fly-out and Jade tooltips show a bonus-fuel line
  while it is active.
- Animated Lava-Infused textures for all 12 new blocks/items (same 48-frame vein pipeline;
  item icons mask the veins to each item's shape).
- **A full Forge Energy (FE) power network — 4 Generators, 4 Batteries and 4 Energy
  Cables.** Generators burn any furnace fuel and generate 128/256/512/1024 FE per tick
  (transfer 2×), with Lava-Infused Coal as their best fuel (+50% output and +50% burn time);
  Batteries buffer 256K/512K/1.024M/2.048M FE and move 256–2048 FE/t; Cables carry
  1024/2048/4096/8192 FE/t and pick neighbours **First Found, Round-Robin or Random Fill**
  (sneak-right-click to cycle). Generators and batteries configure **per-face I/O**
  (sneak-right-click cycles In → Out → Off; plain right-click feeds generators fuel, hoppers
  work too). **Anti-looping by construction**: batteries never push into cables or other
  batteries, cables are zero-buffer and never send energy back out of the side it arrived
  from, and generators refuse intake on output faces — two batteries on one network can
  never charge each other, and cable rings are harmless. Every FE value is a per-tier, per-
  block-type **config option** (24 new entries under Generators/Batteries/Cables), and the
  machines read their config live. Jade tooltips show stored/capacity FE, generation and
  transfer rates, burn time, side I/O counts and cable modes; four new JEI description pages
  explain the FE families with the live configured numbers, joining new pages for the
  glowing stone family and the legacy dusts so every block and item in the mod carries an
  info page. Built on NeoForge 26.1's native `EnergyHandler` capability
  (`Capabilities.Energy.BLOCK`) and transactional transfers — FE units interoperate with the
  deprecated `IEnergyStorage` world. Blockstates do the rest: generators light a pulsing
  bolt while burning, batteries fill the bolt on every face with stored charge (16 stages),
  and cables connect glass-pane-style. Generators/batteries are a Lava-Infused Smooth Stone
  ring around Lava-Infused Coal/Redstone with vanilla-block upgrade rings; cables craft as a
  3-in-a-row for 6, upgrading 4-at-a-time. Two gametests prove the chain (generator → cable
  → battery actually charges) and the anti-loop rule (a charged battery facing a cable never
  moves a joule).

### Fixed
- **The Crushing and Infusing JEI tabs were empty in a running game.** Those categories
  read the custom recipes back out of NeoForge's client recipe resync — but 26.1 only sends
  a recipe type to clients when the mod opts into it via `OnDatapackSyncEvent.sendRecipes(…)`,
  which we never did, so the client-side recipe map never contained a single crushing or
  infusing recipe and no amount of `/jei reload` could fill the tabs. The mod now opts both
  custom types into that sync (join and datapack reload), and JEI — which itself reloads on
  the resync — shows both categories' recipes as soon as the player enters a world.
- **JEI description pages were hard to read.** The page body was styled light grey, which
  nearly vanished against JEI's light grey info panel; the body now renders in the default
  dark text colour (the gold titles are unchanged).
- **Machine info fly-outs could draw text outside the panel.** Long lines — the Lava-Infused
  Coal bonus line above all — now word-wrap inside the fly-out width on the furnace, crusher
  and infuser screens.

### Fixed
- **Crusher recipes now show in JEI.** The `lava_infused_redux:crushing` recipe type —
  raw ore → 2 dust, lava-infused ore block → 3 materials, and the 1:1 dust conversions
  between this mod's dusts and other mods' canonical dusts — had no recipe-viewer presence
  at all: it is a custom type, so the vanilla recipe book never lists it, and no JEI
  category existed, which made the cross-mod dust conversions look impossible even though
  they worked. Crushers are now catalysts for a new "Crushing" JEI category that lists
  every loaded crushing recipe (built from NeoForge's client recipe sync, which 26.1
  vanilla dropped along with its recipe objects). A gametest asserts the injected recipes
  load and match, and logs every loaded crushing recipe id to help packs diagnose gaps.
- Machine info fly-outs now show the **Lava-Infused Coal bonus stats**: the fly-out speed,
  items-left value and the bonus line were re-derived on the client from block-entity
  state that never receives the server's derived values, so they stuck at the base values
  no matter what fuel burned. The machine menus now cache the synced values on the client.
- **Placing a Lava-Infused furnace no longer crashes the game.** The bonus output slot was
  appended to vanilla's inventory list, which in 26.1 is fixed-size (`NonNullList.withSize`
  is backed by `Arrays.asList`), so constructing a furnace block entity — placing one, or
  even loading a chunk containing one — threw `UnsupportedOperationException`. The slot list
  is now rebuilt at four slots the same way vanilla's own loader resizes it. An in-world
  gametest that places a furnace now guards this path (`runGameTestServer`).
- The crusher's saved inventory (and everything in its slots) was silently dropped when a
  chunk reloaded: the load path cleared the fixed-size slot list before re-adding items,
  and the slot loader skips every index beyond the list's (now-zero) size. The list is no
  longer cleared.

### Added
- Dust continuity across mod changes: a dust this mod registered is never unregistered
  again, so `lava_infused_redux:dust_*` items in saves can never vanish — including when
  another mod (e.g. FTB Materials) provides its own dust for the same material, where both
  dusts now exist side by side. 1:1 conversion recipes link our dust and the other mod's
  dust in both directions through the Crusher (reprocessing, not the crafting grid), and
  our dusts keep their own smelting recipe. (Items from the *other* mod can't be rescued
  when that mod is removed — convert before uninstalling.)

### Fixed
- Dust continuity from 0.6.0 was ineffective when a dust mod (e.g. FTB Materials) was
  installed *after* this mod had already run: our dust items were gone and no conversion
  recipes appeared. Our dust is now registered for every detected material regardless of
  other mods' dusts. The conversions were also moved out of the crafting grid and into
  Crusher reprocessing, so they can no longer collide with single-item crafting recipes
  other mods own for their dusts (such as FTB Materials' tiny dust piles).
- The crusher's stats fly-out (and its flame and progress arrow) never updated while the
  crusher ran: the block entity's synced data never reached the client. Changed values are
  now written back through the menu's data slots into the client-side block entity, exactly
  like the furnaces do.

### Changed
- Animated textures are now 48-frame hard-cut strips for a continuous flow: lava veins and
  furnace faces step 1/3 pixel every 12 ticks (a ~29 s loop — noticeably calmer than the
  earlier pace), and the crusher blender turns 7.5° every 2 ticks.

### Added
- Tiered Lava-Infused Crushers — Base (150%), Iron (175%), Golden (200%) and Diamond (225%)
  automatic raw-ore machines: 1 raw ore → 2 dust. They run on any furnace fuel (an idle
  crusher wastes none), and fuel burn scales with speed by default so every tier crushes
  the same items per fuel (`adjustCrusherFuelToSpeed`, config). Hoppers feed raw ore in
  from above, fuel from the sides and pull dust out below. Base is a veined Lava-Infused
  Stone body, upgrades are the tier's metal block; the blender top spins only while the
  crusher is actually processing (static face when idle). Crafting mirrors the furnaces: a
  ring of Lava-Infused Stone/Deepslate for the base, then tier-block rings around the
  previous crusher. Stone-pickaxe minimum; always drops itself.
- Crusher GUI now matches the furnaces exactly: the vanilla furnace panel (ore, fuel and
  output slots with flame and progress art), a centered tier title (Crusher / Iron Crusher
  / Golden Crusher / Diamond Crusher) instead of the long block name, and an "i" button
  with the same stats fly-out (speed, items left on the fuel, fuel time, time per item,
  fuel-adjustment mode).
- Configuration: per-tier crusher speeds (100–400%, defaults 150/175/200/225) and
  `adjustCrusherFuelToSpeed`, applied live.
- Automatic raw-ore dust system: raw ores from every loaded mod are detected (`raw_<material>`
  naming), existing cross-mod dusts (e.g. FTB Materials) are reused instead of duplicated,
  and missing dusts are registered with the mod's single generic dust icon tinted per
  material. A `lava_infused_redux:crushing` recipe (1 raw ore → 2 dust) is injected for every
  material — using `#c:raw_materials/<material>` tags when present so alternative raw ores
  crush too — and a dust → ingot smelting recipe is added unless the game already smelts
  that dust. Our dusts carry `#c:dusts` convention tags and appear in the creative tab.
- Tiered Lava-Infused Furnaces — Base (150%), Iron (175%), Golden (200%) and Diamond (225%)
  smelting speed — full vanilla-furnace compatibility (hoppers, comparators, recipe book,
  light-when-lit). Each tier has its own animated textures: veined sides/top matching the
  tier material, and fronts with the furnace face composited over the veined block.
- Crafting: the base furnace is a ring of Lava-Infused Cobblestone and/or Cobbled Deepslate
  (any mix); each upgrade wraps the previous tier's furnace in a ring of Iron/Gold/Diamond
  blocks. Furnaces drop themselves and need a pickaxe.
- Fuel economy: fuel burn time scales with the tier's speed by default, so every tier smelts
  the same total items per fuel item; an idle furnace never consumes fuel. The scaling can be
  disabled in config, making faster tiers smelt proportionally more per fuel.
- Furnace GUI info button toggles a right-hand stats fly-out: current speed, items still
  smeltable on the current fuel, remaining fuel time, time per item, and fuel adjustment mode.
- Configuration: per-tier speed (100–400%) and the fuel-adjustment toggle; changes apply live
  and are reflected in the GUI fly-out, Jade tooltip, and (after `/jei reload`) JEI fuel lists.
- JEI: every furnace is a smelting catalyst; clicking the GUI arrow opens smelting recipes and
  the flame opens a per-tier, speed-adjusted fuel list; JEI keeps clear of the open fly-out.
  Jade tooltips show speed, items left to burn, and remaining fuel time.
- Jade tooltips for crushers: crushing speed, and — while it has fuel burning — the items
  the current fuel can still crush plus the remaining burn time.

### Changed
- All animated textures (lava veins, furnace faces, crusher blender) now play with hard-cut
  frames instead of cross-fading between steps, with more frames per loop (16 @ 18t for the
  veins, 24 @ 4t for the blender) — no more blurry fade-into-each-step look.
- Furnace GUI titles now show the tier (Furnace / Iron Furnace / Golden Furnace / Diamond
  Furnace) instead of the plain vanilla "Furnace" on every tier.

### Fixed
- The Lava Infused Redux creative tab appeared at the very start of the tab list (before
  Building Blocks); it now sits after the vanilla content tabs like other mods.
- Creating or loading a world crashed during resource reload: the dust recipe injector
  resolved tag contents inside `ModifyRecipeJsonsEvent`, where tags are lazy proxies that
  bind only after recipes are prepared ("Trying to access unbound tag 'c:ingots/...'").
  All tag access is now `isBound()`-guarded with concrete item-id fallbacks, each detected
  raw-ore item gets its own crushing recipe, and the ingot target also resolves via
  `<material>_ingot` item ids when the convention tag can't be read.
- Furnace side/top/front textures were missing in-game (model texture names didn't match the
  generated texture files).
- All furnace tiers shared the vanilla front; each tier now gets its own veined face with
  lit/unlit variants.
- Lava-Infused stone-family items rendered as flat 2D icons; they now render as 3D blocks
  like normal block items.
- The furnace stats fly-out never appeared with JEI installed: JEI paints its panel after
  the container screen, and its opaque background covered the fly-out while the exclusion
  areas only reflowed the grid. The fly-out now paints after JEI (registered with the
  screen, drawing over the area JEI reserves for it).
- Stats fly-out lines overflowed the panel; labels are shortened (`Speed`, `Items left`,
  `Fuel left`, `Time/item`, `Fuel: balanced` / `Fuel: speed bonus`) and the panel is a bit
  wider, so every line fits at worst-case values.

### Added
- **The bonus output slot is now visible in the furnace and crusher GUIs.** It always
  existed in the menus but sat on blank panel texture, so it looked like an empty gap. It
  now gets a standard slot recess plus a faint gold "+" while empty (which also hints at
  the bonus-fuel double-output roll).
- **Clicking the GUI art opens JEI.** In both machines, clicking the progress arrow shows
  the recipes that machine runs (furnaces: smelting; crushers: the "Crushing" category),
  and clicking the flame icon shows that machine's valid fuels — one JEI category per tier,
  each furnace tier and each crusher tier listed with the fuel items it accepts.
- **JEI fuel lists show live machine values.** Every fuel entry prints its base burn time,
  the burn time inside that machine (honouring the speed-adjust config toggle), and how
  many items one fuel processes there; bonus fuels say so and note their speed boost.
  Values are computed from the current config at JEI (re)load — run `/jei reload` after
  changing machine speeds to refresh them.
- **Lava-Infused Iron and Gold:** Lava-Infused Iron Ore, Gold Ore, their ingots, and
  Block of Iron / Block of Gold storage blocks — each an exact copy of its vanilla
  counterpart (hardness, sounds, mining tier: iron ore and block are stone-tier, gold ore
  and block iron-tier like 26.1 vanilla) that glows with light 4 and carries the animated
  lava veins. Mining drops their Raw Lava-Infused ore with vanilla's Silk Touch/Fortune
  behaviour, and 25% of the vanilla iron and gold overworld veins (including the
  badlands-only `ore_gold_extra`) become the Lava-Infused ores, same positions and rates.
  Condense/unpack, smelting (ore → 1 ingot at vanilla's 0.7/1.0 XP) and crushing
  (ore → 3 dust) recipes all included.
- **Full Lava-Infused tool sets:** pickaxe, shovel, axe, sword and hoe for each of the
  Stone, Iron, Gold and Diamond tiers (20 tools, all in the creative tab). Vanilla mining
  levels and attack damage, **+50% durability**, **+25% mining speed**, and gold-tool
  enchantability (22) on every tier. Crafted with vanilla 26.1's exact patterns using the
  Lava-Infused materials (stone tier: Lava-Infused Cobblestone/Cobbled Deepslate), and
  repairable only with the mod's own `lava_infused_<tier>_tool_materials` tags — never
  vanilla materials, and never on vanilla tools.
- **Raw Lava-Infused Iron and Gold:** veined copies of the vanilla raw ores, dropped by the
  Lava-Infused iron/gold ores with vanilla's Silk Touch/Fortune behaviour, and smeltable
  and blastable straight to the ingot at vanilla's values.
- **Lava-Infused Iron Dust and Gold Dust:** the iron/gold raw chain's dust step. They are
  the census dusts of our own raw ores (`raw_lava_infused_iron` → `dust_lava_infused_iron`,
  1 raw → 2 dust in the Crusher like every other raw ore), they smelt/blast to the ingot,
  and they get dedicated **veined powder icons** (material colour baked in) instead of the
  generic tinted dust icon.
- **JEI description pages.** Pressing i on mod items now opens themed info pages inside
  JEI: Lava-Infused worldgen (on every ore), the raw → dust → ingot chain (on raws,
  dusts, ingots and storage blocks), furnaces and crushers (each showing that tier's
  live configured speed, bonus slot, hopper and GUI-click behaviour), the bonus fuel (on
  Lava-Infused Coal, values from the machine constants), the tool rules (on all 20
  tools), and the plain material round-trips (on coal/redstone/lapis/diamond items and
  their blocks). Long text wraps and paginates automatically; run `/jei reload` after
  config changes to refresh machine numbers.

### Changed
- **Lava-Infused iron/gold ore now drops its Raw Lava-Infused ore** (exactly like vanilla
  iron/gold ore drops raw iron/gold) instead of the finished ingot.
- **Crushing a Lava-Infused iron/gold ore block now gives 3 of its dust** instead of 3
  ingots — re-smelting the dust recovers the same 3-ingot yield, at the cost of furnace XP.
- The texture generator's item-mode centroid pin now lands on the vein's actual cross axis
  (it was swapped), and all item textures were regenerated with it; the dust icons also
  use the generator's new `base_file`/`tint` preset options and a horizontal master vein
  tuned for the wide, low powder silhouette.
- **Documentation restructured for players vs developers**: the docs site now has a
  **User Guide** (getting started, worldgen & retrogen, blocks/materials/tools, machines,
  Forge Energy, configuration reference, compatibility, FAQ) and a **Developer Guide**
  (architecture, building & testing, texture tools, adding content, FE network design,
  dust internals, contributing & releases); the README is a slim entry point linking to
  both. Stale FE/battery documentation text was corrected everywhere (code comments,
  tooltips docs, README).
- **CI hardening**: third-party actions SHA-pinned with Dependabot keeping pins fresh
  (Gradle ecosystem too), a strict `mkdocs build --strict` check on every PR, the `Build`
  workflow's push trigger restricted to `main` (no double CI runs per PR), and a
  `SECURITY.md` private-disclosure policy added.

### Removed
- Dead helpers `EnergyIoMode.canAccept()`/`canGive()` (never called since the face
  handlers switched to mode-driven handlers).
- **Per-item tooltip info lines** (the v0.12.0 feature). The JEI description pages carry
  the same knowledge in full now, so item tooltips are back to vanilla brevity.

### Fixed
- **All 20 Lava-Infused tools showed broken (missing) textures.** Their generated item
  models referenced the texture id without the `item/` folder, so the lookup missed the
  actual `textures/item/…` files and rendered the missing-texture checkerboard.
- **JEI description pages could render raw translation keys instead of text.** JEI
  flattens page components to literal text while building its recipe list, and an
  unresolvable translation key then bakes in as the key itself. The page components now
  carry fallback text (`translatableWithFallback`), so pages always show words; lang
  entries still win when loaded, and the page texts live in one shared place used by
  both the lang datagen and the pages.

## [0.2.4] - 2026-12-31

### Changed
- About 60% of vein branches are now long runners (12–19 px) that cross the entire block and
  continue into neighbouring blocks like the master vein; short offshoots remain for texture.

## [0.2.3] - 2026-12-31

### Changed
- Block textures redesigned: each block shows a single master magma vein threading through the
  rock with thinner branches, in dark magma tones instead of bright yellow. Master path,
  orientation, and branch count are randomized per block type, and each texture stays perfectly
  tileable with copies of itself.
- Vein animation is now one very long, slow, smooth ~14.4 s loop (12 frames @ 24 ticks) with a
  glow current creeping along the channel, so the magma visibly flows through the vein and
  across block borders as it moves.

## [0.2.2] - 2026-12-31

### Changed
- Vein layouts randomized per block type: random vein count (3–5, deepslate 3–4), fully random
  placement, and veins may run horizontally as well as vertically — each vein flows along its
  own axis. All layouts remain perfectly tileable.

## [0.2.1] - 2026-12-31

### Changed
- Block textures now show three thin (≈1 px) lava veins running the entire height of the block
  and connecting seamlessly across neighbouring blocks, with a constant (non-pulsing) slow flow.

## [0.2.0] - 2026-12-30

### Added
- Lava-Infused block family: Lava-Infused Stone, Cobblestone, Deepslate, and Cobbled Deepslate —
  vanilla-counterpart copies that emit light level 4, require at least a stone pickaxe, drop like
  the vanilla stone/deepslate family (Silk Touch keeps the stone-tier block), and smelt from their
  cobbled variants. All four appear in a new Lava Infused Redux creative tab.
- Animated flowing lava-vein textures for all four blocks (6-frame strips with `.mcmeta`, seamless
  across block borders and through the animation loop).
- Overworld worldgen: Lava-Infused Stone veins (4/chunk, y −60..72) replace stone only; Lava-Infused
  Deepslate veins (3/chunk, y −59..8) replace deepslate only; injected via a `neoforge:add_features`
  biome modifier.
- Opt-in retroactive generation for existing overworld chunks, each chunk processed at most once
  per vein type, gated by three common-config toggles that all default to `false`:
  `retroactiveGeneration` (master), `retroactiveStoneGeneration`, `retroactiveDeepslateGeneration`.
- Data generation for all mod content: blockstates, models, client item definitions, loot tables,
  smelting recipes (with recipe-unlock advancements), block tags, the language file, and the
  worldgen configured/placed feature datapack JSON.
- Reusable lava-vein texture generator (`tools/lavavein/generate_lavavein.py`) with presets and a
  built-in validation report (coverage, seam continuity, animation contrast, loop continuity).

### Changed
- Releases are now fully automatic: every merge to `main` derives the next SemVer from the
  Conventional Commits merged since the last tag (breaking → major, `feat` → minor, otherwise →
  patch), tags `main`, and publishes a GitHub Release with the JAR. No manual tag or version-bump
  step; `mod_version` in `gradle.properties` is the local/dev build fallback only.

## [0.1.0] - 2026-12-30

### Added
- Clean NeoForge mod scaffold: Minecraft 26.1.2, NeoForge 26.1.2.130, Java 25, ModDevGradle 2.0.151.
- Mod entry points under `com.skylark193.lava_infused_redux`: `LavaInfusedRedux` (common),
  `LavaInfusedReduxClient` (client), and `Config` (config spec).
- Mod metadata template (`neoforge.mods.toml`), mixin config, and language file for mod ID `lava_infused_redux`.
- MkDocs Material documentation site with automatic light/dark theme and automatic GitHub Pages deployment.
- GitHub Actions automation: CI build, Conventional Commit linting on pull requests, and tag-driven
  releases publishing the mod JAR to GitHub Releases.
- MIT license and AI disclosure statement.

### Removed
- All example code and template assets from the NeoForge MDK (example block/item/creative tab,
  example config entries, template license file, and template README).

[Unreleased]: https://github.com/skylark193/lava-infused-redux/compare/v0.2.4...HEAD
[0.2.4]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.2.4
[0.2.3]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.2.3
[0.2.2]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.2.2
[0.2.1]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.2.1
[0.2.0]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.2.0
[0.1.0]: https://github.com/skylark193/lava-infused-redux/releases/tag/v0.1.0
