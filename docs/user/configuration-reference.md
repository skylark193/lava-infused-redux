# Configuration Reference

Common config: **`config/lava_infused_redux-common.toml`**. Furnace, crusher, infuser
and all Forge Energy options apply **live** — no restart needed — and the GUIs, Jade
tooltips and JEI pages always show the server's current values (FE pages refresh with
`/jei reload`).

## Chat commands: `/lavaconfig`

Every option below can be read and changed straight from chat — no config screen, no
file editing, no restart. Changes apply immediately, are saved to the config file, and
are pushed to every connected player. You need OP-level permissions (the same tier as
`/gamerule`).

```
/lavaconfig list                         the sections and how many options each holds
/lavaconfig list generators              every option in a section with its live value
/lavaconfig get batteries.baseBatteryCapacityFe
/lavaconfig set batteries.baseBatteryCapacityFe 200000
/lavaconfig set retroactiveGeneration true
/lavaconfig reset crushers.baseCrusherSpeedPercent
```

- Options are named by their dotted config path — section dot name, exactly as listed
  in the tables below; the root-level retrogen toggles have no prefix. Tab-completion
  offers sections and option names as you type.
- `list` lines are clickable (opens `get`), and hovering one shows the option's help
  text, default and allowed range; `get` prints the same.
- Integer values are range-checked against the option's allowed range — out-of-range
  or unparsable values are refused with a message, never applied.
- Booleans accept `true`/`false` (also `on`/`off` and `1`/`0`).
- `reset` restores the option's built-in default.
- The mod's config screen menu still works too; the commands and the menu edit the
  same values.

## Furnaces

| Option | Range / default | Effect |
|---|---|---|
| `furnaces.baseFurnaceSpeedPercent` | 100–400 / 150 | Base furnace smelting speed |
| `furnaces.ironFurnaceSpeedPercent` | 100–400 / 175 | Iron furnace speed |
| `furnaces.goldFurnaceSpeedPercent` | 100–400 / 200 | Golden furnace speed |
| `furnaces.diamondFurnaceSpeedPercent` | 100–400 / 225 | Diamond furnace speed |
| `furnaces.adjustFurnaceFuelToSpeed` | `true` | Divide burn time by the speed factor so items-per-fuel stays constant |
| `furnaces.furnaceCoalBonusBurnTicks` | 0–20000 / 3200 | Lava-Infused Coal burn time in furnaces (3200 = 16 items; 0 = use the normal burn time) |
| `furnaces.furnaceCoalBonusSpeedPercent` | 0–400 / 25 | Extra furnace speed % while Lava-Infused Coal burns |
| `furnaces.furnaceCoalBonusOutputChancePercent` | 0–100 / 10 | % chance each finished smelt also doubles into the bonus slot (0 = never) |

## Crushers

| Option | Range / default | Effect |
|---|---|---|
| `crushers.baseCrusherSpeedPercent` | 100–400 / 150 | Base crusher crushing speed |
| `crushers.ironCrusherSpeedPercent` | 100–400 / 175 | Iron crusher speed |
| `crushers.goldCrusherSpeedPercent` | 100–400 / 200 | Golden crusher speed |
| `crushers.diamondCrusherSpeedPercent` | 100–400 / 225 | Diamond crusher speed |
| `crushers.adjustCrusherFuelToSpeed` | `true` | Divide crusher burn time by the speed factor so items-per-fuel stays constant |
| `crushers.crusherCoalBonusBurnTicks` | 0–20000 / 3200 | Lava-Infused Coal burn time in crushers (0 = normal burn time) |
| `crushers.crusherCoalBonusSpeedPercent` | 0–400 / 25 | Extra crusher speed % while Lava-Infused Coal burns |
| `crushers.crusherCoalBonusOutputChancePercent` | 0–100 / 10 | % chance each finished crush also doubles into the bonus slot |

## Infusers

