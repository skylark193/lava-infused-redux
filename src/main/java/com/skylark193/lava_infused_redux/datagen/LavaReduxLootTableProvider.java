package com.skylark193.lava_infused_redux.datagen;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Loot tables mirroring the vanilla stone family:
 *  - Lava-Infused Stone / Deepslate drop their cobble variant normally, and themselves with Silk Touch.
 *  - Lava-Infused Cobblestone / Cobbled Deepslate always drop themselves.
 */
public final class LavaReduxLootTableProvider extends LootTableProvider {
    public LavaReduxLootTableProvider(final PackOutput output,
                                      final CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, Set.of(),
                List.of(new SubProviderEntry(LavaReduxBlockLoot::new, LootContextParamSets.BLOCK)), lookup);
    }

    private static final class LavaReduxBlockLoot extends BlockLootSubProvider {
        private LavaReduxBlockLoot(final HolderLookup.Provider registries) {
            super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
        }

        @Override
        protected Iterable<Block> getKnownBlocks() {
            // only validate/require loot tables for this mod's blocks, not every vanilla block
            return () -> LavaInfusedRedux.BLOCKS.getEntries().stream().map(net.minecraft.core.Holder::value).iterator();
        }

        @Override
        protected void generate() {
            this.add(LavaInfusedRedux.LAVA_INFUSED_STONE.get(),
                    this::lavaStoneDrops);
            this.dropSelf(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get());
            this.add(LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(),
                    this::lavaDeepslateDrops);
            this.dropSelf(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get());
            // furnaces always drop themselves (contents spill via the block's container
            // drop like vanilla; the drop table itself is a plain self-drop)
            for (final com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier tier
                    : com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier.values()) {
                this.dropSelf(LavaInfusedRedux.blockFor(tier).get());
            }
            // crushers likewise drop themselves (items in their slots spill via the
            // vanilla inventory-drop path)
            for (final com.skylark193.lava_infused_redux.crusher.CrusherTier tier
                    : com.skylark193.lava_infused_redux.crusher.CrusherTier.values()) {
                this.dropSelf(LavaInfusedRedux.crusherBlockFor(tier).get());
            }
        }

        private LootTable.Builder lavaStoneDrops(final Block block) {
            return this.createSingleItemTableWithSilkTouch(block,
                    LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get());
        }

        private LootTable.Builder lavaDeepslateDrops(final Block block) {
            return this.createSingleItemTableWithSilkTouch(block,
                    LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get());
        }
    }
}
