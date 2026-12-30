package com.skylark193.lava_infused_redux.worldgen;

import java.util.List;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import net.minecraft.world.level.levelgen.placement.BiomeFilter;
import net.minecraft.world.level.levelgen.placement.CountPlacement;
import net.minecraft.world.level.levelgen.placement.HeightRangePlacement;
import net.minecraft.world.level.levelgen.placement.InSquarePlacement;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.util.valueproviders.UniformInt;

/**
 * Single source of truth for the Lava-Infused ore world generation.
 *
 * The same configured/placed features are used by chunk generation (registered as datapack
 * objects during datagen, applied over the world via the biome modifier JSON under
 * data/lava_infused_redux/neoforge/biome_modifier/) and by the retroactive generation pass
 * in {@link RetrogenHandler}. Ore targets use exact block matches, so Lava-Infused Stone only
 * ever replaces plain Stone and Lava-Infused Deepslate only ever replaces plain Deepslate.
 */
public final class LavaVeinWorldgen {
    // Vanilla ore feature (codec-driven, "minecraft:ore")
    public static final Identifier ORE_FEATURE_ID = Identifier.withDefaultNamespace("ore");

    // Distribution tuned to feel like the granite/diorite/andesite/tuff veins, per chunk.
    public static final int STONE_VEINS_PER_CHUNK = 4;
    public static final int STONE_Y_MIN = -60;
    public static final int STONE_Y_MAX = 72;
    public static final int STONE_VEIN_SIZE = 24;

    public static final int DEEPSLATE_VEINS_PER_CHUNK = 3;
    public static final int DEEPSLATE_Y_MIN = -59;
    public static final int DEEPSLATE_Y_MAX = 8;
    public static final int DEEPSLATE_VEIN_SIZE = 22;

    public static final ResourceKey<ConfiguredFeature<?, ?>> CF_STONE =
            key(Registries.CONFIGURED_FEATURE, "ore_lava_infused_stone");
    public static final ResourceKey<ConfiguredFeature<?, ?>> CF_DEEPSLATE =
            key(Registries.CONFIGURED_FEATURE, "ore_lava_infused_deepslate");
    public static final ResourceKey<PlacedFeature> PF_STONE =
            key(Registries.PLACED_FEATURE, "ore_lava_infused_stone");
    public static final ResourceKey<PlacedFeature> PF_DEEPSLATE =
            key(Registries.PLACED_FEATURE, "ore_lava_infused_deepslate");

    private LavaVeinWorldgen() {}

    private static <T> ResourceKey<T> key(ResourceKey<net.minecraft.core.Registry<T>> registry, String name) {
        return ResourceKey.create(registry, Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, name));
    }

    public static OreConfiguration stoneOreConfig() {
        return new OreConfiguration(List.of(OreConfiguration.target(
                new BlockMatchTest(Blocks.STONE),
                LavaInfusedRedux.LAVA_INFUSED_STONE.get().defaultBlockState())), STONE_VEIN_SIZE);
    }

    public static OreConfiguration deepslateOreConfig() {
        return new OreConfiguration(List.of(OreConfiguration.target(
                new BlockMatchTest(Blocks.DEEPSLATE),
                LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get().defaultBlockState())), DEEPSLATE_VEIN_SIZE);
    }

    @SuppressWarnings("unchecked")
    public static Feature<OreConfiguration> oreFeature() {
        return (Feature<OreConfiguration>) BuiltInRegistries.FEATURE.getValue(ORE_FEATURE_ID);
    }

    // ---- Datapack registry bootstraps (run by datagen via createDatapackRegistryObjects) ----

    public static void bootstrapConfigured(BootstrapContext<ConfiguredFeature<?, ?>> context) {
        Feature<OreConfiguration> ore = oreFeature();
        context.register(CF_STONE, new ConfiguredFeature<>(ore, stoneOreConfig()));
        context.register(CF_DEEPSLATE, new ConfiguredFeature<>(ore, deepslateOreConfig()));
    }

    public static void bootstrapPlaced(BootstrapContext<PlacedFeature> context) {
        var configuredFeatures = context.lookup(Registries.CONFIGURED_FEATURE);
        context.register(PF_STONE, new PlacedFeature(configuredFeatures.getOrThrow(CF_STONE), List.of(
                CountPlacement.of(UniformInt.of(STONE_VEINS_PER_CHUNK, STONE_VEINS_PER_CHUNK)),
                InSquarePlacement.spread(),
                HeightRangePlacement.of(UniformHeight.of(
                        VerticalAnchor.absolute(STONE_Y_MIN), VerticalAnchor.absolute(STONE_Y_MAX))),
                BiomeFilter.biome())));
        context.register(PF_DEEPSLATE, new PlacedFeature(configuredFeatures.getOrThrow(CF_DEEPSLATE), List.of(
                CountPlacement.of(UniformInt.of(DEEPSLATE_VEINS_PER_CHUNK, DEEPSLATE_VEINS_PER_CHUNK)),
                InSquarePlacement.spread(),
                HeightRangePlacement.of(UniformHeight.of(
                        VerticalAnchor.absolute(DEEPSLATE_Y_MIN), VerticalAnchor.absolute(DEEPSLATE_Y_MAX))),
                BiomeFilter.biome())));
    }
}
