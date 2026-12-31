package com.skylark193.lava_infused_redux.datagen;

import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;

/**
 * Block tags for this mod's content. All four blocks are pickaxe-minable and, matching the
 * requirement of "at least a stone pickaxe", incorrect for wooden tools.
 */
public final class LavaReduxBlockTags extends IntrinsicHolderTagsProvider<Block> {
    public LavaReduxBlockTags(final PackOutput output,
                              final CompletableFuture<HolderLookup.Provider> lookup) {
        super(output, Registries.BLOCK, lookup,
                block -> BuiltInRegistries.BLOCK.getResourceKey(block).orElseThrow(),
                "Lava Infused Redux block tags");
    }

    @Override
    protected void addTags(final HolderLookup.Provider provider) {
        this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                .add(LavaInfusedRedux.LAVA_INFUSED_STONE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get());
        this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL)
                .add(LavaInfusedRedux.LAVA_INFUSED_STONE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get());

        // furnaces: pickaxe-minable, and like the vanilla furnace require the correct
        // tool to drop — never lost without a pickaxe
        for (final com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier tier
                : com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.blockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.blockFor(tier).get());
        }

        // crushers: same tool behaviour as the furnaces (stone pickaxe minimum)
        for (final com.skylark193.lava_infused_redux.crusher.CrusherTier tier
                : com.skylark193.lava_infused_redux.crusher.CrusherTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.crusherBlockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.crusherBlockFor(tier).get());
        }
    }
}
