# Configuration Reference

Common config: **`config/lava_infused_redux-common.toml`**. Furnace, crusher, infuser
and all Forge Energy options apply **live** — no restart needed — and the GUIs, Jade
tooltips and JEI pages always show the server's current values (FE pages refresh with
`/jei reload`).

## Machine speeds

| Option | Range / default | Effect |
|---|---|---|
| `baseFurnaceSpeedPercent` | 100–400 / 150 | Base furnace smelting speed |
| `ironFurnaceSpeedPercent` | 100–400 / 175 | Iron furnace speed |
| `goldFurnaceSpeedPercent` | 100–400 / 200 | Golden furnace speed |
| `diamondFurnaceSpeedPercent` | 100–400 / 225 | Diamond furnace speed |
| `adjustFurnaceFuelToSpeed` | `true` | Divide burn time by the speed factor so items-per-fuel stays constant |
| `baseCrusherSpeedPercent` | 100–400 / 150 | Base crusher crushing speed |
| `ironCrusherSpeedPercent` | 100–400 / 175 | Iron crusher speed |
| `goldCrusherSpeedPercent` | 100–400 / 200 | Golden crusher speed |
| `diamondCrusherSpeedPercent` | 100–400 / 225 | Diamond crusher speed |
| `adjustCrusherFuelToSpeed` | `true` | Divide crusher burn time by the speed factor so items-per-fuel stays constant |
| `baseInfuserSpeedPercent` | 100–400 / 100 | Base infuser infusing speed (100% = 800 ticks per item) |
| `ironInfuserSpeedPercent` | 100–400 / 125 | Iron infuser speed |
| `goldInfuserSpeedPercent` | 100–400 / 150 | Golden infuser speed |
| `diamondInfuserSpeedPercent` | 100–400 / 175 | Diamond infuser speed |
| `adjustInfuserFuelToSpeed` | `true` | Divide infuser burn time by the speed factor so every tier infuses the same 2 items per coal |

## Generators

| Option | Range / default | Effect |
|---|---|---|
| `baseGeneratorFePerTick` | 1–100000 / 128 | Base generator FE produced per tick while burning |
| `ironGeneratorFePerTick` | 1–100000 / 256 | Iron generator FE/t |
| `goldGeneratorFePerTick` | 1–100000 / 512 | Golden generator FE/t |
| `diamondGeneratorFePerTick` | 1–100000 / 1024 | Diamond generator FE/t |
| `baseGeneratorTransferFePerTick` | 1–100000 / 256 | Base generator FE/t pushed across its faces (generators never accept) |
| `ironGeneratorTransferFePerTick` | 1–100000 / 512 | Iron generator transfer FE/t |
| `goldGeneratorTransferFePerTick` | 1–100000 / 1024 | Golden generator transfer FE/t |
| `diamondGeneratorTransferFePerTick` | 1–100000 / 2048 | Diamond generator transfer FE/t |
| `baseGeneratorCoalBonusPercent` | 0–1000 / 50 | Lava-Infused Coal output + burn-time bonus in the base generator |
| `ironGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Iron generator |
| `goldGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Golden generator |
| `diamondGeneratorCoalBonusPercent` | 0–1000 / 50 | …in the Diamond generator |

Generator **buffers** are always 10× the larger of that tier's generation and transfer —
they follow these numbers, no separate option.

## Batteries

| Option | Range / default | Effect |
|---|---|---|
| `baseBatteryCapacityFe` | 1000–100000000 / 256000 | Base battery FE capacity (shrinking it keeps any leftover charge) |
| `ironBatteryCapacityFe` | 1000–100000000 / 512000 | Iron battery capacity |
| `goldBatteryCapacityFe` | 1000–100000000 / 1024000 | Golden battery capacity |
| `diamondBatteryCapacityFe` | 1000–100000000 / 2048000 | Diamond battery capacity |
| `baseBatteryTransferFePerTick` | 1–1000000 / 256 | Base battery FE/t accepted and pushed |
| `ironBatteryTransferFePerTick` | 1–1000000 / 512 | Iron battery transfer FE/t |
| `goldBatteryTransferFePerTick` | 1–1000000 / 1024 | Golden battery transfer FE/t |
| `diamondBatteryTransferFePerTick` | 1–1000000 / 2048 | Diamond battery transfer FE/t |

## Cables

| Option | Range / default | Effect |
|---|---|---|
| `baseCableTransferFePerTick` | 1–1000000 / 1024 | Base cable FE/t carried past |
| `ironCableTransferFePerTick` | 1–1000000 / 2048 | Iron cable FE/t |
| `goldCableTransferFePerTick` | 1–1000000 / 4096 | Golden cable FE/t |
| `diamondCableTransferFePerTick` | 1–1000000 / 8192 | Diamond cable FE/t |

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
