package com.skylark193.lava_infused_redux.datagen;

import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.client.IsDrillMining;
import com.skylark193.lava_infused_redux.crusher.CrusherBlock;
import com.skylark193.lava_infused_redux.dust.DustItems;
import com.skylark193.lava_infused_redux.fe.BatteryBlock;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlock;
import com.skylark193.lava_infused_redux.fe.GeneratorBlock;

import net.minecraft.client.data.models.BlockModelGenerators;
import net.minecraft.client.data.models.ItemModelGenerators;
import net.minecraft.client.data.models.ModelProvider;
import net.minecraft.client.data.models.blockstates.ConditionBuilder;
import net.minecraft.client.data.models.blockstates.MultiPartGenerator;
import net.minecraft.client.data.models.blockstates.MultiVariantGenerator;
import net.minecraft.client.data.models.blockstates.PropertyDispatch;
import net.minecraft.client.data.models.model.ItemModelUtils;
import net.minecraft.client.data.models.model.ModelLocationUtils;
import net.minecraft.client.data.models.model.ModelTemplates;
import net.minecraft.client.data.models.model.TextureSlot;
import net.minecraft.client.data.models.model.TextureMapping;
import net.minecraft.client.data.models.model.TexturedModel;
import net.minecraft.client.renderer.item.ConditionalItemModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Generates blockstates and block models for everything the mod registers:
 *  - the stone family as full cubes using the animated lava-vein textures;
 *  - the furnaces like vanilla's (orientable parent, lit variant) but with our veined
 *    top/side textures and the vanilla furnace front textures referenced by id;
 *  - the crushers as cube_bottom_top blocks with the blender-top textures produced by
 *    tools/lavavein/make_crushers.py;
 *  - tinted flat client items for the auto-registered dusts, all sharing one generic
 *    dust model (textures/item/dust.png) multiplied by a per-material constant tint.
 */
public final class LavaReduxModels extends ModelProvider {
    // constant multiply-tints for the generic dust icon (0xAARRGGBB). Materials not
    // listed here get DEFAULT_DUST_TINT (light gray powder).
    private static final Map<String, Integer> DUST_TINTS = Map.ofEntries(
            Map.entry("iron", 0xFFBEA778),
            Map.entry("gold", 0xFFE8C55A),
            Map.entry("copper", 0xFFC57B4A),
            Map.entry("coal", 0xFF3A3A3A),
            Map.entry("lapis", 0xFF3B62A5),
            Map.entry("redstone", 0xFFA32020),
            Map.entry("osmium", 0xFFB5D6D2),
            Map.entry("aluminum", 0xFFBFBFBF),
            Map.entry("tin", 0xFFCFCFC8),
            Map.entry("silver", 0xFFD3D9DC),
            Map.entry("lead", 0xFF6E728A),
            Map.entry("nickel", 0xFFB5B29B),
            Map.entry("zinc", 0xFFA4A7AD),
            Map.entry("uranium", 0xFF7BAE5B),
            Map.entry("quartz", 0xFFE9E5DE));
    private static final int DEFAULT_DUST_TINT = 0xFFC8C8C8;

    public LavaReduxModels(final PackOutput output) {
        super(output, LavaInfusedRedux.MODID);
    }

    @Override
    protected Stream<? extends Holder<Block>> getKnownBlocks() {
        return LavaInfusedRedux.BLOCKS.getEntries().stream();
    }

    @Override
    protected Stream<? extends Holder<Item>> getKnownItems() {
        // block items from our DeferredRegister plus the dynamically registered dusts
        return Stream.concat(
                LavaInfusedRedux.ITEMS.getEntries().stream(),
                DustItems.ourDustItems().stream().map(Item::builtInRegistryHolder));
    }

