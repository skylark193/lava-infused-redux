package com.skylark193.lava_infused_redux.infuser;

/**
 * The four Lava-Infuser tiers. Unlike furnaces and crushers, infusers process only the
 * mod's {@code lava_infused_redux:infusing} recipes (vanilla material in, Lava-Infused
 * copy out) at a deliberately slow pace: the base tier takes
 * {@link InfusingRecipe#DEFAULT_COOKING_TIME} ticks per item, so one coal powers only
 * two infusions where a vanilla furnace smelts eight. Each tier adds +25 percentage
 * points of speed (defaults 100/125/150/175%, configurable 100-400% like every other
 * machine speed).
 */
public enum LavaInfuserTier {
    BASE("lava_infuser", 100),
    IRON("lava_infuser_iron", 125),
    GOLD("lava_infuser_gold", 150),
    DIAMOND("lava_infuser_diamond", 175);

    private final String blockName;
    private final int defaultSpeedPercent;

    LavaInfuserTier(final String blockName, final int defaultSpeedPercent) {
        this.blockName = blockName;
        this.defaultSpeedPercent = defaultSpeedPercent;
    }

    /** Registry name of this tier's block/item, e.g. {@code lava_infuser_iron}. */
    public String blockName() {
        return blockName;
    }

    /** GUI-title key suffix: {@code infuser}, {@code infuser_iron}, ... */
    public String containerKey() {
        return blockName.replace("lava_infuser", "infuser");
    }

    /** Default infusing speed used until the config overrides it. */
    public int defaultSpeedPercent() {
        return defaultSpeedPercent;
    }
}
