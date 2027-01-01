package com.skylark193.lava_infused_redux.datagen;

import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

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
                        LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get());
        this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL)
                .add(LavaInfusedRedux.LAVA_INFUSED_STONE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE.get(),
                        LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE.get(),
                        // vanilla smooth stone is in incorrect_for_wooden_tool too
                        LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get());

        // furnaces: pickaxe-minable, and like the vanilla furnace require the correct
        // tool to drop — never lost without a pickaxe
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.blockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.blockFor(tier).get());
        }

        // crushers: same tool behaviour as the furnaces (stone pickaxe minimum)
        for (final CrusherTier tier : CrusherTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.crusherBlockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.crusherBlockFor(tier).get());
        }

        // infusers: same tool behaviour as the furnaces and crushers (stone pickaxe minimum)
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.infuserBlockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.infuserBlockFor(tier).get());
        }

        // Forge Energy machinery: generators and batteries follow the machine rule (stone
        // pickaxe minimum); cables are pickaxe-minable but drop with any tool, like the
        // machine-grade wiring they resemble
        for (final com.skylark193.lava_infused_redux.fe.GeneratorTier tier
                : com.skylark193.lava_infused_redux.fe.GeneratorTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.generatorBlockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.generatorBlockFor(tier).get());
        }
        for (final com.skylark193.lava_infused_redux.fe.BatteryTier tier
                : com.skylark193.lava_infused_redux.fe.BatteryTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.batteryBlockFor(tier).get());
            this.tag(BlockTags.INCORRECT_FOR_WOODEN_TOOL).add(LavaInfusedRedux.batteryBlockFor(tier).get());
        }
        for (final com.skylark193.lava_infused_redux.fe.CableTier tier
                : com.skylark193.lava_infused_redux.fe.CableTier.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE).add(LavaInfusedRedux.cableBlockFor(tier).get());
        }

        // Lava-Infused ores/storage: pickaxe-minable, with the same tier requirements as
        // their vanilla counterparts (vanilla derives incorrect_for_* from these). Coal
        // (ore and block) and the redstone block stay any-pickaxe, exactly like vanilla.
        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
            this.tag(BlockTags.MINEABLE_WITH_PICKAXE)
                    .add(LavaInfusedRedux.oreBlockFor(material).get(),
                            LavaInfusedRedux.storageBlockFor(material).get());
        }
        this.tag(BlockTags.NEEDS_STONE_TOOL)
                .add(LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.LAPIS).get(),
                        LavaInfusedRedux.storageBlockFor(LavaInfusedMaterial.LAPIS).get())
                // vanilla iron ore and iron block are stone-tier (26.1 tags)
                .add(LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.IRON).get(),
                        LavaInfusedRedux.storageBlockFor(LavaInfusedMaterial.IRON).get());
        this.tag(BlockTags.NEEDS_IRON_TOOL)
                .add(LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.REDSTONE).get(),
                        LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.DIAMOND).get(),
                        LavaInfusedRedux.storageBlockFor(LavaInfusedMaterial.DIAMOND).get())
                // vanilla gold ore and gold block are iron-tier in 26.1 (gold mining was
                // raised from stone); the incorrect_for_* tags nest these, so lower-tier
                // tools drop nothing from our blocks exactly like vanilla's
                .add(LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.GOLD).get(),
                        LavaInfusedRedux.storageBlockFor(LavaInfusedMaterial.GOLD).get());
    }
}