    @Override
    protected void registerModels(final BlockModelGenerators blockModels, final ItemModelGenerators itemModels) {
        for (final Holder<Block> block : LavaInfusedRedux.BLOCKS.getEntries()) {
            if (block.value() instanceof AbstractFurnaceBlock furnace) {
                // covers both our furnace tiers and our infuser tiers: same oriented
                // cube + lit variant structure, our own veined face textures
                generateFurnace(blockModels, furnace);
                continue;
            }
            if (block.value() instanceof CrusherBlock crusher) {
                generateCrusher(blockModels, crusher);
                continue;
            }
            if (block.value() instanceof GeneratorBlock generator) {
                generateGenerator(blockModels, generator);
                continue;
            }
            if (block.value() instanceof BatteryBlock battery) {
                generateBattery(blockModels, battery);
                continue;
            }
            if (block.value() instanceof EnergyCableBlock cable) {
                generateCable(blockModels, itemModels, cable);
                continue;
            }
            // every plain mod block is a full cube using its own animated lava-vein texture
            blockModels.createTrivialBlock(block.value(), TexturedModel.CUBE);
        }
        generateDustItemModels(itemModels);
        generateMaterialItemModels(itemModels);
        generateToolItemModels(itemModels);
        generateDrillItemModel(itemModels);
        // no explicit item models for any block item: like vanilla's furnace, each item
        // resolves to its block model and renders as a 3D cube in inventories
        // deliberately not calling super: the default implementation runs vanilla's own
        // model/item generators, which would try to emit every vanilla asset
    }

    private static void generateFurnace(final BlockModelGenerators blockModels,
                                        final AbstractFurnaceBlock furnace) {
        // every face is ours: veined tier texture with the furnace/infuser face composited
        // in (generated by tools/lavavein/make_furnaces.py and make_infusers.py)
        final TextureMapping unlit = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(furnace, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(furnace, "_side"))
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(furnace, "_front"));
        final TextureMapping lit = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(furnace, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(furnace, "_side"))
                .put(TextureSlot.FRONT, TextureMapping.getBlockTexture(furnace, "_front_on"));

