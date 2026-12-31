package com.skylark193.lava_infused_redux.crusher;

/**
 * The four Lava-Infused Crusher tiers. Tier bonuses (speed ladder) mirror
 * {@link com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier}: the base runs at the
 * same default speed as the base furnace and each upgrade adds +25 percentage points.
 */
public enum CrusherTier {
    BASE("lava_crusher", 150),
    IRON("lava_crusher_iron", 175),
    GOLD("lava_crusher_gold", 200),
    DIAMOND("lava_crusher_diamond", 225);

    private final String blockName;
    private final int defaultSpeedPercent;

    CrusherTier(final String blockName, final int defaultSpeedPercent) {
        this.blockName = blockName;
        this.defaultSpeedPercent = defaultSpeedPercent;
    }

    /** Registry/asset name of this tier's block (and its block item). */
    public String blockName() {
        return blockName;
    }

    /** GUI-title key suffix: {@code crusher}, {@code crusher_iron}, ... */
    public String containerKey() {
        return blockName.replace("lava_", "");
    }

    /** Default smelting-equivalent crushing speed, as a percentage of the base rate. */
    public int defaultSpeedPercent() {
        return defaultSpeedPercent;
    }
}
