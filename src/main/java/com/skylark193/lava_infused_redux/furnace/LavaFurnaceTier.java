package com.skylark193.lava_infused_redux.furnace;

/**
 * The four Lava-Infused furnace tiers. Each tier shares the vanilla furnace's smelting
 * recipe type but smelts at its own configurable speed (default 150/175/200/225%,
 * adjustable 100-400% in the common config).
 */
public enum LavaFurnaceTier {
    BASE("lava_infused_furnace", 150),
    IRON("lava_infused_furnace_iron", 175),
    GOLD("lava_infused_furnace_gold", 200),
    DIAMOND("lava_infused_furnace_diamond", 225);

    private final String blockName;
    private final int defaultSpeedPercent;

    LavaFurnaceTier(final String blockName, final int defaultSpeedPercent) {
        this.blockName = blockName;
        this.defaultSpeedPercent = defaultSpeedPercent;
    }

    /** Registry name of this tier's block/item, e.g. {@code lava_infused_furnace_iron}. */
    public String blockName() {
        return blockName;
    }

    /** GUI-title key suffix: {@code furnace}, {@code furnace_iron}, ... */
    public String containerKey() {
        return blockName.replace("lava_infused_", "");
    }

    /** Default smelting speed used until the config overrides it. */
    public int defaultSpeedPercent() {
        return defaultSpeedPercent;
    }
}
