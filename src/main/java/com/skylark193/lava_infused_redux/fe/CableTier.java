package com.skylark193.lava_infused_redux.fe;

/**
 * The four Lava-Infused Energy Cable tiers: conductors that carry FE from generators to
 * whatever is connected, pooling a shared {@link CableNetwork} buffer of 2× their
 * transfer rate per cable. The base tier moves 1,024 FE/t and every tier upgrade doubles
 * it (1024/2048/4096/8192 FE/t) — a per-tier config option. Cables also cycle
 * {@link CableTransferMode}s (First Found / Round-Robin / Random Fill) with a
 * wrench right-click.
 */
public enum CableTier {
    BASE("lava_cable", 1024),
    IRON("lava_cable_iron", 2048),
    GOLD("lava_cable_gold", 4096),
    DIAMOND("lava_cable_diamond", 8192);

    private final String blockName;
    private final int defaultTransferFePerTick;

    CableTier(final String blockName, final int defaultTransferFePerTick) {
        this.blockName = blockName;
        this.defaultTransferFePerTick = defaultTransferFePerTick;
    }

    /** Registry name of this tier's block/item, e.g. {@code lava_cable_iron}. */
    public String blockName() {
        return blockName;
    }

    /** Default FE/t this tier can carry past in one insert, until the config overrides it. */
    public int defaultTransferFePerTick() {
        return defaultTransferFePerTick;
    }
}
