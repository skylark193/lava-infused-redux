package com.skylark193.lava_infused_redux.worldgen;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.BootstrapContext;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.WeightedPlacedFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomFeatureConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/**
 * 25% Lava-Infused replacement of the vanilla ore veins for our six materials.
 *
 * <p>No standalone vein generation: every vanilla ore placed feature (e.g.
 * {@code minecraft:ore_coal_upper}) is removed from overworld biomes by a biome modifier
 * and replaced by a same-placement feature of ours whose configured feature is a vanilla
 * {@code minecraft:random_selector}: on every vein placement attempt it rolls once —
 * with {@value #REPLACE_CHANCE} it places our Lava-Infused ore vein (identical targets,
 * size and discard settings), otherwise the vanilla vein. Same origin, same random
 * stream, so the vanilla distribution is preserved exactly; only the block swaps.</p>
 *
 * <p>The plumbing per vanilla configured feature (mirrored from the vanilla registries at
 * datagen time — no hardcoded vanilla values):</p>
 * <ul>
 *   <li>{@code <cf>_lava}: our {@code minecraft:ore} configured feature, same
 *       RuleTests/size/discard, our ore block as every target state;</li>
 *   <li>{@code <cf>_random}: the random_selector tying the two together, with the two
 *       identity vein steps (empty placement lists — the caller's placement applies)
 *       written INLINE inside its config: a {@code random_selector} config holding placed
 *       features from the same datagen run would otherwise form a configured-feature ⇄
 *       placed-feature bootstrap cycle that {@code RegistrySetBuilder} cannot resolve;</li>
 *   <li>one replacement placed feature per vanilla placed feature, same path in our
 *       namespace, referencing {@code <cf>_random} with the vanilla placement list.</li>
 * </ul>
 *
 * <p>The biome modifier JSONs (remove the vanilla ids / add ours, {@code underground_ores}
 * step) live under {@code data/lava_infused_redux/neoforge/biome_modifier/}.</p>
 */
public final class OreVeinReplacement {
    /** Chance a vanilla ore vein is replaced by its Lava-Infused counterpart. */
    public static final float REPLACE_CHANCE = 0.25F;

    /** Every vanilla overworld placed feature of the six materials we mirror. */
    private static final List<ResourceKey<PlacedFeature>> VANILLA_PLACED_FEATURES = List.of(
            vanillaKey(Registries.PLACED_FEATURE, "ore_coal_upper"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_coal_lower"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_redstone"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_redstone_lower"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_lapis"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_lapis_buried"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_diamond"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_diamond_buried"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_diamond_large"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_diamond_medium"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_iron_upper"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_iron_middle"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_iron_small"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_gold"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_gold_lower"),
            vanillaKey(Registries.PLACED_FEATURE, "ore_gold_extra"));

    private OreVeinReplacement() {
    }

    private static <T> ResourceKey<T> vanillaKey(final ResourceKey<net.minecraft.core.Registry<T>> registry,
                                                 final String path) {
        return ResourceKey.create(registry, Identifier.withDefaultNamespace(path));
    }

    private static <T> ResourceKey<T> ourKey(final ResourceKey<net.minecraft.core.Registry<T>> registry,
                                             final String path) {
        return ResourceKey.create(registry, LavaInfusedRedux.id(path));
    }

    /** Distinct vanilla configured-feature paths behind the vanilla placed features. */
    private static Set<String> distinctConfiguredPaths(final HolderGetter<PlacedFeature> placed) {
        final Set<String> paths = new LinkedHashSet<>();
        for (final ResourceKey<PlacedFeature> key : VANILLA_PLACED_FEATURES) {
            paths.add(placed.getOrThrow(key).value().feature().unwrapKey().orElseThrow().identifier().getPath());
        }
        return paths;
    }

    // ---- Configured features: our ore vein + the 25% random selector ----

