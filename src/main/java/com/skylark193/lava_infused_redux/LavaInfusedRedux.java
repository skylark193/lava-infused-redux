package com.skylark193.lava_infused_redux;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.skylark193.lava_infused_redux.datagen.ModDataGenerators;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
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

    public static final DeferredItem<BlockItem> LAVA_INFUSED_STONE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_stone", LAVA_INFUSED_STONE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_COBBLESTONE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_cobblestone", LAVA_INFUSED_COBBLESTONE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_DEEPSLATE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_deepslate", LAVA_INFUSED_DEEPSLATE);
    public static final DeferredItem<BlockItem> LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM =
            ITEMS.registerSimpleBlockItem("lava_infused_cobbled_deepslate", LAVA_INFUSED_COBBLED_DEEPSLATE);

    // Creative tab containing every block/item added by this mod, placed next to the
    // Building Blocks tab.
    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> LAVA_INFUSED_TAB =
            CREATIVE_MODE_TABS.register("lava_infused_redux", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.lava_infused_redux"))
                    .withTabsBefore(CreativeModeTabs.BUILDING_BLOCKS)
                    .icon(() -> new ItemStack(LAVA_INFUSED_STONE_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(LAVA_INFUSED_STONE_ITEM.get());
                        output.accept(LAVA_INFUSED_COBBLESTONE_ITEM.get());
                        output.accept(LAVA_INFUSED_DEEPSLATE_ITEM.get());
                        output.accept(LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM.get());
                    })
                    .build());

    // The constructor for the mod class is the first code that is run when your mod is loaded.
    // FML will recognize some parameter types like IEventBus or ModContainer and pass them in automatically.
    public LavaInfusedRedux(IEventBus modEventBus, ModContainer modContainer) {
        // Register the Deferred Registers to the mod event bus so the mod's content gets registered
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        // Register our mod's ModConfigSpec so that FML can create and load the config file for us
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);

        // Hook up datagen providers (GatherDataEvent listeners on the mod bus)
        ModDataGenerators.register(modEventBus);
    }

    // Copies all vanilla block behaviour (hardness, resistance, map colour, tool requirements,
    // sounds...) and adds the light level 4 lava glow on top.
    private static BlockBehaviour.Properties glowingCopy(Block vanilla) {
        return BlockBehaviour.Properties.ofFullCopy(vanilla).lightLevel(state -> 4);
    }
}
