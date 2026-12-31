package com.skylark193.lava_infused_redux.datagen;

import java.util.stream.Stream;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlock;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.core.Holder;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Generates blockstates and block models for everything the mod registers:
 *  - the stone family as full cubes using the animated lava-vein textures;
 *  - the furnaces like vanilla's (orientable parent, lit variant) but with our veined
 *    top/side textures and the vanilla furnace front textures referenced by id.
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
        for (final Holder<Block> block : LavaInfusedRedux.BLOCKS.getEntries()) {
            if (block.value() instanceof LavaFurnaceBlock furnace) {
                generateFurnace(blockModels, furnace);
                continue;
            }
            // every plain mod block is a full cube using its own animated lava-vein texture
            blockModels.createTrivialBlock(block.value(), TexturedModel.CUBE);
            blockModels.registerSimpleFlatItemModel(block.value());
        }
        // furnaces intentionally get no item model: like vanilla's furnace, the block item
        // resolves to the block model
        // deliberately not calling super: the default implementation runs vanilla's own
        // model/item generators, which would try to emit every vanilla asset
    }

    private static void generateFurnace(final BlockModelGenerators blockModels, final LavaFurnaceBlock furnace) {
        final TextureMapping unlit = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(furnace, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(furnace, "_side"))
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(Blocks.FURNACE, "_front"));
        final TextureMapping lit = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(furnace, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(furnace, "_side"))
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(Blocks.FURNACE, "_front_on"));

        final Identifier unlitModel = ModelTemplates.CUBE_ORIENTABLE.create(furnace, unlit, blockModels.modelOutput);
        final Identifier litModel =
                ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(furnace, "_on", lit, blockModels.modelOutput);

        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(furnace)
                .with(BlockModelGenerators.createBooleanModelDispatch(BlockStateProperties.LIT,
                        BlockModelGenerators.plainVariant(litModel),
                        BlockModelGenerators.plainVariant(unlitModel)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }
}
