package com.skylark193.lava_infused_redux.datagen;

import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.worldgen.LavaVeinWorldgen;
import com.skylark193.lava_infused_redux.worldgen.OreVeinReplacement;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistrySetBuilder;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.data.event.GatherDataEvent;

/**
 * Registers this mod's datagen providers. Hooked up from the mod constructor via the mod
 * event bus (GatherDataEvent is a MOD-bus event). The single {@code runData} task fires
 * {@link GatherDataEvent.Client} on the physical client, so — following the MDK/NeoForge
 * recommendation — every provider is registered there.
 */
public final class ModDataGenerators {
    private ModDataGenerators() {}

    public static void register(final IEventBus modEventBus) {
        modEventBus.addListener(GatherDataEvent.Client.class, ModDataGenerators::onGatherData);
    }

    private static void onGatherData(final GatherDataEvent.Client event) {
        // Register datapack registry objects first so the lookup provider carries the
        // generated worldgen entries for the rest of the run.
        // OreVeinReplacement reads vanilla vein values (placements, ore configs) from the
        // pre-patch vanilla registries: inside a RegistrySetBuilder bootstrap the parent
        // entries are unbound holder stubs, so context.lookup cannot dereference them.
        // The event's own lookup provider is the completed vanilla+builtin data — joining
        // it at bootstrap time is safe (it is already resolved when bootstraps run).
        final CompletableFuture<HolderLookup.Provider> vanilla = event.getLookupProvider();
        event.createDatapackRegistryObjects(new RegistrySetBuilder()
                .add(Registries.CONFIGURED_FEATURE, ctx -> {
                    final HolderLookup.Provider vanillaRegistries = vanilla.join();
                    LavaVeinWorldgen.bootstrapConfigured(ctx);
                    OreVeinReplacement.bootstrapConfigured(ctx,
                            vanillaRegistries.lookupOrThrow(Registries.PLACED_FEATURE),
                            vanillaRegistries.lookupOrThrow(Registries.CONFIGURED_FEATURE));
                })
                .add(Registries.PLACED_FEATURE, ctx -> {
                    LavaVeinWorldgen.bootstrapPlaced(ctx);
                    OreVeinReplacement.bootstrapPlaced(ctx,
                            vanilla.join().lookupOrThrow(Registries.PLACED_FEATURE));
                }));

        final PackOutput output = event.getGenerator().getPackOutput();
        final CompletableFuture<HolderLookup.Provider> lookup = event.getLookupProvider();

        event.addProvider(new LavaReduxModels(output));
        event.addProvider(new LavaReduxLanguageProvider(output));
        event.addProvider(new LavaReduxLootTableProvider(output, lookup));
        event.addProvider(new LavaReduxBlockTags(output, lookup));
        event.addProvider(new LavaReduxItemTags(output, lookup));
        event.addProvider(new RecipeProvider.Runner(output, lookup) {
            @Override
            protected RecipeProvider createRecipeProvider(final HolderLookup.Provider registries,
                                                          final RecipeOutput recipes) {
                return new LavaReduxRecipeProvider(registries, recipes);
            }

            @Override
            public String getName() {
                return "Lava Infused Redux Recipes";
            }
        });
    }
}
