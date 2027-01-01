package com.skylark193.lava_infused_redux.fe;

/**
 * The four Lava-Infused Battery tiers: a buffer (default 256,000 FE) that charges from
 * generators through cables and feeds adjacent machines, doubling capacity and transfer
 * speed per tier (256K/256, 512K/512, 1,024K/1024, 2,048K/2048 FE and FE/t). Both numbers
 * are per-tier config options.
 *
 * <p>Anti-looping: a battery only ever pushes FE to <em>non-cable, non-battery</em>
 * neighbours, and its per-face {@link EnergyIoMode} decides where it accepts. Two
 * batteries on the same cable network therefore cannot feed each other — cables deliver
 * energy <em>into</em> a battery's INPUT faces, but batteries never put energy back on
 * the wire. (See {@link BatteryBlockEntity#serverTick}.)</p>
 */
public enum BatteryTier {
    BASE("lava_battery", 256_000, 256),
    IRON("lava_battery_iron", 512_000, 512),
    GOLD("lava_battery_gold", 1_024_000, 1024),
    DIAMOND("lava_battery_diamond", 2_048_000, 2048);

    private final String blockName;
    private final int defaultCapacityFe;
    private final int defaultTransferFePerTick;

    BatteryTier(final String blockName, final int defaultCapacityFe,
                final int defaultTransferFePerTick) {
        this.blockName = blockName;
        this.defaultCapacityFe = defaultCapacityFe;
        this.defaultTransferFePerTick = defaultTransferFePerTick;
    }

    /** Registry name of this tier's block/item, e.g. {@code lava_battery_gold}. */
    public String blockName() {
        return blockName;
    }

    /** GUI-title key suffix: {@code battery}, {@code battery_iron}, ... */
    public String containerKey() {
        return blockName.replace("lava_", "");
    }

    /** Default FE buffer size, until the config overrides it. */
    public int defaultCapacityFe() {
        return defaultCapacityFe;
    }

    /** Default FE/t accepted into and pushed out of this tier. */
    public int defaultTransferFePerTick() {
        return defaultTransferFePerTick;
    }
}
