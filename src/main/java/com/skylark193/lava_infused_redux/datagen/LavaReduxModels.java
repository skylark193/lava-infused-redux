package com.skylark193.lava_infused_redux.datagen;

import java.util.stream.Stream;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/**
 * Generates blockstates, block models (cube_all using this mod's animated lava-vein
 * textures), and default block-item models for everything registered by the mod.
 */
public final class LavaReduxModels extends ModelProvider {
    public LavaReduxModels(final PackOutput output) {
        super(output, LavaInfusedRedux.MODID);
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return LavaInfusedRedux.BLOCKS.getEntries().stream();
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        return LavaInfusedRedux.ITEMS.getEntries().stream();
    }

    @Override
    protected void registerModels(final BlockModelGenerators blockModels, final ItemModelGenerators itemModels) {
        // every mod block is a full-cube using its own animated lava-vein texture
        for (final Holder<Block> block : LavaInfusedRedux.BLOCKS.getEntries()) {
            blockModels.createTrivialBlock(block.value(), TexturedModel.CUBE);
            blockModels.registerSimpleFlatItemModel(block.value());
        }
        // deliberately not calling super: the default implementation runs vanilla's own
        // model/item generators, which would try to emit every vanilla asset
    }
}
