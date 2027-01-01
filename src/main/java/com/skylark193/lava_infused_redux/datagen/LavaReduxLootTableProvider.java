package com.skylark193.lava_infused_redux.datagen;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.data.loot.LootTableProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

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
            // smooth stone always drops itself, exactly like vanilla smooth stone
            this.dropSelf(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE.get());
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
            // infusers likewise drop themselves (items in their slots spill via the
            // vanilla inventory-drop path)
            for (final com.skylark193.lava_infused_redux.infuser.LavaInfuserTier tier
                    : com.skylark193.lava_infused_redux.infuser.LavaInfuserTier.values()) {
                this.dropSelf(LavaInfusedRedux.infuserBlockFor(tier).get());
            }
            // Forge Energy machinery drops itself; generators and batteries additionally
            // copy their stored FE and per-face config onto the drop (the two implicit
            // components their block entities collect — items in their slots spill on
            // break, so nothing dupes). Cables carry no state worth keeping.
            for (final com.skylark193.lava_infused_redux.fe.GeneratorTier tier
                    : com.skylark193.lava_infused_redux.fe.GeneratorTier.values()) {
                this.add(LavaInfusedRedux.generatorBlockFor(tier).get(), this::feCarryingDrops);
            }
            for (final com.skylark193.lava_infused_redux.fe.BatteryTier tier
                    : com.skylark193.lava_infused_redux.fe.BatteryTier.values()) {
                this.add(LavaInfusedRedux.batteryBlockFor(tier).get(), this::feCarryingDrops);
            }
            for (final com.skylark193.lava_infused_redux.fe.CableTier tier
                    : com.skylark193.lava_infused_redux.fe.CableTier.values()) {
                this.dropSelf(LavaInfusedRedux.cableBlockFor(tier).get());
            }
            // Lava-Infused ores mirror their vanilla counterparts' drops (with Silk Touch
            // on the ore and explosion decay/Fortune bonuses); the ingot materials drop their
            // raw ore exactly like vanilla iron/gold ore do; storage blocks drop themselves
            for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
                final Block ore = LavaInfusedRedux.oreBlockFor(material).get();
                final Item drop = material.rawId() != null
                        ? LavaInfusedRedux.rawItemFor(material).get()
                        : LavaInfusedRedux.itemFor(material).get();
                switch (material) {
                    case LAPIS -> this.add(ore, block -> this.lavaLapisOreDrops(block, drop));
                    case REDSTONE -> this.add(ore, block -> this.lavaRedstoneOreDrops(block, drop));
                    default -> this.add(ore, block -> this.createOreDrop(block, drop));
                }
                this.dropSelf(LavaInfusedRedux.storageBlockFor(material).get());
            }
        }

        // self-drop that copies the generator/battery's FE + face-config components onto
        // the item (shulker-box pattern): the two implicit components the block entity
        // collects are exactly those two, so break → place carries energy and sides while
        // slot contents stay out (they spill on break)
        private LootTable.Builder feCarryingDrops(final Block block) {
            return LootTable.lootTable()
                    .withPool(this.applyExplosionCondition(block,
                            LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                                    .add(LootItem.lootTableItem(block)
                                            .apply(CopyComponentsFunction.copyComponentsFromBlockEntity(
                                                            LootContextParams.BLOCK_ENTITY)
                                                    .include(com.skylark193.lava_infused_redux.fe.FeDataComponents
                                                            .FE_ENERGY.get())
                                                    .include(com.skylark193.lava_infused_redux.fe.FeDataComponents
                                                            .FE_IO.get())))));
        }

        // vanilla createLapisOreDrops, re-pointed at our item: 4-9 + ore Fortune bonus
        private LootTable.Builder lavaLapisOreDrops(final Block block, final Item drop) {
            final HolderLookup.RegistryLookup<Enchantment> enchantments =
                    this.registries.lookupOrThrow(Registries.ENCHANTMENT);
            return this.createSilkTouchDispatchTable(block,
                    (LootPoolEntryContainer.Builder<?>) this.applyExplosionDecay(block,
                            LootItem.lootTableItem(drop)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 9.0F)))
                                    .apply(ApplyBonusCount.addOreBonusCount(
                                            enchantments.getOrThrow(Enchantments.FORTUNE)))));
        }

        // vanilla createRedstoneOreDrops, re-pointed at our item: 4-5 + uniform Fortune bonus
        private LootTable.Builder lavaRedstoneOreDrops(final Block block, final Item drop) {
            final HolderLookup.RegistryLookup<Enchantment> enchantments =
                    this.registries.lookupOrThrow(Registries.ENCHANTMENT);
            return this.createSilkTouchDispatchTable(block,
                    (LootPoolEntryContainer.Builder<?>) this.applyExplosionDecay(block,
                            LootItem.lootTableItem(drop)
                                    .apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 5.0F)))
                                    .apply(ApplyBonusCount.addUniformBonusCount(
                                            enchantments.getOrThrow(Enchantments.FORTUNE)))));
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