        final Identifier unlitModel = ModelTemplates.CUBE_ORIENTABLE.create(furnace, unlit, blockModels.modelOutput);
        final Identifier litModel =
                ModelTemplates.CUBE_ORIENTABLE.createWithSuffix(furnace, "_on", lit, blockModels.modelOutput);

        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(furnace)
                .with(BlockModelGenerators.createBooleanModelDispatch(BlockStateProperties.LIT,
                        BlockModelGenerators.plainVariant(litModel),
                        BlockModelGenerators.plainVariant(unlitModel)))
                .with(BlockModelGenerators.ROTATION_HORIZONTAL_FACING));
    }

    private static void generateCrusher(final BlockModelGenerators blockModels, final CrusherBlock crusher) {
        // orientation-free cube_bottom_top, two variants (all drawn by
        // tools/lavavein/make_crushers.py): running=true shows the animated blender top,
        // running=false the static top_idle frame, so the blender only spins while the
        // crusher is actually processing
        final TextureMapping running = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(crusher, "_top"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(crusher, "_bottom"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(crusher, "_side"));
        final TextureMapping idle = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(crusher, "_top_idle"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(crusher, "_bottom"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(crusher, "_side"));
        final Identifier runningModel = ModelTemplates.CUBE_BOTTOM_TOP.create(crusher, running, blockModels.modelOutput);
        final Identifier idleModel =
                ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(crusher, "_idle", idle, blockModels.modelOutput);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(crusher)
                .with(BlockModelGenerators.createBooleanModelDispatch(CrusherBlock.RUNNING,
                        BlockModelGenerators.plainVariant(runningModel),
                        BlockModelGenerators.plainVariant(idleModel))));
    }

    private static void generateGenerator(final BlockModelGenerators blockModels,
                                          final GeneratorBlock generator) {
        // cube_bottom_top with an ACTIVE swap: idle top carries the hollow lightning bolt,
        // active top the yellow bolt pulsing through its animated strip
        // (all drawn by tools/lavavein/make_fe_blocks.py)
        final TextureMapping idle = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(generator, "_top"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(generator, "_side"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(generator, "_bottom"));
        final TextureMapping active = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(generator, "_top_active"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(generator, "_side"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(generator, "_bottom"));
        final Identifier idleModel = ModelTemplates.CUBE_BOTTOM_TOP.create(generator, idle, blockModels.modelOutput);
        final Identifier activeModel =
                ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(generator, "_active", active, blockModels.modelOutput);
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(generator)
                .with(BlockModelGenerators.createBooleanModelDispatch(GeneratorBlock.ACTIVE,
                        BlockModelGenerators.plainVariant(activeModel),
                        BlockModelGenerators.plainVariant(idleModel))));
    }

    private static void generateBattery(final BlockModelGenerators blockModels,
                                        final BatteryBlock battery) {
        // cube_bottom_top, 16 charge variants: the side texture's lightning bolt fills
        // bottom-to-top with the FE buffer (BatteryBlock.CHARGE, 0..15)

        // plain base model at the bare id (side = stage 0): block items resolve their
        // inventory icon to block/<id>, so this file must exist even though the
        // blockstate below only ever dispatches to the _charge_N variants — without it
        // every battery item renders as the missing-texture cube
        final TextureMapping base = new TextureMapping()
                .put(TextureSlot.TOP, TextureMapping.getBlockTexture(battery, "_top"))
                .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(battery, "_bottom"))
                .put(TextureSlot.SIDE, TextureMapping.getBlockTexture(battery, "_side_00"));
        ModelTemplates.CUBE_BOTTOM_TOP.create(battery, base, blockModels.modelOutput);

        final PropertyDispatch.C1<net.minecraft.client.data.models.MultiVariant, Integer> dispatch =
                PropertyDispatch.initial(BatteryBlock.CHARGE);
        for (int stage = 0; stage <= 15; stage++) {
            final TextureMapping mapping = new TextureMapping()
                    .put(TextureSlot.TOP, TextureMapping.getBlockTexture(battery, "_top"))
                    .put(TextureSlot.BOTTOM, TextureMapping.getBlockTexture(battery, "_bottom"))
                    .put(TextureSlot.SIDE,
                            TextureMapping.getBlockTexture(battery, String.format("_side_%02d", stage)));
            final Identifier model = ModelTemplates.CUBE_BOTTOM_TOP.createWithSuffix(
                    battery, "_charge_" + stage, mapping, blockModels.modelOutput);
            dispatch.select(stage, BlockModelGenerators.plainVariant(model));
        }
        blockModels.blockStateOutput.accept(MultiVariantGenerator.dispatch(battery).with(dispatch));
    }

    /** Core box and the six arm boxes of the cable, matching the block's collision shape. */
    private static final Map<Direction, int[]> CABLE_BOXES = Map.of(
            Direction.DOWN, new int[]{5, 0, 5, 11, 5, 11},
            Direction.UP, new int[]{5, 11, 5, 11, 16, 11},
            Direction.NORTH, new int[]{5, 5, 0, 11, 11, 5},
            Direction.SOUTH, new int[]{5, 5, 11, 11, 11, 16},
            Direction.WEST, new int[]{0, 5, 5, 5, 11, 11},
            Direction.EAST, new int[]{11, 5, 5, 16, 11, 11});

    private static void generateCable(final BlockModelGenerators blockModels,
                                      final ItemModelGenerators itemModels,
                                      final EnergyCableBlock cable) {
        // vanilla glass-pane style multipart: a core cube plus one arm per connected face
        // (the same 6px sleeve geometry, drawn by tools/lavavein/make_fe_blocks.py as an
        // animated jacket/wire cross-section, one tinted texture per tier)
        final Material texture = TextureMapping.getBlockTexture(cable);
        final Identifier coreModel = writeElementModel(blockModels,
                ModelLocationUtils.getModelLocation(cable, "_core"), texture,
                java.util.List.of(new int[]{5, 5, 5, 11, 11, 11}));

        final MultiPartGenerator parts = MultiPartGenerator.multiPart(cable)
                .with(BlockModelGenerators.plainVariant(coreModel));
        for (final Direction dir : Direction.values()) {
            final Identifier armModel = writeElementModel(blockModels,
                    ModelLocationUtils.getModelLocation(cable, "_arm_" + dir.getName()), texture,
                    java.util.List.of(CABLE_BOXES.get(dir)));
            parts.with(new ConditionBuilder().term(EnergyCableBlock.propertyFor(dir), true),
                    BlockModelGenerators.plainVariant(armModel));
        }
        blockModels.blockStateOutput.accept(parts);

        // item/held model: just the core stub — a small "unconnected" cable piece. The
        // all-arms cross looked huge in hand and read as a flat image in the inventory.
        itemModels.itemModelOutput.accept(cable.asItem(), ItemModelUtils.plainModel(coreModel));
    }

    /** Writes a raw "elements" model (one box per int[6]) sharing a single texture slot. */
    private static Identifier writeElementModel(final BlockModelGenerators blockModels,
                                                final Identifier modelId, final Material texture,
                                                final java.util.List<int[]> boxes) {
        blockModels.modelOutput.accept(modelId, () -> {
            final JsonObject model = new JsonObject();
            final JsonObject textures = new JsonObject();
            textures.addProperty("cable", texture.sprite().toString());
            // vanilla raw-element models declare a "particle" texture slot (fence_post's
            // "particle": "#texture"): block-break particles sample it, and without it
            // every cable fragment renders the missing-texture checkerboard
            textures.addProperty("particle", "#cable");
            model.add("textures", textures);
            final JsonArray elements = new JsonArray();
            for (final int[] box : boxes) {
                final JsonObject element = new JsonObject();
                final JsonArray from = new JsonArray();
                final JsonArray to = new JsonArray();
                for (int i = 0; i < 3; i++) {
                    from.add(box[i]);
                    to.add(box[i + 3]);
                }
                element.add("from", from);
                element.add("to", to);
                final JsonObject faces = new JsonObject();
                for (final String face : new String[]{"down", "up", "north", "south", "west", "east"}) {
                    final JsonObject faceObj = new JsonObject();
                    faceObj.addProperty("texture", "#cable");
                    // crop to the texture's 6px window (x/y 5..10): every face of every
                    // box samples the same concentric jacket/wire cross-section, so the
                    // tier-tinted jacket, the flowing veins and the centre wire read at
                    // full size and stay continuous across the core/arm joins and across
                    // neighbouring cables (without this the whole 16x16 sheet — mostly
                    // transparent — is squeezed onto each 6px face and cables look like
                    // flat 2d stickers)
                    final JsonArray uv = new JsonArray();
                    uv.add(5);
                    uv.add(5);
                    uv.add(11);
                    uv.add(11);
                    faceObj.add("uv", uv);
                    faces.add(face, faceObj);
                }
                element.add("faces", faces);
                elements.add(element);
            }
            model.add("elements", elements);
            return model;
        });
        return modelId;
    }

    private static void generateMaterialItemModels(final ItemModelGenerators itemModels) {
        // the Lava-Infused material items: flat icons from their animated vein textures
        // (tools/lavavein/generate_lavavein.py, --item mode)
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedMaterial material
                : com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.values()) {
            flatIcon(itemModels, material.itemId());
            itemModels.itemModelOutput.accept(LavaInfusedRedux.itemFor(material).get(),
                    ItemModelUtils.plainModel(LavaInfusedRedux.id("item/" + material.itemId())));
            // raw-ore items (ingot materials) ride the same flat-icon pattern
            if (material.rawId() != null) {
                flatIcon(itemModels, material.rawId());
                itemModels.itemModelOutput.accept(LavaInfusedRedux.rawItemFor(material).get(),
                        ItemModelUtils.plainModel(LavaInfusedRedux.id("item/" + material.rawId())));
            }
        }
    }

    /** models/item/<path>.json flat generated-item model using textures/item/<path>.png. */
    private static void flatIcon(final ItemModelGenerators itemModels, final String path) {
        ModelTemplates.FLAT_ITEM.create(
                LavaInfusedRedux.id("item/" + path),
                new TextureMapping().put(TextureSlot.LAYER0,
                        new Material(LavaInfusedRedux.id("item/" + path))),
                itemModels.modelOutput);
    }

    private static void generateToolItemModels(final ItemModelGenerators itemModels) {
        // Lava-Infused tools: flat icons from veined vanilla tool textures (same generator,
        // --item mode, so the veins stay inside the tool's own alpha)
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedToolTier tier
                : com.skylark193.lava_infused_redux.material.LavaInfusedToolTier.values()) {
            for (final com.skylark193.lava_infused_redux.material.ToolKind kind
                    : com.skylark193.lava_infused_redux.material.ToolKind.values()) {
                // the model id lives under models/item/, and so must the texture id:
                // a bare Material(path) would look for textures/<id>.png and miss the
                // actual textures/item/<id>.png (broken-checker icons in game)
                final Identifier path = LavaInfusedRedux.id(tier.idPath(kind.path()));
                final Identifier model = ModelTemplates.FLAT_ITEM.create(
                        LavaInfusedRedux.id("item/" + path.getPath()),
                        new TextureMapping().put(TextureSlot.LAYER0,
                                new Material(LavaInfusedRedux.id("item/" + path.getPath()))),
                        itemModels.modelOutput);
                itemModels.itemModelOutput.accept(LavaInfusedRedux.toolItemFor(tier, kind).get(),
                        ItemModelUtils.plainModel(model));
            }
        }
        // the Lava-Infused Wrench: same flat-icon treatment over its own veined Y-wrench
        // sprite (tools/lavavein/make_wrench.py)
        final Identifier wrenchModel = ModelTemplates.FLAT_ITEM.create(
                LavaInfusedRedux.id("item/lava_wrench"),
                new TextureMapping().put(TextureSlot.LAYER0,
                        new Material(LavaInfusedRedux.id("item/lava_wrench"))),
                itemModels.modelOutput);
        itemModels.itemModelOutput.accept(LavaInfusedRedux.LAVA_WRENCH.get(),
                ItemModelUtils.plainModel(wrenchModel));
    }

    private static void generateDrillItemModel(final ItemModelGenerators itemModels) {
        // The drill's client item definition: a condition wrapper that swaps to the
        // spin-textured model while the holder is mid-swing (the "mining" property
        // registered client-side in LavaInfusedReduxClient). The two 3D element models
        // it references (models/item/lava_infused_drill{,_active}.json) are hand-written
        // assets — element cubes with display transforms are beyond ModelTemplates'
        // reach — and their sprites come from tools/lavavein/make_drill.py.
        itemModels.itemModelOutput.accept(LavaInfusedRedux.LAVA_DRILL.get(),
                new ConditionalItemModel.Unbaked(Optional.empty(), new IsDrillMining(),
                        ItemModelUtils.plainModel(LavaInfusedRedux.id("item/lava_infused_drill_active")),
                        ItemModelUtils.plainModel(LavaInfusedRedux.id("item/lava_infused_drill"))));
    }

    private static void generateDustItemModels(final ItemModelGenerators itemModels) {
        // one shared flat model (models/item/dust.png texture), then per-dust client item
        // definitions carrying the constant material tint (see the acacia-leaves pattern:
        // the tint multiplies the light-gray powder texture)
        final Identifier sharedModel = ModelTemplates.FLAT_ITEM.create(
                LavaInfusedRedux.id("item/dust"),
                new TextureMapping().put(TextureSlot.LAYER0, new Material(LavaInfusedRedux.id("item/dust"))),
                itemModels.modelOutput);
        // every dust we register (canonical or legacy); reused cross-mod dusts render with
        // their own models and are not part of ourDustIds()
        DustItems.ourDustIds().forEach((material, dustId) -> {
            final Item dust = BuiltInRegistries.ITEM.get(dustId).map(Holder.Reference::value).orElse(null);
            if (dust == null || dust == Items.AIR) {
                return;
            }
            // the ingot materials' lava dusts get dedicated veined powder icons instead of
            // the tinted generic powder (the colour is baked into their textures)
            if (lavaDustKeys().contains(material)) {
                return;
            }
            final int tint = DUST_TINTS.getOrDefault(material, DEFAULT_DUST_TINT);
            itemModels.itemModelOutput.accept(dust,
                    ItemModelUtils.tintedModel(sharedModel, ItemModelUtils.constantTint(tint)));
        });

        for (final com.skylark193.lava_infused_redux.material.LavaInfusedMaterial material
                : com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.values()) {
            final Item dust = LavaInfusedRedux.lavaDustItem(material);
            if (dust == null) {
                continue;
            }
            final String dustPath = "dust_" + material.dustKey();
            flatIcon(itemModels, dustPath);
            itemModels.itemModelOutput.accept(dust,
                    ItemModelUtils.plainModel(LavaInfusedRedux.id("item/" + dustPath)));
        }
    }

    /** Census material keys of the ingot materials' dedicated lava dusts. */
    private static java.util.Set<String> lavaDustKeys() {
        return java.util.Arrays.stream(com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.values())
                .filter(m -> m.rawId() != null)
                .map(com.skylark193.lava_infused_redux.material.LavaInfusedMaterial::dustKey)
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
}
