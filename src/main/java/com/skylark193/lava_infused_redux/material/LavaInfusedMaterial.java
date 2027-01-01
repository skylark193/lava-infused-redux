package com.skylark193.lava_infused_redux.material;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * The six Lava-Infused materials that get the full treatment: an ore (veined, glowing),
 * a material item (Lava-Infused Coal/Redstone/Lapis Lazuli/Diamond/Iron Ingot/Gold Ingot),
 * and a storage block — each a copy of its vanilla counterpart with our animated lava-vein
 * texture on top. Registration lives in {@code LavaInfusedRedux}; worldgen vein
 * replacement in {@code OreVeinReplacement}; recipes/loot/tags in the datagen providers.
 *
 * <p>Vanilla counterparts are referenced exactly so copies (hardness, sounds, tool
 * behaviour) and mirrored values (smelt experience, drop counts) stay honest.</p>
 */
public enum LavaInfusedMaterial {
    COAL("lava_infused_coal_ore", "lava_infused_coal", "lava_infused_block_of_coal",
            "Coal", Blocks.COAL_ORE, Blocks.COAL_BLOCK, Items.COAL, 0.1F),
    REDSTONE("lava_infused_redstone_ore", "lava_infused_redstone", "lava_infused_block_of_redstone",
            "Redstone", Blocks.REDSTONE_ORE, Blocks.REDSTONE_BLOCK, Items.REDSTONE, 0.3F),
    LAPIS("lava_infused_lapis_ore", "lava_infused_lapis_lazuli", "lava_infused_block_of_lapis",
            "Lapis Lazuli", Blocks.LAPIS_ORE, Blocks.LAPIS_BLOCK, Items.LAPIS_LAZULI, 0.2F),
    DIAMOND("lava_infused_diamond_ore", "lava_infused_diamond", "lava_infused_block_of_diamond",
            "Diamond", Blocks.DIAMOND_ORE, Blocks.DIAMOND_BLOCK, Items.DIAMOND, 1.0F),
    // ingot materials: smelt experience mirrors the vanilla raw->ingot furnace smelts the
    // single-step ore->ingot recipe replaces. They also get the raw-ore item (veined copy
    // of vanilla raw iron/gold; the ores drop it like vanilla, and the dust census picks
    // it up as material "lava_infused_iron"/"lava_infused_gold", which drives the
    // raw->dust crushing and the dust->ingot smelting/blasting)
    IRON("lava_infused_iron_ore", "lava_infused_iron_ingot", "lava_infused_block_of_iron",
            "Iron", Blocks.IRON_ORE, Blocks.IRON_BLOCK, Items.IRON_INGOT, 0.7F,
            "raw_lava_infused_iron"),
    GOLD("lava_infused_gold_ore", "lava_infused_gold_ingot", "lava_infused_block_of_gold",
            "Gold", Blocks.GOLD_ORE, Blocks.GOLD_BLOCK, Items.GOLD_INGOT, 1.0F,
            "raw_lava_infused_gold");

    private final String oreId;
    private final String itemId;
    private final String storageId;
    private final String displayName;
    private final Block vanillaOre;
    private final Block vanillaStorage;
    private final Item vanillaItem;
    private final float smeltExperience;
    private final String rawId;

    LavaInfusedMaterial(final String oreId, final String itemId, final String storageId,
                        final String displayName,
                        final Block vanillaOre, final Block vanillaStorage,
                        final Item vanillaItem, final float smeltExperience) {
        this(oreId, itemId, storageId, displayName, vanillaOre, vanillaStorage, vanillaItem,
                smeltExperience, null);
    }

    LavaInfusedMaterial(final String oreId, final String itemId, final String storageId,
                        final String displayName,
                        final Block vanillaOre, final Block vanillaStorage,
                        final Item vanillaItem, final float smeltExperience,
                        final String rawId) {
        this.oreId = oreId;
        this.itemId = itemId;
        this.storageId = storageId;
        this.displayName = displayName;
        this.vanillaOre = vanillaOre;
        this.vanillaStorage = vanillaStorage;
        this.vanillaItem = vanillaItem;
        this.smeltExperience = smeltExperience;
        this.rawId = rawId;
    }

    /** Registry path of our ore block (and its block item). */
    public String oreId() {
        return oreId;
    }

    /** Registry path of our material item (Lava-Infused Coal etc.). */
    public String itemId() {
        return itemId;
    }

    /** Registry path of our storage block (and its block item). */
    public String storageId() {
        return storageId;
    }

    /** Material name used in display names ("Coal" -> "Lava-Infused Coal"). */
    public String displayName() {
        return displayName;
    }

    /**
     * Display name of the material item, mirroring the vanilla item's own name
     * ("Iron" -> "Iron Ingot" for the ingot materials, plain otherwise).
     */
    public String itemName() {
        return switch (this) {
            case IRON, GOLD -> displayName + " Ingot";
            default -> displayName;
        };
    }

    public Block vanillaOre() {
        return vanillaOre;
    }

    public Block vanillaStorage() {
        return vanillaStorage;
    }

    public Item vanillaItem() {
        return vanillaItem;
    }

    /** Experience of the vanilla ore->material smelting recipe we mirror. */
    public float smeltExperience() {
        return smeltExperience;
    }

    /**
     * Raw-ore item id for the ingot materials ({@code raw_lava_infused_iron}), else null.
     * The {@code raw_} prefix is what the dust census keys on, so the matching
     * {@code dust_<key>} item and the raw->dust crushing recipe come along automatically.
     */
    public String rawId() {
        return rawId;
    }

    /**
     * Census/dust material key of our raw ore (the raw id without its {@code raw_} prefix,
     * e.g. {@code lava_infused_iron} for the census dust {@code dust_lava_infused_iron}
     * and the ingot fallback {@code <key>_ingot}), else null.
     */
    public String dustKey() {
        return rawId == null ? null : rawId.substring("raw_".length());
    }

    /** Map a vanilla worldgen feature path (e.g. {@code ore_coal_upper}) to its material. */
    public static LavaInfusedMaterial fromVanillaFeaturePath(final String path) {
        for (final LavaInfusedMaterial material : values()) {
            if (path.contains(material.name().toLowerCase(java.util.Locale.ROOT))) {
                return material;
            }
        }
        return null;
    }
}