    /**
     * {@code vanillaPlaced}/{@code vanillaConfigured} must be lookups of the parent
     * (pre-patch) registries: mid-bootstrap the entries of the set being built are still
     * unbound holder stubs, so vanilla vein VALUES (ore configs, placements) can only be
     * read from the completed vanilla data. Holders that end up stored inside our feature
     * configs must instead come from {@code context.lookup} — the patch's own registry set
     * rejects foreign references ("not valid in current registry set").
     */
    public static void bootstrapConfigured(final BootstrapContext<ConfiguredFeature<?, ?>> context,
                                           final HolderGetter<PlacedFeature> vanillaPlaced,
                                           final HolderGetter<ConfiguredFeature<?, ?>> vanillaConfigured) {
        final HolderGetter<ConfiguredFeature<?, ?>> ourConfigured = context.lookup(Registries.CONFIGURED_FEATURE);

        for (final String vanillaCfPath : distinctConfiguredPaths(vanillaPlaced)) {
            final ConfiguredFeature<?, ?> vanilla =
                    vanillaConfigured.getOrThrow(vanillaKey(Registries.CONFIGURED_FEATURE, vanillaCfPath)).value();
            // the vanilla CF reference to embed in our selector, from the patch's own set
            final Holder<ConfiguredFeature<?, ?>> vanillaHolder =
                    ourConfigured.getOrThrow(vanillaKey(Registries.CONFIGURED_FEATURE, vanillaCfPath));
            final LavaInfusedMaterial material = LavaInfusedMaterial.fromVanillaFeaturePath(vanillaCfPath);
            if (material == null || !(vanilla.config() instanceof OreConfiguration oreConfig)) {
                LavaInfusedRedux.LOGGER.warn("Skipping Lava-Infused replacement for unexpected vanilla feature {}",
                        vanillaCfPath);
                continue;
            }

            // our ore vein: same replaceable blocks/size/discard, our ore as the state
            final List<OreConfiguration.TargetBlockState> swapped = oreConfig.targetStates.stream()
                    .map(target -> OreConfiguration.target(target.target,
                            LavaInfusedRedux.oreBlockFor(material).get().defaultBlockState()))
                    .toList();
            final Holder.Reference<ConfiguredFeature<?, ?>> lavaVein =
                    context.register(ourKey(Registries.CONFIGURED_FEATURE, vanillaCfPath + "_lava"),
                            new ConfiguredFeature<>(Feature.ORE,
                                    new OreConfiguration(swapped, oreConfig.size,
                                            oreConfig.discardChanceOnAirExposure)));

            // 25% our vein, otherwise the vanilla vein — per placement attempt. The two
            // identity vein steps (empty placement lists) are inlined here rather than
            // registered as placed features: that would need PF->CF and CF->PF holders in
            // the same build, which RegistrySetBuilder bootstraps cannot resolve.
            context.register(ourKey(Registries.CONFIGURED_FEATURE, vanillaCfPath + "_random"),
                    new ConfiguredFeature<>(Feature.RANDOM_SELECTOR, new RandomFeatureConfiguration(
                            List.of(new WeightedPlacedFeature(
                                    Holder.direct(new PlacedFeature(lavaVein, List.of())),
                                    REPLACE_CHANCE)),
                            Holder.direct(new PlacedFeature(vanillaHolder, List.of())))));
        }
    }

    // ---- Placed features: the vanilla mirrors with the selector behind them ----

    public static void bootstrapPlaced(final BootstrapContext<PlacedFeature> context,
                                       final HolderGetter<PlacedFeature> vanillaPlaced) {
        final HolderGetter<ConfiguredFeature<?, ?>> configured = context.lookup(Registries.CONFIGURED_FEATURE);

        for (final ResourceKey<PlacedFeature> vanillaKey : VANILLA_PLACED_FEATURES) {
            final PlacedFeature vanilla = vanillaPlaced.getOrThrow(vanillaKey).value();
            final String vanillaCfPath = vanilla.feature().unwrapKey().orElseThrow().identifier().getPath();
            if (LavaInfusedMaterial.fromVanillaFeaturePath(vanillaCfPath) == null) {
                continue;
            }

            // the replacement: vanilla placement, selector feature behind it
            context.register(ourKey(Registries.PLACED_FEATURE, vanillaKey.identifier().getPath()),
                    new PlacedFeature(
                            configured.getOrThrow(ourKey(Registries.CONFIGURED_FEATURE, vanillaCfPath + "_random")),
                            vanilla.placement()));
        }
    }
}
