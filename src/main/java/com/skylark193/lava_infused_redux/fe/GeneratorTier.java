package com.skylark193.lava_infused_redux.fe;

/**
 * The four Lava-Infused Generator tiers. Generators burn any furnace fuel and convert it
 * to Forge Energy: the base tier produces {@code 128 FE/t} and every tier upgrade doubles
 * the generation rate (128/256/512/1024 FE/t) while fuel burn time stays the same — a
 * better fuel-to-FE flow, not more FE per fuel. Each tier also doubles its transfer speed
 * (256/512/1024/2048 FE/t, always 2x its generation rate so the output buffer never
 * bottlenecks production). All six numbers are per-tier config options.
 */
public enum GeneratorTier {
    BASE("lava_generator", 128, 256),
    IRON("lava_generator_iron", 256, 512),
    GOLD("lava_generator_gold", 512, 1024),
    DIAMOND("lava_generator_diamond", 1024, 2048);

    private final String blockName;
    private final int defaultGenerationFePerTick;
    private final int defaultTransferFePerTick;

    GeneratorTier(final String blockName, final int defaultGenerationFePerTick,
                  final int defaultTransferFePerTick) {
        this.blockName = blockName;
        this.defaultGenerationFePerTick = defaultGenerationFePerTick;
        this.defaultTransferFePerTick = defaultTransferFePerTick;
    }

    /** Registry name of this tier's block/item, e.g. {@code lava_generator_iron}. */
    public String blockName() {
        return blockName;
    }

    /** GUI-title key suffix: {@code generator}, {@code generator_iron}, ... */
    public String containerKey() {
        return blockName.replace("lava_", "");
    }

    /** Default FE/t produced while burning fuel, until the config overrides it. */
    public int defaultGenerationFePerTick() {
        return defaultGenerationFePerTick;
    }

    /** Default FE/t this tier can move out of (and into) its machine per tick. */
    public int defaultTransferFePerTick() {
        return defaultTransferFePerTick;
    }
}
