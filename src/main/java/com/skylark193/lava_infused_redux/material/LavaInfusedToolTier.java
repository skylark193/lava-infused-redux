package com.skylark193.lava_infused_redux.material;

import java.util.Locale;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;

/**
 * The four Lava-Infused tool tiers (stone/iron/gold/diamond), each derived from its
 * vanilla {@link ToolMaterial} with a fixed stat delta:
 * <ul>
 *   <li>same mining level — the vanilla counterpart's incorrect-for-drops tag is reused
 *       verbatim, so blocks the vanilla tier may (not) harvest stay identical;</li>
 *   <li>+50% durability (rounded) and +25% mining speed;</li>
 *   <li>gold-tool enchantability (22) for every tier;</li>
 *   <li>attack damage bonus, repair items and the repair tag are ours (the Lava-Infused
 *       crafting material), keeping our tools repairable only with our materials.</li>
 * </ul>
 * The per-tier axe/hoe attack-damage/speed baselines are copied from the vanilla tools
 * of the counterpart material (see {@code Items}); sword/shovel/pickaxe baselines are the
 * same for every tier and live in {@code ToolKind}.
 */
public enum LavaInfusedToolTier {
    STONE(ToolMaterial.STONE, "Stone", 7.0F, -3.2F, -1.0F, -2.0F),
    IRON(ToolMaterial.IRON, "Iron", 6.0F, -3.1F, -2.0F, -1.0F),
    GOLD(ToolMaterial.GOLD, "Golden", 6.0F, -3.0F, 0.0F, -3.0F),
    DIAMOND(ToolMaterial.DIAMOND, "Diamond", 5.0F, -3.0F, -3.0F, 0.0F);

    /** All Lava-Infused tools enchant like gold tools (vanilla gold enchantability). */
    public static final int GOLD_ENCHANTABILITY = 22;
    public static final float DURABILITY_MULTIPLIER = 1.5F;
    public static final float SPEED_MULTIPLIER = 1.25F;

    private final ToolMaterial vanilla;
    private final String displayName;
    private final float axeDamageBaseline;
    private final float axeSpeedBaseline;
    private final float hoeDamageBaseline;
    private final float hoeSpeedBaseline;
    private final ToolMaterial material;

    LavaInfusedToolTier(final ToolMaterial vanilla, final String displayName,
                        final float axeDamageBaseline, final float axeSpeedBaseline,
                        final float hoeDamageBaseline, final float hoeSpeedBaseline) {
        this.vanilla = vanilla;
        this.displayName = displayName;
        this.axeDamageBaseline = axeDamageBaseline;
        this.axeSpeedBaseline = axeSpeedBaseline;
        this.hoeDamageBaseline = hoeDamageBaseline;
        this.hoeSpeedBaseline = hoeSpeedBaseline;
        this.material = new ToolMaterial(
                vanilla.incorrectBlocksForDrops(),
                Math.round(vanilla.durability() * DURABILITY_MULTIPLIER),
                vanilla.speed() * SPEED_MULTIPLIER,
                vanilla.attackDamageBonus(),
                GOLD_ENCHANTABILITY,
                repairTag());
    }

    /** The derived 26.1 tool material carrying the +50%/+25%/gold-enchant deltas. */
    public ToolMaterial material() {
        return material;
    }

    /** Vanilla counterpart's durability, for tests/docs that assert the delta. */
    public int vanillaDurability() {
        return vanilla.durability();
    }

    public String displayName() {
        return displayName;
    }

    public float axeDamageBaseline() {
        return axeDamageBaseline;
    }

    public float axeSpeedBaseline() {
        return axeSpeedBaseline;
    }

    public float hoeDamageBaseline() {
        return hoeDamageBaseline;
    }

    public float hoeSpeedBaseline() {
        return hoeSpeedBaseline;
    }

    /** Registry path fragment, e.g. {@code lava_infused_iron_pickaxe}. */
    public String idPath(final String toolPath) {
        return "lava_infused_" + name().toLowerCase(Locale.ROOT) + "_" + toolPath;
    }

    /**
     * Item tag of this tier's repair/crafting materials (our Lava-Infused material items),
     * filled by {@code LavaReduxItemTags}. Safe to build here: it only uses the compile-time
     * {@code MODID} constant, so there is no class-initialisation cycle with the mod class.
     */
    public TagKey<Item> repairTag() {
        return TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID,
                        "lava_infused_" + name().toLowerCase(Locale.ROOT) + "_tool_materials"));
    }
}
