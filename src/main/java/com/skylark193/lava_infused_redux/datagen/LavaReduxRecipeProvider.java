package com.skylark193.lava_infused_redux.datagen;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.InfusingRecipe;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.RecipeUnlockAdvancementBuilder;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Recipes for everything the mod registers: the furnace/crusher ring crafts, smelting
 * recipes mirroring vanilla stone crafting (Lava-Infused Cobblestone -> Lava-Infused
 * Stone and Lava-Infused Cobbled Deepslate -> Lava-Infused Deepslate), and for each
 * Lava-Infused material the condense/expand pair (vanilla 3x3/shapeless copy), ore
 * smelting (mirroring vanilla experience values), and the crusher ore -> 3x item recipe.
 */
public final class LavaReduxRecipeProvider extends RecipeProvider {
    public LavaReduxRecipeProvider(final HolderLookup.Provider registries, final RecipeOutput output) {
        super(registries, output);
    }

    @Override
    protected void buildRecipes() {
        buildFurnaceRecipes();
        buildCrusherRecipes();
        buildInfuserRecipes();
        buildInfusingRecipes();
        buildMaterialRecipes();
        buildToolRecipes();
        buildGeneratorRecipes();
        buildBatteryRecipes();
        buildCableRecipes();
        buildWrenchRecipe();

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get()),
                        RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        LavaInfusedRedux.LAVA_INFUSED_STONE.get(), 0.1F, 200)
                .unlockedBy("has_lava_infused_cobblestone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get()))
                .save(this.output);

        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get()),
                        RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(), 0.1F, 200)
                .unlockedBy("has_lava_infused_cobbled_deepslate",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get()))
                .save(this.output);

        // Lava-Infused Stone -> Lava-Infused Smooth Stone, mirroring vanilla's smooth stone
        // smelt (0.1 XP, 200 ticks)
        SimpleCookingRecipeBuilder.smelting(
                        Ingredient.of(LavaInfusedRedux.LAVA_INFUSED_STONE.get()),
                        RecipeCategory.BUILDING_BLOCKS, CookingBookCategory.BLOCKS,
                        LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get(), 0.1F, 200)
                .unlockedBy("has_lava_infused_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_STONE.get()))
                .save(this.output);
    }

    /**
     * Per material, mirroring the vanilla counterparts: 9 items -> storage block
     * (shaped 3x3), storage block -> 9 items (shapeless), ore -> 1 item (smelting,
     * vanilla XP), and crushing: ore block -> 3 items — the ingot materials instead
     * crush into 3 of their Lava-Infused dust (see below).
     *
     * <p>Ingot materials additionally carry the raw-ore chain: raw -> ingot via
     * smelting/blasting (vanilla's raw->ingot values), and dust -> ingot via
     * smelting/blasting here — the runtime dust injection (DustRecipeJsons) sees these
     * loaded first and skips its own smelting duplicate. Raw -> 2 dust crushing comes
     * from that same census injection, like every other raw ore in the pack.</p>
     */
    private void buildMaterialRecipes() {
        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
            final Block ore = LavaInfusedRedux.oreBlockFor(material).get();
            final Block storage = LavaInfusedRedux.storageBlockFor(material).get();
            final Item item = LavaInfusedRedux.itemFor(material).get();
            final Item oreItem = LavaInfusedRedux.oreItemFor(material).get();

            ShapedRecipeBuilder.shaped(this.items, RecipeCategory.BUILDING_BLOCKS, storage)
                    .pattern("iii")
                    .pattern("iii")
                    .pattern("iii")
                    .define('i', item)
                    .unlockedBy("has_" + material.itemId(), this.has(item))
                    .save(this.output);

            // explicit ids: the result-item default would collide between the shapeless
            // unpack and the smelting recipe (both default to "<material item>")
            ShapelessRecipeBuilder.shapeless(this.items, RecipeCategory.BUILDING_BLOCKS, item, 9)
                    .requires(LavaInfusedRedux.storageItemFor(material).get())
                    .unlockedBy("has_" + material.storageId(), this.has(LavaInfusedRedux.storageItemFor(material).get()))
                    .save(this.output, recipeKey(material.itemId() + "_from_" + material.storageId()));

            SimpleCookingRecipeBuilder.smelting(
                            Ingredient.of(ore),
                            RecipeCategory.MISC, CookingBookCategory.MISC,
                            item, material.smeltExperience(), 200)
                    .unlockedBy("has_" + material.oreId(), this.has(oreItem))
                    .save(this.output, recipeKey(material.itemId() + "_from_smelting_" + material.oreId()));

            // crusher-only recipe: the ore block crushes into 3 items (more total yield
            // than smelting the same vein, at the cost of furnace XP); ingot materials
            // crush into 3 of their census dust instead, re-smelting to 3 ingots
            final Item crushOutput = material.rawId() != null
                    ? LavaInfusedRedux.lavaDustItem(material) : item;
            final ResourceKey<Recipe<?>> crushingId = recipeKey("crushing/" + material.oreId());
            final RecipeUnlockAdvancementBuilder unlock = new RecipeUnlockAdvancementBuilder();
            unlock.unlockedBy("has_" + material.oreId(), this.has(oreItem));
            this.output.accept(crushingId,
                    new CrushingRecipe(Ingredient.of(ore), new ItemStackTemplate(crushOutput, 3)),
                    unlock.build(this.output, crushingId, RecipeCategory.MISC));

            if (material.rawId() != null) {
                buildRawChainRecipes(material);
            }
        }
    }

    /**
     * Raw-ore chain for the ingot materials: raw -> ingot (vanilla's smelt time and XP,
     * blasting at vanilla's half time) and dust -> ingot (same values; the dust smelting
     * written here also keeps DustRecipeJsons' injected duplicate from appearing).
     * Dust cooking time follows the dust-system convention (200t smelt / 100t blast).
     */
    private void buildRawChainRecipes(final LavaInfusedMaterial material) {
        final Item ingot = LavaInfusedRedux.itemFor(material).get();
        final Item raw = LavaInfusedRedux.rawItemFor(material).get();
        final Item dust = LavaInfusedRedux.lavaDustItem(material);

        cook(Ingredient.of(raw), ingot, material.smeltExperience(), "smelting", 200,
                "has_" + material.rawId(), raw, material.itemId() + "_from_smelting_" + material.rawId());
        cook(Ingredient.of(raw), ingot, material.smeltExperience(), "blasting", 100,
                "has_" + material.rawId(), raw, material.itemId() + "_from_blasting_" + material.rawId());
        cook(Ingredient.of(dust), ingot, material.smeltExperience(), "smelting", 200,
                "has_dust_" + material.dustKey(), dust, material.itemId() + "_from_smelting_dust");
        cook(Ingredient.of(dust), ingot, material.smeltExperience(), "blasting", 100,
                "has_dust_" + material.dustKey(), dust, material.itemId() + "_from_blasting_dust");
    }

    private void cook(final Ingredient ingredient, final Item result, final float experience,
                      final String kind, final int time, final String unlockName,
                      final Item unlockItem, final String recipePath) {
        final SimpleCookingRecipeBuilder builder = "blasting".equals(kind)
                ? SimpleCookingRecipeBuilder.blasting(ingredient, RecipeCategory.MISC,
                        CookingBookCategory.MISC, result, experience, time)
                : SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.MISC,
                        CookingBookCategory.MISC, result, experience, time);
        builder.unlockedBy(unlockName, this.has(unlockItem))
                .save(this.output, recipeKey(recipePath));
    }

    /**
     * Furnace crafting: the base furnace is a ring of Lava-Infused Cobblestone and/or
     * Cobbled Deepslate (any mix) around an empty centre; each upgrade wraps the previous
     * tier's furnace in a ring of that tier's block.
     */
    private void buildFurnaceRecipes() {
        // base: 8 Lava-Infused cobbles in a ring
        Ingredient ring = Ingredient.of(
                LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get(),
                LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get());
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.LAVA_FURNACE.get())
                .pattern("ccc")
                .pattern("c c")
                .pattern("ccc")
                .define('c', ring)
                .unlockedBy("has_lava_infused_cobblestone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get()))
                .save(this.output);

        buildUpgrade(LavaFurnaceTier.IRON, Blocks.IRON_BLOCK);
        buildUpgrade(LavaFurnaceTier.GOLD, Blocks.GOLD_BLOCK);
        buildUpgrade(LavaFurnaceTier.DIAMOND, Blocks.DIAMOND_BLOCK);
    }

    /**
     * Crusher crafting: the base crusher is a ring of Lava-Infused Stone and/or
     * Deepslate (any mix) around an empty centre; each upgrade wraps the previous
     * tier's crusher in a ring of that tier's block — same shape language as the furnaces.
     */
    private void buildCrusherRecipes() {
        Ingredient stoneRing = Ingredient.of(
                LavaInfusedRedux.LAVA_INFUSED_STONE.get(),
                LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get());
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.LAVA_CRUSHER.get())
                .pattern("sss")
                .pattern("s s")
                .pattern("sss")
                .define('s', stoneRing)
                .unlockedBy("has_lava_infused_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_STONE.get()))
                .save(this.output);

        buildCrusherUpgrade(CrusherTier.IRON, Blocks.IRON_BLOCK);
        buildCrusherUpgrade(CrusherTier.GOLD, Blocks.GOLD_BLOCK);
        buildCrusherUpgrade(CrusherTier.DIAMOND, Blocks.DIAMOND_BLOCK);
    }

    private void buildCrusherUpgrade(final CrusherTier tier, final net.minecraft.world.level.block.Block tierBlock) {
        final CrusherTier previous = switch (tier) {
            case IRON -> CrusherTier.BASE;
            case GOLD -> CrusherTier.IRON;
            case DIAMOND -> CrusherTier.GOLD;
            default -> throw new IllegalArgumentException("no upgrade into " + tier);
        };
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.crusherBlockFor(tier).get())
                .pattern("ttt")
                .pattern("tct")
                .pattern("ttt")
                .define('t', tierBlock)
                .define('c', LavaInfusedRedux.crusherBlockFor(previous).get())
                .unlockedBy("has_crusher", this.has(LavaInfusedRedux.crusherBlockFor(previous).get()))
                .save(this.output);
    }

    /**
     * Infuser crafting: the base infuser is a ring of Lava-Infused Smooth Stone around a
     * Lava-Infused Redstone centre; each upgrade puts three Lava-Infused Redstone on the
     * top row, the previous tier's infuser in the centre, and wraps the rest in that tier's
     * Lava-Infused storage block. (The spec's "Lava-Infused Redstone Dust" maps to the
     * existing Lava-Infused Redstone item — this mod has no separate redstone dust.)
     */
    private void buildInfuserRecipes() {
        final Item lavaRedstone = LavaInfusedRedux.itemFor(LavaInfusedMaterial.REDSTONE).get();
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.LAVA_INFUSER.get())
                .pattern("sss")
                .pattern("srs")
                .pattern("sss")
                .define('s', LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get())
                .define('r', lavaRedstone)
                .unlockedBy("has_lava_infused_smooth_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get()))
                .save(this.output);

        buildInfuserUpgrade(LavaInfuserTier.IRON);
        buildInfuserUpgrade(LavaInfuserTier.GOLD);
        buildInfuserUpgrade(LavaInfuserTier.DIAMOND);
    }

    private void buildInfuserUpgrade(final LavaInfuserTier tier) {
        final LavaInfuserTier previous = switch (tier) {
            case IRON -> LavaInfuserTier.BASE;
            case GOLD -> LavaInfuserTier.IRON;
            case DIAMOND -> LavaInfuserTier.GOLD;
            default -> throw new IllegalArgumentException("no upgrade into " + tier);
        };
        final LavaInfusedMaterial material = switch (tier) {
            case IRON -> LavaInfusedMaterial.IRON;
            case GOLD -> LavaInfusedMaterial.GOLD;
            case DIAMOND -> LavaInfusedMaterial.DIAMOND;
            default -> throw new IllegalArgumentException("no storage block for " + tier);
        };
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.infuserBlockFor(tier).get())
                .pattern("rrr")
                .pattern("tct")
                .pattern("ttt")
                .define('r', LavaInfusedRedux.itemFor(LavaInfusedMaterial.REDSTONE).get())
                .define('t', LavaInfusedRedux.storageBlockFor(material).get())
                .define('c', LavaInfusedRedux.infuserBlockFor(previous).get())
                .unlockedBy("has_infuser", this.has(LavaInfusedRedux.infuserBlockFor(previous).get()))
                .save(this.output);
    }

    /**
     * The six infusing recipes: vanilla coal, redstone, lapis, diamond and the iron/gold
     * ingots become their Lava-Infused copies at {@code InfusingRecipe.DEFAULT_COOKING_TIME}
     * (800 ticks — the deliberate 2-items-per-coal pace) with no XP (the input is the
     * vanilla item; the value is the glowing copy, and the ore path already pays XP).
     */
    private void buildInfusingRecipes() {
        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
            final Item vanilla = material.vanillaItem();
            SimpleCookingRecipeBuilder.generic(
                            Ingredient.of(vanilla),
                            RecipeCategory.MISC, CookingBookCategory.MISC,
                            LavaInfusedRedux.itemFor(material).get(), 0.0F,
                            InfusingRecipe.DEFAULT_COOKING_TIME, InfusingRecipe::new)
                    .unlockedBy("has_" + net.minecraft.core.registries.BuiltInRegistries.ITEM
                                    .getKey(vanilla).getPath(),
                            this.has(vanilla))
                    .save(this.output, recipeKey("infusing/" + material.itemId()));
        }
    }

    /**
     * Lava-Infused tools: vanilla 26.1's exact patterns and stick key, with the tier's
     * Lava-Infused material items in the material slot (the same items the
     * {@code lava_infused_<tier>_tool_materials} repair tag carries). Built from concrete
     * items, not the tag: tags generated in the same datagen run are not resolvable inside
     * the run's lookup provider, and a two-item ingredient matches vanilla's shape for
     * stone tools (cobble or cobbled deepslate) just as well.
     */
    private void buildToolRecipes() {
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedToolTier tier
                : com.skylark193.lava_infused_redux.material.LavaInfusedToolTier.values()) {
            final var repairItems = LavaInfusedRedux.toolTierRepairItems(tier);
            final Ingredient material = Ingredient.of(repairItems.stream());
            final String unlockName = "has_" + net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .getKey(repairItems.get(0)).getPath();
            buildTool(tier, com.skylark193.lava_infused_redux.material.ToolKind.PICKAXE, material,
                    unlockName, new String[]{"XXX", " # ", " # "});
            buildTool(tier, com.skylark193.lava_infused_redux.material.ToolKind.SHOVEL, material,
                    unlockName, new String[]{"X", "#", "#"});
            buildTool(tier, com.skylark193.lava_infused_redux.material.ToolKind.AXE, material,
                    unlockName, new String[]{"XX", "X#", " #"});
            buildTool(tier, com.skylark193.lava_infused_redux.material.ToolKind.SWORD, material,
                    unlockName, new String[]{"X", "X", "#"});
            buildTool(tier, com.skylark193.lava_infused_redux.material.ToolKind.HOE, material,
                    unlockName, new String[]{"XX", " #", " #"});
        }
    }

    private void buildTool(final com.skylark193.lava_infused_redux.material.LavaInfusedToolTier tier,
                           final com.skylark193.lava_infused_redux.material.ToolKind kind,
                           final Ingredient material, final String unlockName, final String[] pattern) {
        var builder = ShapedRecipeBuilder.shaped(this.items, RecipeCategory.TOOLS,
                        LavaInfusedRedux.toolItemFor(tier, kind).get())
                .define('X', material)
                .define('#', net.minecraft.world.item.Items.STICK);
        for (final String row : pattern) {
            builder = builder.pattern(row);
        }
        builder.unlockedBy(unlockName, this.has(LavaInfusedRedux.toolTierRepairItems(tier).get(0)))
                .save(this.output);
    }

    /** Vanilla block a tier is named for (upgrade rings/columns). */
    private static Block tierBlock(final String tier) {
        return switch (tier) {
            case "IRON" -> Blocks.IRON_BLOCK;
            case "GOLD" -> Blocks.GOLD_BLOCK;
            default -> Blocks.DIAMOND_BLOCK;
        };
    }

    /**
     * Generator crafting: the base generator is a ring of Lava-Infused Smooth Stone around
     * a Lava-Infused Coal — the fuel it burns sits at its heart. Each upgrade wraps the
     * previous tier's generator in a ring of the vanilla block the tier is named for, the
     * same shape language as the furnace/crusher upgrades.
     */
    private void buildGeneratorRecipes() {
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS,
                        LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE).get())
                .pattern("sss")
                .pattern("scs")
                .pattern("sss")
                .define('s', LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get())
                .define('c', LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get())
                .unlockedBy("has_lava_infused_smooth_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get()))
                .save(this.output);

        for (final GeneratorTier tier : GeneratorTier.values()) {
            final GeneratorTier previous = previousTier(tier.name(),
                    GeneratorTier.BASE, GeneratorTier.IRON, GeneratorTier.GOLD);
            if (previous != null) {
                ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS,
                                LavaInfusedRedux.generatorBlockFor(tier).get())
                        .pattern("ttt")
                        .pattern("tgt")
                        .pattern("ttt")
                        .define('t', tierBlock(tier.name()))
                        .define('g', LavaInfusedRedux.generatorBlockFor(previous).get())
                        .unlockedBy("has_generator",
                                this.has(LavaInfusedRedux.generatorBlockFor(previous).get()))
                        .save(this.output);
            }
        }
    }

    /**
     * Battery crafting: the base battery is a ring of Lava-Infused Smooth Stone around a
     * Lava-Infused Redstone — the stored charge at its core; upgrades mirror the
     * generator upgrades.
     */
    private void buildBatteryRecipes() {
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS,
                        LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE).get())
                .pattern("sss")
                .pattern("srs")
                .pattern("sss")
                .define('s', LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get())
                .define('r', LavaInfusedRedux.itemFor(LavaInfusedMaterial.REDSTONE).get())
                .unlockedBy("has_lava_infused_smooth_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get()))
                .save(this.output);

        for (final BatteryTier tier : BatteryTier.values()) {
            final BatteryTier previous = previousTier(tier.name(),
                    BatteryTier.BASE, BatteryTier.IRON, BatteryTier.GOLD);
            if (previous != null) {
                ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS,
                                LavaInfusedRedux.batteryBlockFor(tier).get())
                        .pattern("ttt")
                        .pattern("tbt")
                        .pattern("ttt")
                        .define('t', tierBlock(tier.name()))
                        .define('b', LavaInfusedRedux.batteryBlockFor(previous).get())
                        .unlockedBy("has_battery",
                                this.has(LavaInfusedRedux.batteryBlockFor(previous).get()))
                        .save(this.output);
            }
        }
    }

    /**
     * Cable crafting: a row of Lava-Infused Smooth Stone, Lava-Infused Redstone and more
     * smooth stone yields a bundle of six base cables; each tier upgrade stacks the tier's
     * vanilla block over the previous cable and yields four (upgrading rewires, it does not
     * multiply — the 4 keeps the material cost honest).
     */
    private void buildCableRecipes() {
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS,
                        LavaInfusedRedux.cableBlockFor(CableTier.BASE).get(), 6)
                .pattern("srs")
                .define('s', LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get())
                .define('r', LavaInfusedRedux.itemFor(LavaInfusedMaterial.REDSTONE).get())
                .unlockedBy("has_lava_infused_smooth_stone",
                        this.has(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get()))
                .save(this.output);

        for (final CableTier tier : CableTier.values()) {
            final CableTier previous = previousTier(tier.name(),
                    CableTier.BASE, CableTier.IRON, CableTier.GOLD);
            if (previous != null) {
                ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS,
                                LavaInfusedRedux.cableBlockFor(tier).get(), 4)
                        .pattern("t")
                        .pattern("c")
                        .define('t', tierBlock(tier.name()))
                        .define('c', LavaInfusedRedux.cableBlockFor(previous).get())
                        .unlockedBy("has_cable",
                                this.has(LavaInfusedRedux.cableBlockFor(previous).get()))
                        .save(this.output);
            }
        }
    }

    /**
     * Wrench crafting: Lava-Infused Iron Ingots laid out in a Y — two open jaws on top,
     * the shaft below — mirroring the wrench's own silhouette. Iron, not the tool ladder:
     * this is the FE service tool, built from the same ingots its machines are made of.
     */
    private void buildWrenchRecipe() {
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.TOOLS, LavaInfusedRedux.LAVA_WRENCH.get())
                .pattern("i i")
                .pattern(" i ")
                .pattern(" i ")
                .define('i', LavaInfusedRedux.itemFor(LavaInfusedMaterial.IRON).get())
                .unlockedBy("has_lava_infused_iron_ingot",
                        this.has(LavaInfusedRedux.itemFor(LavaInfusedMaterial.IRON).get()))
                .save(this.output);
    }

    /** The tier a non-base tier upgrades from; null for the base tier. */
    private static <T extends Enum<T>> T previousTier(final String tierName,
                                                      final T base, final T iron, final T gold) {
        return switch (tierName) {
            case "IRON" -> base;
            case "GOLD" -> iron;
            case "DIAMOND" -> gold;
            default -> null;
        };
    }

    /** Recipe registry key in this mod's namespace. */
    private static ResourceKey<Recipe<?>> recipeKey(final String path) {
        return ResourceKey.create(Registries.RECIPE, LavaInfusedRedux.id(path));
    }

    private void buildUpgrade(final LavaFurnaceTier tier, final net.minecraft.world.level.block.Block tierBlock) {
        final LavaFurnaceTier previous = switch (tier) {
            case IRON -> LavaFurnaceTier.BASE;
            case GOLD -> LavaFurnaceTier.IRON;
            case DIAMOND -> LavaFurnaceTier.GOLD;
            default -> throw new IllegalArgumentException("no upgrade into " + tier);
        };
        ShapedRecipeBuilder.shaped(this.items, RecipeCategory.DECORATIONS, LavaInfusedRedux.blockFor(tier).get())
                .pattern("ttt")
                .pattern("tft")
                .pattern("ttt")
                .define('t', tierBlock)
                .define('f', LavaInfusedRedux.blockFor(previous).get())
                .unlockedBy("has_furnace", this.has(LavaInfusedRedux.blockFor(previous).get()))
                .save(this.output);
    }
}
