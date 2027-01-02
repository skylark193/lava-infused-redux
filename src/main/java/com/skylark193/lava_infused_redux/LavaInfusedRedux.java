package com.skylark193.lava_infused_redux;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.skylark193.lava_infused_redux.command.ModCommands;
import com.skylark193.lava_infused_redux.crusher.CrusherBlock;
import com.skylark193.lava_infused_redux.crusher.CrusherBlockEntity;
import com.skylark193.lava_infused_redux.crusher.CrusherMenu;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;
import com.skylark193.lava_infused_redux.datagen.ModDataGenerators;
import com.skylark193.lava_infused_redux.drill.DrillInteractions;
import com.skylark193.lava_infused_redux.drill.DrillItem;
import com.skylark193.lava_infused_redux.dust.DustItems;
import com.skylark193.lava_infused_redux.dust.DustRecipeJsons;
import com.skylark193.lava_infused_redux.fe.BatteryBlock;
import com.skylark193.lava_infused_redux.fe.BatteryBlockEntity;
import com.skylark193.lava_infused_redux.fe.BatteryMenu;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlock;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlockEntity;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.FeCapabilities;
import com.skylark193.lava_infused_redux.fe.FeDataComponents;
import com.skylark193.lava_infused_redux.fe.GeneratorBlock;
import com.skylark193.lava_infused_redux.fe.GeneratorBlockEntity;
import com.skylark193.lava_infused_redux.fe.GeneratorMenu;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
import com.skylark193.lava_infused_redux.fe.WrenchInteractions;
import com.skylark193.lava_infused_redux.fe.WrenchItem;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlock;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceMenu;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.gametest.ModGameTests;
import com.skylark193.lava_infused_redux.infuser.InfusingRecipe;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserBlock;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserBlockEntity;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserMenu;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;
import com.skylark193.lava_infused_redux.material.LavaInfusedToolTier;
import com.skylark193.lava_infused_redux.material.ToolKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.gametest.GameTestHooks;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

// The value here should match an entry in the META-INF/neoforge.mods.toml file
@Mod(LavaInfusedRedux.MODID)
public class LavaInfusedRedux {
    // Define mod id in a common place for everything to reference
    public static final String MODID = "lava_infused_redux";
    // Directly reference a slf4j logger
    public static final Logger LOGGER = LogUtils.getLogger();

    // Deferred registers for this mod's content. Register blocks, items, and creative tabs here.
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // Lava-Infused stone family: exact copies of the vanilla counterparts (same hardness,
    // tool behaviour, and drops) with a faint lava glow (light level 4) and animated
    // lava-vein textures. Generation mirrors stone/deepslate (see LavaVeinWorldgen).
    public static final DeferredBlock<Block> LAVA_INFUSED_STONE =
            BLOCKS.registerSimpleBlock("lava_infused_stone", p -> glowingCopy(Blocks.STONE));
    public static final DeferredBlock<Block> LAVA_INFUSED_COBBLESTONE =
            BLOCKS.registerSimpleBlock("lava_infused_cobblestone", p -> glowingCopy(Blocks.COBBLESTONE));
    public static final DeferredBlock<Block> LAVA_INFUSED_DEEPSLATE =
            BLOCKS.registerSimpleBlock("lava_infused_deepslate", p -> glowingCopy(Blocks.DEEPSLATE));
    public static final DeferredBlock<Block> LAVA_INFUSED_COBBLED_DEEPSLATE =
            BLOCKS.registerSimpleBlock("lava_infused_cobbled_deepslate", p -> glowingCopy(Blocks.COBBLED_DEEPSLATE));
    // Veined, glowing smooth stone: the smelted form of Lava-Infused stone (datagen recipe)
    // and the crafting body of the Lava-Infuser machines below.
    public static final DeferredBlock<Block> LAVA_INFUSED_SMOOTH_STONE =
            BLOCKS.registerSimpleBlock("lava_infused_smooth_stone", p -> glowingCopy(Blocks.SMOOTH_STONE));

    public static final DeferredItem<BlockItem> LAVA_INFUSED_STONE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_stone", LAVA_INFUSED_STONE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_COBBLESTONE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_cobblestone", LAVA_INFUSED_COBBLESTONE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_DEEPSLATE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_deepslate", LAVA_INFUSED_DEEPSLATE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_cobbled_deepslate", LAVA_INFUSED_COBBLED_DEEPSLATE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_SMOOTH_STONE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_smooth_stone", LAVA_INFUSED_SMOOTH_STONE);

    // Lava-Infused materials (coal/redstone/lapis/diamond): ore, item and storage block,
    // each an exact copy of its vanilla counterpart plus the glowingCopy lava light and our
    // animated vein textures. Vanilla ores are never touched: worldgen swaps 25% of their
    // veins for ours instead (see OreVeinReplacement).
    private static final Map<LavaInfusedMaterial, DeferredBlock<Block>> MATERIAL_ORE_BLOCKS =
            new EnumMap<>(LavaInfusedMaterial.class);
    private static final Map<LavaInfusedMaterial, DeferredBlock<Block>> MATERIAL_STORAGE_BLOCKS =
            new EnumMap<>(LavaInfusedMaterial.class);
    private static final Map<LavaInfusedMaterial, DeferredItem<BlockItem>> MATERIAL_ORE_ITEMS =
            new EnumMap<>(LavaInfusedMaterial.class);
    private static final Map<LavaInfusedMaterial, DeferredItem<BlockItem>> MATERIAL_STORAGE_ITEMS =
            new EnumMap<>(LavaInfusedMaterial.class);
    private static final Map<LavaInfusedMaterial, DeferredItem<Item>> MATERIAL_ITEMS =
            new EnumMap<>(LavaInfusedMaterial.class);
    // ingot materials also get a raw-ore item (veined copy of vanilla raw iron/gold, and
    // vanilla raws are plain items in 26.1): the ores drop it like vanilla does, the dust
    // census picks it up (raw_<key> -> dust_<key> crushing), and it smelts/blasts to the
    // ingot like its vanilla counterpart
    private static final Map<LavaInfusedMaterial, DeferredItem<Item>> MATERIAL_RAW_ITEMS =
            new EnumMap<>(LavaInfusedMaterial.class);