| Option | Range / default | Effect |
|---|---|---|
| `infusers.baseInfuserSpeedPercent` | 100–400 / 100 | Base infuser infusing speed (100% = 800 ticks per item) |
| `infusers.ironInfuserSpeedPercent` | 100–400 / 125 | Iron infuser speed |
| `infusers.goldInfuserSpeedPercent` | 100–400 / 150 | Golden infuser speed |
| `infusers.diamondInfuserSpeedPercent` | 100–400 / 175 | Diamond infuser speed |
| `infusers.adjustInfuserFuelToSpeed` | `true` | Divide infuser burn time by the speed factor so every tier infuses the same 2 items per coal |
| `infusers.infuserCoalBonusBurnTicks` | 0–20000 / 3200 | Lava-Infused Coal burn time in infusers (0 = normal burn time) |
| `infusers.infuserCoalBonusSpeedPercent` | 0–400 / 25 | Extra infuser speed % while Lava-Infused Coal burns |
| `infusers.infuserCoalBonusOutputChancePercent` | 0–100 / 10 | % chance each finished infusion also doubles into the bonus slot |

## Generators

| Option | Range / default | Effect |
|---|---|---|
| `generators.baseGeneratorFePerTick` | 1–100000 / 128 | Base generator FE produced per tick while burning |
| `generators.ironGeneratorFePerTick` | 1–100000 / 256 | Iron generator FE/t |
| `generators.goldGeneratorFePerTick` | 1–100000 / 512 | Golden generator FE/t |
| `generators.diamondGeneratorFePerTick` | 1–100000 / 1024 | Diamond generator FE/t |
| `generators.baseGeneratorTransferFePerTick` | 1–100000 / 256 | Base generator FE/t pushed across its faces (generators never accept) |
| `generators.ironGeneratorTransferFePerTick` | 1–100000 / 512 | Iron generator transfer FE/t |
| `generators.goldGeneratorTransferFePerTick` | 1–100000 / 1024 | Golden generator transfer FE/t |
| `generators.diamondGeneratorTransferFePerTick` | 1–100000 / 2048 | Diamond generator transfer FE/t |
| `generators.baseGeneratorCoalBonusPercent` | 0–1000 / 50 | Lava-Infused Coal output + burn-time bonus in the base generator |
| `generators.ironGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Iron generator |
| `generators.goldGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Golden generator |
| `generators.diamondGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Diamond generator |

Generator **buffers** are always 10× the larger of that tier's generation and transfer —
they follow these numbers, no separate option.

## Batteries

| Option | Range / default | Effect |
|---|---|---|
| `batteries.baseBatteryCapacityFe` | 1000–100000000 / 256000 | Base battery FE capacity (shrinking it keeps any leftover charge) |
| `batteries.ironBatteryCapacityFe` | 1000–100000000 / 512000 | Iron battery capacity |
| `batteries.goldBatteryCapacityFe` | 1000–100000000 / 1024000 | Golden battery capacity |
| `batteries.diamondBatteryCapacityFe` | 1000–100000000 / 2048000 | Diamond battery capacity |
| `batteries.baseBatteryTransferFePerTick` | 1–1000000 / 256 | Base battery FE/t accepted and pushed |
| `batteries.ironBatteryTransferFePerTick` | 1–1000000 / 512 | Iron battery transfer FE/t |
| `batteries.goldBatteryTransferFePerTick` | 1–1000000 / 1024 | Golden battery transfer FE/t |
| `batteries.diamondBatteryTransferFePerTick` | 1–1000000 / 2048 | Diamond battery transfer FE/t |

## Cables

| Option | Range / default | Effect |
|---|---|---|
| `cables.baseCableTransferFePerTick` | 1–1000000 / 1024 | Base cable FE/t carried past |
| `cables.ironCableTransferFePerTick` | 1–1000000 / 2048 | Iron cable FE/t |
| `cables.goldCableTransferFePerTick` | 1–1000000 / 4096 | Golden cable FE/t |
| `cables.diamondCableTransferFePerTick` | 1–1000000 / 8192 | Diamond cable FE/t |

Each cable adds **2× its transfer rate** to its network's shared buffer, so cable
buffers follow these numbers automatically.

## Worldgen / retrogen

| Option | Default | Effect |
|---|---|---|
| `retroactiveGeneration` | `false` | Master switch for all retrogen |
| `retroactiveStoneGeneration` | `false` | Retrogen of Lava-Infused Stone veins |
| `retroactiveDeepslateGeneration` | `false` | Retrogen of Lava-Infused Deepslate veins |

See [World Generation & Retrogen](worldgen-and-retrogen.md#retroactive-generation) for
how retrogen behaves; the 25% material-vein replacement is not config-driven.

!!! note
    JEI's speed-adjusted fuel lists and FE description pages are computed when JEI
    loads; after changing speeds, the adjustment toggle or any FE option, run
    `/jei reload` to refresh them.