    static {
        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
            final DeferredBlock<Block> ore = BLOCKS.registerSimpleBlock(material.oreId(),
                    id -> glowingCopy(material.vanillaOre()));
            final DeferredBlock<Block> storage = BLOCKS.registerSimpleBlock(material.storageId(),
                    id -> glowingCopy(material.vanillaStorage()));
            MATERIAL_ORE_BLOCKS.put(material, ore);
            MATERIAL_STORAGE_BLOCKS.put(material, storage);
            MATERIAL_ORE_ITEMS.put(material, ITEMS.registerSimpleBlockItem(material.oreId(), ore));
            MATERIAL_STORAGE_ITEMS.put(material, ITEMS.registerSimpleBlockItem(material.storageId(), storage));
            MATERIAL_ITEMS.put(material, ITEMS.register(material.itemId(),
                    () -> new Item(new Item.Properties()
                            .setId(ResourceKey.create(Registries.ITEM, id(material.itemId()))))));
            if (material.rawId() != null) {
                MATERIAL_RAW_ITEMS.put(material, ITEMS.register(material.rawId(),
                        () -> new Item(new Item.Properties()
                                .setId(ResourceKey.create(Registries.ITEM, id(material.rawId()))))));
            }
        }
    }

    public static DeferredBlock<Block> oreBlockFor(final LavaInfusedMaterial material) {
        return MATERIAL_ORE_BLOCKS.get(material);
    }

    public static DeferredBlock<Block> storageBlockFor(final LavaInfusedMaterial material) {
        return MATERIAL_STORAGE_BLOCKS.get(material);
    }

    public static DeferredItem<BlockItem> oreItemFor(final LavaInfusedMaterial material) {
        return MATERIAL_ORE_ITEMS.get(material);
    }

    public static DeferredItem<BlockItem> storageItemFor(final LavaInfusedMaterial material) {
        return MATERIAL_STORAGE_ITEMS.get(material);
    }

    public static DeferredItem<Item> itemFor(final LavaInfusedMaterial material) {
        return MATERIAL_ITEMS.get(material);
    }

    /** Our raw-ore item for the ingot materials, else null. */
    public static DeferredItem<Item> rawItemFor(final LavaInfusedMaterial material) {
        return MATERIAL_RAW_ITEMS.get(material);
    }

    /**
     * The dust census' item for an ingot material's raw ore ({@code dust_lava_infused_iron}
     * etc.). Registered dynamically by {@code DustItems} during the creative-tab registry
     * event, which datagen and game tests run before any provider or test executes;
     * resolved by id so recipe/lang/model providers can reference it.
     */
    public static Item lavaDustItem(final LavaInfusedMaterial material) {
        if (material.rawId() == null) {
            return null;
        }
        return net.minecraft.core.registries.BuiltInRegistries.ITEM
                .get(id("dust_" + material.dustKey()))
                .map(net.minecraft.core.Holder.Reference::value).orElse(null);
    }

    // Lava-Infused tools: pickaxe/shovel/axe/sword/hoe per tier (stone/iron/gold/diamond),
    // each derived from its vanilla ToolMaterial with +50% durability, +25% mining speed,
    // gold enchantability and the vanilla tier's mining level (see LavaInfusedToolTier).
    private static final Map<LavaInfusedToolTier, Map<ToolKind, DeferredItem<Item>>> TOOL_ITEMS =
            new EnumMap<>(LavaInfusedToolTier.class);

    static {
        for (final LavaInfusedToolTier tier : LavaInfusedToolTier.values()) {
            final Map<ToolKind, DeferredItem<Item>> byKind = new EnumMap<>(ToolKind.class);
            for (final ToolKind kind : ToolKind.values()) {
                final String path = tier.idPath(kind.path());
                byKind.put(kind, ITEMS.register(path,
                        () -> kind.create(tier, ResourceKey.create(Registries.ITEM, id(path)))));
            }
            TOOL_ITEMS.put(tier, byKind);
        }
    }

    public static DeferredItem<Item> toolItemFor(final LavaInfusedToolTier tier, final ToolKind kind) {
        return TOOL_ITEMS.get(tier).get(kind);
    }

    /**
     * Crafting/repair materials for a tool tier — the members of its
     * {@code lava_infused_<tier>_tool_materials} tag (datagen: LavaReduxItemTags). Stone
     * tools take either Lava-Infused cobble variant, mirroring vanilla's stone tag.
     */
    public static List<Item> toolTierRepairItems(final LavaInfusedToolTier tier) {
        return switch (tier) {
            case STONE -> List.of(LAVA_INFUSED_COBBLESTONE_ITEM.get(), LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM.get());
            case IRON -> List.of(itemFor(LavaInfusedMaterial.IRON).get());
            case GOLD -> List.of(itemFor(LavaInfusedMaterial.GOLD).get());
            case DIAMOND -> List.of(itemFor(LavaInfusedMaterial.DIAMOND).get());
        };
    }

    public static List<Item> allToolItems() {
        final List<Item> out = new ArrayList<>();
        for (final LavaInfusedToolTier tier : LavaInfusedToolTier.values()) {
            for (final ToolKind kind : ToolKind.values()) {
                out.add(toolItemFor(tier, kind).get());
            }
        }
        return out;
    }

    // Block-entity and menu type registers for the furnaces and crushers (mod bus below).
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);

    // Custom recipe type for the crushers. Only crusher block entities ever query it, so
    // "crushers only accept crushing recipes" holds by construction — anything else placed
    // in the input simply never matches, and injected JSON recipes (DustRecipeJsons) cover
    // raw ores from mods that did not exist at build time.
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, MODID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MODID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<CrushingRecipe>> CRUSHING =
            RECIPE_TYPES.register("crushing", () -> RecipeType.simple(id("crushing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<CrushingRecipe>> CRUSHING_SERIALIZER =
            RECIPE_SERIALIZERS.register("crushing", () -> CrushingRecipe.SERIALIZER);

    // Custom recipe type for the Lava-Infusers: an AbstractCookingRecipe flavour so the
    // furnace-shaped infuser machinery (block entity/menu) applies unchanged, and so only
    // infuser block entities query it. Datapack authors can add their own infusing recipes
    // with type "lava_infused_redux:infusing".
    public static final DeferredHolder<RecipeType<?>, RecipeType<InfusingRecipe>> INFUSING =
            RECIPE_TYPES.register("infusing", () -> RecipeType.simple(id("infusing")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<InfusingRecipe>> INFUSING_SERIALIZER =
            RECIPE_SERIALIZERS.register("infusing", () -> InfusingRecipe.SERIALIZER);

    // Tiered Lava-Infused furnaces: identical behaviour to the vanilla furnace (properties
    // are a full copy, including the light-when-lit function) but smelting at a tier speed
    // configurable from 100% to 400% (see Config.furnaceSpeed). The id overload re-binds the
    // copied properties to our own registry id — vanilla's copy leaves it null, and the
    // furnace's self-referential drop config requires an id at construction (26.1).
    public static final DeferredBlock<LavaFurnaceBlock> LAVA_FURNACE =
            BLOCKS.register(LavaFurnaceTier.BASE.blockName(),
                    id -> new LavaFurnaceBlock(LavaFurnaceTier.BASE, furnaceProperties(id)));
    public static final DeferredBlock<LavaFurnaceBlock> LAVA_FURNACE_IRON =
            BLOCKS.register(LavaFurnaceTier.IRON.blockName(),
                    id -> new LavaFurnaceBlock(LavaFurnaceTier.IRON, furnaceProperties(id)));
    public static final DeferredBlock<LavaFurnaceBlock> LAVA_FURNACE_GOLD =
            BLOCKS.register(LavaFurnaceTier.GOLD.blockName(),
                    id -> new LavaFurnaceBlock(LavaFurnaceTier.GOLD, furnaceProperties(id)));
    public static final DeferredBlock<LavaFurnaceBlock> LAVA_FURNACE_DIAMOND =
            BLOCKS.register(LavaFurnaceTier.DIAMOND.blockName(),
                    id -> new LavaFurnaceBlock(LavaFurnaceTier.DIAMOND, furnaceProperties(id)));

    public static final DeferredItem<BlockItem> LAVA_FURNACE_ITEM =
            ITEMS.registerSimpleBlockItem(LavaFurnaceTier.BASE.blockName(), LAVA_FURNACE);
    public static final DeferredItem<BlockItem> LAVA_FURNACE_IRON_ITEM =
            ITEMS.registerSimpleBlockItem(LavaFurnaceTier.IRON.blockName(), LAVA_FURNACE_IRON);
    public static final DeferredItem<BlockItem> LAVA_FURNACE_GOLD_ITEM =
            ITEMS.registerSimpleBlockItem(LavaFurnaceTier.GOLD.blockName(), LAVA_FURNACE_GOLD);
    public static final DeferredItem<BlockItem> LAVA_FURNACE_DIAMOND_ITEM =
            ITEMS.registerSimpleBlockItem(LavaFurnaceTier.DIAMOND.blockName(), LAVA_FURNACE_DIAMOND);

    // Tiered Lava-Infused Crushers: automatic raw-ore -> 2x dust machines with a furnace-
    // style speed ladder (150/175/200/225% by default, configurable) paced so each tier
    // processes items at exactly the rate of its same-tier furnace. The base is a stone
    // body with an animated blender top and lava veins; each upgrade is the tier's metal
    // block with the same blender top. Hoppers feed raw ore in from above and pull dust
    // out below.
    public static final DeferredBlock<CrusherBlock> LAVA_CRUSHER =
            BLOCKS.register(CrusherTier.BASE.blockName(),
                    id -> new CrusherBlock(CrusherTier.BASE, crusherProperties(id)));
    public static final DeferredBlock<CrusherBlock> LAVA_CRUSHER_IRON =
            BLOCKS.register(CrusherTier.IRON.blockName(),
                    id -> new CrusherBlock(CrusherTier.IRON, crusherProperties(id)));
    public static final DeferredBlock<CrusherBlock> LAVA_CRUSHER_GOLD =
            BLOCKS.register(CrusherTier.GOLD.blockName(),
                    id -> new CrusherBlock(CrusherTier.GOLD, crusherProperties(id)));
    public static final DeferredBlock<CrusherBlock> LAVA_CRUSHER_DIAMOND =
            BLOCKS.register(CrusherTier.DIAMOND.blockName(),
                    id -> new CrusherBlock(CrusherTier.DIAMOND, crusherProperties(id)));

    public static final DeferredItem<BlockItem> LAVA_CRUSHER_ITEM =
            ITEMS.registerSimpleBlockItem(CrusherTier.BASE.blockName(), LAVA_CRUSHER);
    public static final DeferredItem<BlockItem> LAVA_CRUSHER_IRON_ITEM =
            ITEMS.registerSimpleBlockItem(CrusherTier.IRON.blockName(), LAVA_CRUSHER_IRON);
    public static final DeferredItem<BlockItem> LAVA_CRUSHER_GOLD_ITEM =
            ITEMS.registerSimpleBlockItem(CrusherTier.GOLD.blockName(), LAVA_CRUSHER_GOLD);
    public static final DeferredItem<BlockItem> LAVA_CRUSHER_DIAMOND_ITEM =
            ITEMS.registerSimpleBlockItem(CrusherTier.DIAMOND.blockName(), LAVA_CRUSHER_DIAMOND);

    // Tiered Lava-Infusers: furnace-shaped machines that process only the mod's infusing
    // recipes (vanilla items -> their Lava-Infused versions), at a tier speed configurable
    // from 100% to 400% (see Config.infuserSpeed). Deliberately slow: the base tier takes
    // 800 ticks per item, so one coal infuses 2 items where a vanilla furnace smelts 8.
    // Properties are a full vanilla-furnace copy (like the Lava-Infused furnaces) so the
    // LIT state lights them at 13 while running.
    public static final DeferredBlock<LavaInfuserBlock> LAVA_INFUSER =
            BLOCKS.register(LavaInfuserTier.BASE.blockName(),
                    id -> new LavaInfuserBlock(LavaInfuserTier.BASE, furnaceProperties(id)));
    public static final DeferredBlock<LavaInfuserBlock> LAVA_INFUSER_IRON =
            BLOCKS.register(LavaInfuserTier.IRON.blockName(),
                    id -> new LavaInfuserBlock(LavaInfuserTier.IRON, furnaceProperties(id)));
    public static final DeferredBlock<LavaInfuserBlock> LAVA_INFUSER_GOLD =
            BLOCKS.register(LavaInfuserTier.GOLD.blockName(),
                    id -> new LavaInfuserBlock(LavaInfuserTier.GOLD, furnaceProperties(id)));
    public static final DeferredBlock<LavaInfuserBlock> LAVA_INFUSER_DIAMOND =
            BLOCKS.register(LavaInfuserTier.DIAMOND.blockName(),
                    id -> new LavaInfuserBlock(LavaInfuserTier.DIAMOND, furnaceProperties(id)));

    public static final DeferredItem<BlockItem> LAVA_INFUSER_ITEM =
            ITEMS.registerSimpleBlockItem(LavaInfuserTier.BASE.blockName(), LAVA_INFUSER);
    public static final DeferredItem<BlockItem> LAVA_INFUSER_IRON_ITEM =
            ITEMS.registerSimpleBlockItem(LavaInfuserTier.IRON.blockName(), LAVA_INFUSER_IRON);
    public static final DeferredItem<BlockItem> LAVA_INFUSER_GOLD_ITEM =
            ITEMS.registerSimpleBlockItem(LavaInfuserTier.GOLD.blockName(), LAVA_INFUSER_GOLD);
    public static final DeferredItem<BlockItem> LAVA_INFUSER_DIAMOND_ITEM =
            ITEMS.registerSimpleBlockItem(LavaInfuserTier.DIAMOND.blockName(), LAVA_INFUSER_DIAMOND);

    // Same EnumMap pattern as the furnaces and crushers: filled in a static block because
    // the entity factory lambdas reference the holders (legal only once the fields are assigned).
    private static final Map<LavaInfuserTier, DeferredHolder<BlockEntityType<?>,
            BlockEntityType<LavaInfuserBlockEntity>>> INFUSER_BE_TYPES = new EnumMap<>(LavaInfuserTier.class);
    private static final Map<LavaInfuserTier, DeferredHolder<MenuType<?>,
            MenuType<LavaInfuserMenu>>> INFUSER_MENU_TYPES = new EnumMap<>(LavaInfuserTier.class);

    static {
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            INFUSER_BE_TYPES.put(tier, BLOCK_ENTITY_TYPES.register(tier.blockName(), () ->
                    new BlockEntityType<LavaInfuserBlockEntity>(
                            (pos, state) -> new LavaInfuserBlockEntity(
                                    INFUSER_BE_TYPES.get(tier).get(), pos, state, tier),
                            Set.of(infuserBlockFor(tier).get()))));
            INFUSER_MENU_TYPES.put(tier, MENUS.register(tier.blockName(), () -> IMenuTypeExtension.create(
                    (containerId, inventory, buf) -> {
                        final BlockPos pos = buf.readBlockPos();
                        final BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
                        if (blockEntity instanceof LavaInfuserBlockEntity infuser) {
                            return new LavaInfuserMenu(containerId, inventory, infuser);
                        }
                        return new LavaInfuserMenu(containerId, inventory, tier);
                    })));
        }
    }

    public static DeferredBlock<LavaInfuserBlock> infuserBlockFor(final LavaInfuserTier tier) {
        return switch (tier) {
            case BASE -> LAVA_INFUSER;
            case IRON -> LAVA_INFUSER_IRON;
            case GOLD -> LAVA_INFUSER_GOLD;
            case DIAMOND -> LAVA_INFUSER_DIAMOND;
        };
    }

    public static DeferredItem<BlockItem> infuserItemFor(final LavaInfuserTier tier) {
        return switch (tier) {
            case BASE -> LAVA_INFUSER_ITEM;
            case IRON -> LAVA_INFUSER_IRON_ITEM;
            case GOLD -> LAVA_INFUSER_GOLD_ITEM;
            case DIAMOND -> LAVA_INFUSER_DIAMOND_ITEM;
        };
    }

    public static BlockEntityType<LavaInfuserBlockEntity> infuserBlockEntityTypeFor(final LavaInfuserTier tier) {
        return INFUSER_BE_TYPES.get(tier).get();
    }

    public static MenuType<LavaInfuserMenu> infuserMenuTypeFor(final LavaInfuserTier tier) {
        return INFUSER_MENU_TYPES.get(tier).get();
    }

    // Filled in the static block below; the entity factory lambdas reference the holders,
    // which is only legal once the fields are being assigned (not in an initializer).
    private static final Map<LavaFurnaceTier, DeferredHolder<BlockEntityType<?>,
            BlockEntityType<LavaFurnaceBlockEntity>>> FURNACE_BE_TYPES = new EnumMap<>(LavaFurnaceTier.class);
    private static final Map<LavaFurnaceTier, DeferredHolder<MenuType<?>,
            MenuType<LavaFurnaceMenu>>> FURNACE_MENU_TYPES = new EnumMap<>(LavaFurnaceTier.class);

    static {
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            FURNACE_BE_TYPES.put(tier, BLOCK_ENTITY_TYPES.register(tier.blockName(), () ->
                    new BlockEntityType<LavaFurnaceBlockEntity>(
                            (pos, state) -> new LavaFurnaceBlockEntity(
                                    FURNACE_BE_TYPES.get(tier).get(), pos, state, tier),
                            Set.of(blockFor(tier).get()))));
            FURNACE_MENU_TYPES.put(tier, MENUS.register(tier.blockName(), () -> IMenuTypeExtension.create(
                    (containerId, inventory, buf) -> {
                        final BlockPos pos = buf.readBlockPos();
                        final BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
                        if (blockEntity instanceof LavaFurnaceBlockEntity furnace) {
                            return new LavaFurnaceMenu(containerId, inventory, furnace);
                        }
                        return new LavaFurnaceMenu(containerId, inventory, tier);
                    })));
        }
    }

    // Same EnumMap pattern as the furnaces: filled in a static block because the entity
    // factory lambdas reference the holders (legal only once the fields are assigned).
    private static final Map<CrusherTier, DeferredHolder<BlockEntityType<?>,
            BlockEntityType<CrusherBlockEntity>>> CRUSHER_BE_TYPES = new EnumMap<>(CrusherTier.class);
    private static final Map<CrusherTier, DeferredHolder<MenuType<?>,
            MenuType<CrusherMenu>>> CRUSHER_MENU_TYPES = new EnumMap<>(CrusherTier.class);

    static {
        for (final CrusherTier tier : CrusherTier.values()) {
            CRUSHER_BE_TYPES.put(tier, BLOCK_ENTITY_TYPES.register(tier.blockName(), () ->
                    new BlockEntityType<CrusherBlockEntity>(
                            (pos, state) -> new CrusherBlockEntity(
                                    CRUSHER_BE_TYPES.get(tier).get(), pos, state, tier),
                            Set.of(crusherBlockFor(tier).get()))));
            CRUSHER_MENU_TYPES.put(tier, MENUS.register(tier.blockName(), () -> IMenuTypeExtension.create(
                    (containerId, inventory, buf) -> {
                        final BlockPos pos = buf.readBlockPos();
                        final BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
                        if (blockEntity instanceof CrusherBlockEntity crusher) {
                            return new CrusherMenu(containerId, inventory, crusher);
                        }
                        return new CrusherMenu(containerId, inventory, tier);
                    })));
        }
    }

    public static DeferredBlock<CrusherBlock> crusherBlockFor(final CrusherTier tier) {
        return switch (tier) {
            case BASE -> LAVA_CRUSHER;
            case IRON -> LAVA_CRUSHER_IRON;
            case GOLD -> LAVA_CRUSHER_GOLD;
            case DIAMOND -> LAVA_CRUSHER_DIAMOND;
        };
    }

    public static DeferredItem<BlockItem> crusherItemFor(final CrusherTier tier) {
        return switch (tier) {
            case BASE -> LAVA_CRUSHER_ITEM;
            case IRON -> LAVA_CRUSHER_IRON_ITEM;
            case GOLD -> LAVA_CRUSHER_GOLD_ITEM;
            case DIAMOND -> LAVA_CRUSHER_DIAMOND_ITEM;
        };
    }

    public static BlockEntityType<CrusherBlockEntity> crusherBlockEntityTypeFor(final CrusherTier tier) {
        return CRUSHER_BE_TYPES.get(tier).get();
    }

    public static MenuType<CrusherMenu> crusherMenuTypeFor(final CrusherTier tier) {
        return CRUSHER_MENU_TYPES.get(tier).get();
    }

    // ---------------------------------------------------------------- Forge Energy content

    // Tiered Lava-Infused Generators: burn any furnace fuel (right-click in, or hopper it
    // in) and emit Forge Energy at 128/256/512/1024 FE/t (doubled per tier, all per-tier
    // config), transferring at 2x that. Lava-Infused Coal gives +50% output and burns 50%
    // longer (both per-tier config). A wrench right-click (or left-click) on a face
    // cycles its energy role (OUTPUT/OFF only — a generator is source-only); the bolt top
    // pulses while burning.
    public static final DeferredBlock<GeneratorBlock> LAVA_GENERATOR =
            BLOCKS.register(GeneratorTier.BASE.blockName(),
                    id -> new GeneratorBlock(GeneratorTier.BASE, feMachineProperties(id)));
    public static final DeferredBlock<GeneratorBlock> LAVA_GENERATOR_IRON =
            BLOCKS.register(GeneratorTier.IRON.blockName(),
                    id -> new GeneratorBlock(GeneratorTier.IRON, feMachineProperties(id)));
    public static final DeferredBlock<GeneratorBlock> LAVA_GENERATOR_GOLD =
            BLOCKS.register(GeneratorTier.GOLD.blockName(),
                    id -> new GeneratorBlock(GeneratorTier.GOLD, feMachineProperties(id)));
    public static final DeferredBlock<GeneratorBlock> LAVA_GENERATOR_DIAMOND =
            BLOCKS.register(GeneratorTier.DIAMOND.blockName(),
                    id -> new GeneratorBlock(GeneratorTier.DIAMOND, feMachineProperties(id)));

    public static final DeferredItem<BlockItem> LAVA_GENERATOR_ITEM =
            ITEMS.registerSimpleBlockItem(GeneratorTier.BASE.blockName(), LAVA_GENERATOR);
    public static final DeferredItem<BlockItem> LAVA_GENERATOR_IRON_ITEM =
            ITEMS.registerSimpleBlockItem(GeneratorTier.IRON.blockName(), LAVA_GENERATOR_IRON);
    public static final DeferredItem<BlockItem> LAVA_GENERATOR_GOLD_ITEM =
            ITEMS.registerSimpleBlockItem(GeneratorTier.GOLD.blockName(), LAVA_GENERATOR_GOLD);
    public static final DeferredItem<BlockItem> LAVA_GENERATOR_DIAMOND_ITEM =
            ITEMS.registerSimpleBlockItem(GeneratorTier.DIAMOND.blockName(), LAVA_GENERATOR_DIAMOND);

    // Tiered Lava-Infused Batteries: persistent FE buffers (256K..2,048K FE, per-tier
    // config) that charge from generators through cables and feed adjacent consumers,
    // cable networks and other batteries from their OUTPUT faces (faces default to
    // IN_OUT; every hop is capped by the transfer rate, so battery chains equalise).
    // The bolt on the sides fills with the buffer (16 blockstate charge stages).
    public static final DeferredBlock<BatteryBlock> LAVA_BATTERY =
            BLOCKS.register(BatteryTier.BASE.blockName(),
                    id -> new BatteryBlock(BatteryTier.BASE, feMachineProperties(id)));
    public static final DeferredBlock<BatteryBlock> LAVA_BATTERY_IRON =
            BLOCKS.register(BatteryTier.IRON.blockName(),
                    id -> new BatteryBlock(BatteryTier.IRON, feMachineProperties(id)));
    public static final DeferredBlock<BatteryBlock> LAVA_BATTERY_GOLD =
            BLOCKS.register(BatteryTier.GOLD.blockName(),
                    id -> new BatteryBlock(BatteryTier.GOLD, feMachineProperties(id)));
    public static final DeferredBlock<BatteryBlock> LAVA_BATTERY_DIAMOND =
            BLOCKS.register(BatteryTier.DIAMOND.blockName(),
                    id -> new BatteryBlock(BatteryTier.DIAMOND, feMachineProperties(id)));

    public static final DeferredItem<BlockItem> LAVA_BATTERY_ITEM =
            ITEMS.registerSimpleBlockItem(BatteryTier.BASE.blockName(), LAVA_BATTERY);
    public static final DeferredItem<BlockItem> LAVA_BATTERY_IRON_ITEM =
            ITEMS.registerSimpleBlockItem(BatteryTier.IRON.blockName(), LAVA_BATTERY_IRON);
    public static final DeferredItem<BlockItem> LAVA_BATTERY_GOLD_ITEM =
            ITEMS.registerSimpleBlockItem(BatteryTier.GOLD.blockName(), LAVA_BATTERY_GOLD);
    public static final DeferredItem<BlockItem> LAVA_BATTERY_DIAMOND_ITEM =
            ITEMS.registerSimpleBlockItem(BatteryTier.DIAMOND.blockName(), LAVA_BATTERY_DIAMOND);

    // Tiered Lava-Infused Energy Cables: conductors carrying 1024..8192 FE/t (doubled
    // per tier, per-tier config); a connected run shares a buffer of 2x transfer rate
    // per cable and spends it toward consumers once per tick while charged. They
    // connect visually and physically to other
    // cables and to any block exposing the FE capability, and cycle a transfer mode
    // (First Found / Round-Robin / Random Fill) with a wrench right-click.
    public static final DeferredBlock<EnergyCableBlock> LAVA_CABLE =
            BLOCKS.register(CableTier.BASE.blockName(),
                    id -> new EnergyCableBlock(CableTier.BASE, cableProperties(id)));
    public static final DeferredBlock<EnergyCableBlock> LAVA_CABLE_IRON =
            BLOCKS.register(CableTier.IRON.blockName(),
                    id -> new EnergyCableBlock(CableTier.IRON, cableProperties(id)));
    public static final DeferredBlock<EnergyCableBlock> LAVA_CABLE_GOLD =
            BLOCKS.register(CableTier.GOLD.blockName(),
                    id -> new EnergyCableBlock(CableTier.GOLD, cableProperties(id)));
    public static final DeferredBlock<EnergyCableBlock> LAVA_CABLE_DIAMOND =
            BLOCKS.register(CableTier.DIAMOND.blockName(),
                    id -> new EnergyCableBlock(CableTier.DIAMOND, cableProperties(id)));

    public static final DeferredItem<BlockItem> LAVA_CABLE_ITEM =
            ITEMS.registerSimpleBlockItem(CableTier.BASE.blockName(), LAVA_CABLE);
    public static final DeferredItem<BlockItem> LAVA_CABLE_IRON_ITEM =
            ITEMS.registerSimpleBlockItem(CableTier.IRON.blockName(), LAVA_CABLE_IRON);
    public static final DeferredItem<BlockItem> LAVA_CABLE_GOLD_ITEM =
            ITEMS.registerSimpleBlockItem(CableTier.GOLD.blockName(), LAVA_CABLE_GOLD);
    public static final DeferredItem<BlockItem> LAVA_CABLE_DIAMOND_ITEM =
            ITEMS.registerSimpleBlockItem(CableTier.DIAMOND.blockName(), LAVA_CABLE_DIAMOND);

    // Same EnumMap pattern as the machines: filled in a static block because the entity
    // factory lambdas reference the holders (legal only once the fields are assigned).
    private static final Map<GeneratorTier, DeferredHolder<BlockEntityType<?>,
            BlockEntityType<GeneratorBlockEntity>>> GENERATOR_BE_TYPES = new EnumMap<>(GeneratorTier.class);
    private static final Map<GeneratorTier, DeferredHolder<MenuType<?>,
            MenuType<GeneratorMenu>>> GENERATOR_MENU_TYPES = new EnumMap<>(GeneratorTier.class);
    private static final Map<BatteryTier, DeferredHolder<BlockEntityType<?>,
            BlockEntityType<BatteryBlockEntity>>> BATTERY_BE_TYPES = new EnumMap<>(BatteryTier.class);
    private static final Map<BatteryTier, DeferredHolder<MenuType<?>,
            MenuType<BatteryMenu>>> BATTERY_MENU_TYPES = new EnumMap<>(BatteryTier.class);
    private static final Map<CableTier, DeferredHolder<BlockEntityType<?>,
            BlockEntityType<EnergyCableBlockEntity>>> CABLE_BE_TYPES = new EnumMap<>(CableTier.class);

    static {
        for (final GeneratorTier tier : GeneratorTier.values()) {
            GENERATOR_BE_TYPES.put(tier, BLOCK_ENTITY_TYPES.register(tier.blockName(), () ->
                    new BlockEntityType<GeneratorBlockEntity>(
                            (pos, state) -> new GeneratorBlockEntity(
                                    GENERATOR_BE_TYPES.get(tier).get(), pos, state, tier),
                            Set.of(generatorBlockFor(tier).get()))));
            GENERATOR_MENU_TYPES.put(tier, MENUS.register(tier.blockName(), () -> IMenuTypeExtension.create(
                    (containerId, inventory, buf) -> {
                        final BlockPos pos = buf.readBlockPos();
                        final BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
                        if (blockEntity instanceof GeneratorBlockEntity generator) {
                            return new GeneratorMenu(containerId, inventory, generator);
                        }
                        return new GeneratorMenu(containerId, inventory, tier);
                    })));
        }
        for (final BatteryTier tier : BatteryTier.values()) {
            BATTERY_BE_TYPES.put(tier, BLOCK_ENTITY_TYPES.register(tier.blockName(), () ->
                    new BlockEntityType<BatteryBlockEntity>(
                            (pos, state) -> new BatteryBlockEntity(
                                    BATTERY_BE_TYPES.get(tier).get(), pos, state, tier),
                            Set.of(batteryBlockFor(tier).get()))));
            BATTERY_MENU_TYPES.put(tier, MENUS.register(tier.blockName(), () -> IMenuTypeExtension.create(
                    (containerId, inventory, buf) -> {
                        final BlockPos pos = buf.readBlockPos();
                        final BlockEntity blockEntity = inventory.player.level().getBlockEntity(pos);
                        if (blockEntity instanceof BatteryBlockEntity battery) {
                            return new BatteryMenu(containerId, inventory, battery);
                        }
                        return new BatteryMenu(containerId, inventory, tier);
                    })));
        }
        for (final CableTier tier : CableTier.values()) {
            CABLE_BE_TYPES.put(tier, BLOCK_ENTITY_TYPES.register(tier.blockName(), () ->
                    new BlockEntityType<EnergyCableBlockEntity>(
                            (pos, state) -> new EnergyCableBlockEntity(
                                    CABLE_BE_TYPES.get(tier).get(), pos, state, tier),
                            Set.of(cableBlockFor(tier).get()))));
        }
    }

    public static DeferredBlock<GeneratorBlock> generatorBlockFor(final GeneratorTier tier) {
        return switch (tier) {
            case BASE -> LAVA_GENERATOR;
            case IRON -> LAVA_GENERATOR_IRON;
            case GOLD -> LAVA_GENERATOR_GOLD;
            case DIAMOND -> LAVA_GENERATOR_DIAMOND;
        };
    }

    public static DeferredItem<BlockItem> generatorItemFor(final GeneratorTier tier) {
        return switch (tier) {
            case BASE -> LAVA_GENERATOR_ITEM;
            case IRON -> LAVA_GENERATOR_IRON_ITEM;
            case GOLD -> LAVA_GENERATOR_GOLD_ITEM;
            case DIAMOND -> LAVA_GENERATOR_DIAMOND_ITEM;
        };
    }

    public static BlockEntityType<GeneratorBlockEntity> generatorBlockEntityTypeFor(final GeneratorTier tier) {
        return GENERATOR_BE_TYPES.get(tier).get();
    }

    public static MenuType<GeneratorMenu> generatorMenuTypeFor(final GeneratorTier tier) {
        return GENERATOR_MENU_TYPES.get(tier).get();
    }

    public static DeferredBlock<BatteryBlock> batteryBlockFor(final BatteryTier tier) {
        return switch (tier) {
            case BASE -> LAVA_BATTERY;
            case IRON -> LAVA_BATTERY_IRON;
            case GOLD -> LAVA_BATTERY_GOLD;
            case DIAMOND -> LAVA_BATTERY_DIAMOND;
        };
    }

    public static DeferredItem<BlockItem> batteryItemFor(final BatteryTier tier) {
        return switch (tier) {
            case BASE -> LAVA_BATTERY_ITEM;
            case IRON -> LAVA_BATTERY_IRON_ITEM;
            case GOLD -> LAVA_BATTERY_GOLD_ITEM;
            case DIAMOND -> LAVA_BATTERY_DIAMOND_ITEM;
        };
    }

    public static BlockEntityType<BatteryBlockEntity> batteryBlockEntityTypeFor(final BatteryTier tier) {
        return BATTERY_BE_TYPES.get(tier).get();
    }

    public static MenuType<BatteryMenu> batteryMenuTypeFor(final BatteryTier tier) {
        return BATTERY_MENU_TYPES.get(tier).get();
    }

    public static DeferredBlock<EnergyCableBlock> cableBlockFor(final CableTier tier) {
        return switch (tier) {
            case BASE -> LAVA_CABLE;
            case IRON -> LAVA_CABLE_IRON;
            case GOLD -> LAVA_CABLE_GOLD;
            case DIAMOND -> LAVA_CABLE_DIAMOND;
        };
    }

    public static DeferredItem<BlockItem> cableItemFor(final CableTier tier) {
        return switch (tier) {
            case BASE -> LAVA_CABLE_ITEM;
            case IRON -> LAVA_CABLE_IRON_ITEM;
            case GOLD -> LAVA_CABLE_GOLD_ITEM;
            case DIAMOND -> LAVA_CABLE_DIAMOND_ITEM;
        };
    }

    public static BlockEntityType<EnergyCableBlockEntity> cableBlockEntityTypeFor(final CableTier tier) {
        return CABLE_BE_TYPES.get(tier).get();
    }

    // The Lava-Infused Wrench: crafted from Lava-Infused Iron Ingots in a Y, it configures
    // FE machine faces and cable routing (right-click or left-click a face), and sneak
    // right-clicks instantly break any FE machine or cable. Registered in the wrench tags
    // (datagen) so other mods' wrenches drive our machines and ours drives theirs.
    public static final DeferredItem<WrenchItem> LAVA_WRENCH =
            ITEMS.register("lava_wrench", () -> new WrenchItem(new Item.Properties()
                    .stacksTo(1)
                    .setId(ResourceKey.create(Registries.ITEM, id("lava_wrench")))));

    // The Lava-Infused Drill (TEST CONTENT — deliberately no crafting recipe yet): mines
    // everything a diamond pickaxe, shovel or axe may mine at our diamond tier's speed,
    // hits for exactly 1 damage, and runs on Forge Energy instead of durability —
    // 100 FE per block broken (+50/efficiency level, +100/fortune level, +200 silk
    // touch, less 10% per unbreaking level to a 40% cap), stored in a 10,000 FE tank
    // refilled through the battery GUI's charge slot (see drill/DrillItem).
    public static final DeferredItem<DrillItem> LAVA_DRILL =
            ITEMS.register("lava_infused_drill", () -> new DrillItem(new Item.Properties()
                    .stacksTo(1)
                    .setId(ResourceKey.create(Registries.ITEM, id("lava_infused_drill")))));

    /** Shared properties for generators and batteries (machine-grade stone/metal body). */
    private static BlockBehaviour.Properties feMachineProperties(final Identifier id) {
        return BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.METAL)
                .strength(3.5F)
                .requiresCorrectToolForDrops()
                .sound(net.minecraft.world.level.block.SoundType.METAL)
                .setId(ResourceKey.create(Registries.BLOCK, id));
    }

    /** Cable properties: lighter body, see-through geometry, same tool requirement. */
    private static BlockBehaviour.Properties cableProperties(final Identifier id) {
        return BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.METAL)
                .strength(2.5F)
                .requiresCorrectToolForDrops()
                .noOcclusion()
                .sound(net.minecraft.world.level.block.SoundType.METAL)
                .setId(ResourceKey.create(Registries.BLOCK, id));
    }

    public static DeferredBlock<LavaFurnaceBlock> blockFor(final LavaFurnaceTier tier) {
        return switch (tier) {
            case BASE -> LAVA_FURNACE;
            case IRON -> LAVA_FURNACE_IRON;
            case GOLD -> LAVA_FURNACE_GOLD;
            case DIAMOND -> LAVA_FURNACE_DIAMOND;
        };
    }

    public static DeferredItem<BlockItem> itemFor(final LavaFurnaceTier tier) {
        return switch (tier) {
            case BASE -> LAVA_FURNACE_ITEM;
            case IRON -> LAVA_FURNACE_IRON_ITEM;
            case GOLD -> LAVA_FURNACE_GOLD_ITEM;
            case DIAMOND -> LAVA_FURNACE_DIAMOND_ITEM;
        };
    }

    public static BlockEntityType<LavaFurnaceBlockEntity> blockEntityTypeFor(final LavaFurnaceTier tier) {
        return FURNACE_BE_TYPES.get(tier).get();
    }

    public static MenuType<LavaFurnaceMenu> menuTypeFor(final LavaFurnaceTier tier) {
        return FURNACE_MENU_TYPES.get(tier).get();
    }

    private static BlockBehaviour.Properties furnaceProperties(final Identifier id) {
        // full vanilla-furnace copy: hardness, sounds, requiresCorrectToolForDrops, and the
        // lightLevel(litBlockEmission(13)) function, which our blocks keep via the shared LIT property
        return BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE)
                .setId(ResourceKey.create(Registries.BLOCK, id));
    }

    private static BlockBehaviour.Properties crusherProperties(final Identifier id) {
        // mirrors the vanilla furnace properties (stone-pickaxe-minable, drop-safe) but is
        // deliberately not ofFullCopy: the furnace copy carries its lit-emission light
        // function, which would throw because our crushers have no LIT property
        return BlockBehaviour.Properties.of()
                .mapColor(net.minecraft.world.level.material.MapColor.METAL)
                .strength(3.5F)
                .requiresCorrectToolForDrops()
                .sound(net.minecraft.world.level.block.SoundType.METAL)
                .setId(ResourceKey.create(Registries.BLOCK, id));
    }

    /** Registry id in this mod's namespace. */
    public static Identifier id(final String path) {
        return Identifier.fromNamespaceAndPath(MODID, path);
    }

    // Creative tab containing every block/item added by this mod. No explicit ordering is
    // declared: NeoForge's tab sorter places unordered mod tabs after all vanilla content
    // tabs (and before the Search/Inventory utility tabs), the usual mod convention.
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LAVA_INFUSED_TAB =
            CREATIVE_MODE_TABS.register("lava_infused_redux", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.lava_infused_redux"))
                    .icon(() -> new ItemStack(LAVA_INFUSED_STONE_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(LAVA_INFUSED_STONE_ITEM.get());
                        output.accept(LAVA_INFUSED_COBBLESTONE_ITEM.get());
                        output.accept(LAVA_INFUSED_DEEPSLATE_ITEM.get());
                        output.accept(LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM.get());
                        output.accept(LAVA_INFUSED_SMOOTH_STONE_ITEM.get());
                        // Lava-Infused materials: ores, then their raw ores/items, then storage
                        // blocks (dusts ride in with the auto-detected dust loop below)
                        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
                            output.accept(oreItemFor(material).get());
                        }
                        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
                            if (material.rawId() != null) {
                                output.accept(rawItemFor(material).get());
                            }
                            output.accept(itemFor(material).get());
                        }
                        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
                            output.accept(storageItemFor(material).get());
                        }
                        output.accept(LAVA_FURNACE_ITEM.get());
                        output.accept(LAVA_FURNACE_IRON_ITEM.get());
                        output.accept(LAVA_FURNACE_GOLD_ITEM.get());
                        output.accept(LAVA_FURNACE_DIAMOND_ITEM.get());
                        for (final CrusherTier tier : CrusherTier.values()) {
                            output.accept(crusherItemFor(tier).get());
                        }
                        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
                            output.accept(infuserItemFor(tier).get());
                        }
                        // Forge Energy machinery: generators, batteries, cables (tier order)
                        for (final GeneratorTier tier : GeneratorTier.values()) {
                            output.accept(generatorItemFor(tier).get());
                        }
                        for (final BatteryTier tier : BatteryTier.values()) {
                            output.accept(batteryItemFor(tier).get());
                        }
                        for (final CableTier tier : CableTier.values()) {
                            output.accept(cableItemFor(tier).get());
                        }
                        // dusts this mod registered itself (auto-detected materials); reused
                        // cross-mod dusts stay in their own mods' tabs
                        DustItems.ourDustItems().forEach(dust -> output.accept(new ItemStack(dust)));
                        // Lava-Infused tools, tier by tier (all five kinds per tier),
                        // then the FE service wrench
                        allToolItems().forEach(tool -> output.accept(new ItemStack(tool)));
                        output.accept(LAVA_WRENCH.get());
                        // test content: the FE-powered drill, still without a recipe
                        output.accept(LAVA_DRILL.get());
                    })
                    .build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public LavaInfusedRedux(IEventBus modEventBus, ModContainer modContainer) {
        // Register the Deferred Registers to the mod event bus so the mod's content gets registered
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        MENUS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);
        FeDataComponents.DATA_COMPONENTS.register(modEventBus);

        // Forge Energy capability registrations for the generators/batteries/cables
        FeCapabilities.registerOn(modEventBus);

        // Wrench interactions with FE machinery: the left-click handler (game bus) and the
        // serverbound "wrench hit" payload (mod bus) — see WrenchInteractions
        WrenchInteractions.registerEventHooks(NeoForge.EVENT_BUS);
        modEventBus.addListener(WrenchInteractions::registerPayloads);

        // The drill's uncharged-mining gate: zero break speed while its FE tank can't
        // cover the block's cost (game bus, both sides) — see DrillInteractions
        NeoForge.EVENT_BUS.addListener(DrillInteractions::onBreakSpeed);

        // /lavaconfig: every config option addressable from chat (game bus), plus the
        // payload that pushes live changes to clients (mod bus) — see ModCommands
        NeoForge.EVENT_BUS.addListener(ModCommands::register);
        modEventBus.addListener(ModCommands::registerPayloads);

        // Auto raw-ore dust support: dust items get registered once every mod's item
        // registrations are in (see DustItems), and their crushing/smelting recipe JSONs are
        // injected on every datapack recipe load (see DustRecipeJsons).
        DustItems.registerOn(modEventBus);
        DustRecipeJsons.registerOn(NeoForge.EVENT_BUS);

        // 26.1 syncs no recipe objects to clients by default (display data only); NeoForge
        // sends the full recipes of only the types we opt into here, which the JEI plugin
        // reads back to fill the Crushing and Infusing categories
        NeoForge.EVENT_BUS.addListener(LavaInfusedRedux::onDatapackSync);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // Hook up datagen providers (GatherDataEvent listeners on the mod bus)
        ModDataGenerators.register(modEventBus);

        // In-world regression tests for machine placement (see ModGameTests); the event
        // only fires in dev/gameTest runs, so production stays untouched.
        if (GameTestHooks.isGametestEnabled()) {
            modEventBus.addListener(ModGameTests::register);
        }
    }

    /**
     * 26.1's vanilla client never receives recipe objects — only display data — so
     * NeoForge sends the real recipes of exactly the recipe types a mod opts into on
     * this event (fires on join and on every datapack reload). Our JEI plugin listens
     * for the resulting {@code RecipesReceivedEvent} to fill the Crushing and Infusing
     * categories, so both custom types must be opted into here; without this, the two
     * categories sit empty no matter how often the player runs /jei reload.
     */
    private static void onDatapackSync(final OnDatapackSyncEvent event) {
        event.sendRecipes(CRUSHING.get(), INFUSING.get());
    }

    // Copies all vanilla block behaviour (hardness, resistance, map colour, tool requirements,
    // sounds...) and adds the light level 4 lava glow on top.
    private static BlockBehaviour.Properties glowingCopy(Block vanilla) {
        return BlockBehaviour.Properties.ofFullCopy(vanilla).lightLevel(state -> 4);
    }
}
