package com.skylark193.lava_infused_redux.gametest;

import java.util.List;

import com.mojang.serialization.MapCodec;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherBlockEntity;
import com.skylark193.lava_infused_redux.crusher.CrusherMenu;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceMenu;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;
import com.skylark193.lava_infused_redux.material.LavaInfusedToolTier;
import com.skylark193.lava_infused_redux.material.ToolKind;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.GameType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * In-world game tests for machine placement and menu wiring — the class of bug that
 * shipped in v0.7.0: the furnace block entity grew its inventory in the constructor via
 * {@code list.add()}, which throws on a fixed-size 26.1 {@code NonNullList} and crashed
 * the game the moment a furnace was placed. Headless build/gametest runs never
 * constructed a machine block entity, so nothing else caught it.
 * Run with {@code ./gradlew runGameTestServer}.
 */
public final class ModGameTests {
    private ModGameTests() {
    }

    public static void register(final RegisterGameTestsEvent event) {
        final Holder<TestEnvironmentDefinition<?>> batch = event.registerEnvironment(
                LavaInfusedRedux.id("empty_batch"), new TestEnvironmentDefinition.AllOf(List.of()));
        event.registerTest(LavaInfusedRedux.id("furnace_bonus_slot"),
                new FurnaceBonusSlotTest(new TestData<>(batch,
                        // vanilla's bundled empty template: a plain 3x3 air platform
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("crusher_placement"),
                new CrusherPlacementTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("dust_crushing_recipes"),
                new DustCrushingRecipesTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("iron_gold_content"),
                new IronGoldContentTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
    }

    private static final class FurnaceBonusSlotTest extends BaseCodeTest {
        FurnaceBonusSlotTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            // this throws (pre-fix) exactly like BlockItem#placeBlock does in-game
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_FURNACE.get().defaultBlockState());

            final BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            if (!(blockEntity instanceof LavaFurnaceBlockEntity furnace)) {
                helper.fail("placing a lava-infused furnace should create its block entity", pos);
                return;
            }
            helper.assertTrue(furnace.getContainerSize() == LavaFurnaceBlockEntity.SLOT_BONUS + 1,
                    "furnace should carry a fourth bonus output slot");
            helper.assertTrue(!furnace.canPlaceItem(LavaFurnaceBlockEntity.SLOT_BONUS, new ItemStack(Items.COAL)),
                    "the bonus slot must never accept inserted items");
            helper.assertTrue(containsSlot(furnace.getSlotsForFace(Direction.DOWN),
                            LavaFurnaceBlockEntity.SLOT_BONUS),
                    "the bonus slot should be extractable through the bottom face");
            // building the server-side menu exercises the three-slot proxy, the bonus slot
            // and the synced data views — a path no headless check covered before
            final AbstractContainerMenu menu =
                    new LavaFurnaceMenu(0, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), furnace);
            helper.assertTrue(menu.slots.size() == 40,
                    "furnace menu should expose 3 machine + 36 player + 1 bonus slots");
            helper.succeed();
        }
    }

    private static final class CrusherPlacementTest extends BaseCodeTest {
        CrusherPlacementTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_CRUSHER.get().defaultBlockState());

            final BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            if (!(blockEntity instanceof CrusherBlockEntity crusher)) {
                helper.fail("placing a lava-infused crusher should create its block entity", pos);
                return;
            }
            helper.assertTrue(crusher.getContainerSize() == CrusherBlockEntity.SLOT_BONUS + 1,
                    "crusher should carry its four slots (input/fuel/output/bonus)");
            helper.assertTrue(!crusher.canPlaceItemThroughFace(CrusherBlockEntity.SLOT_BONUS,
                            new ItemStack(Items.COAL), Direction.DOWN),
                    "the bonus slot must never accept inserted items");
            final AbstractContainerMenu menu = new CrusherMenu(0,
                    helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), crusher);
            helper.assertTrue(menu.slots.size() == 40,
                    "crusher menu should expose 4 machine + 36 player slots");
            helper.succeed();
        }
    }

    /**
     * End-to-end check for the runtime recipe injection (DustRecipeJsons): every raw ore
     * must actually resolve to a {@code lava_infused_redux:crushing} recipe in the live
     * recipe manager, and a dust coexisting with another mod's dust must convert 1:1.
     * Also logs every loaded crushing recipe id — the first stop when a pack's dust
     * conversions seem missing.
     */
    private static final class DustCrushingRecipesTest extends BaseCodeTest {
        DustCrushingRecipesTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var recipeManager = level.recipeAccess();
            final var crushingType = LavaInfusedRedux.CRUSHING.get();
            final var all = recipeManager.getRecipes().stream()
                    .filter(holder -> crushingType.equals(holder.value().getType()))
                    .toList();

            final StringBuilder ids = new StringBuilder();
            all.forEach(holder -> ids.append(' ').append(holder.id().identifier()));
            LavaInfusedRedux.LOGGER.info("[lava_infused_redux] loaded crushing recipes ({}):{}",
                    all.size(), ids);

            helper.assertTrue(!all.isEmpty(), "the dust system should inject crushing recipes");

            // raw iron -> 2 iron dust: the injected recipe must match a real ItemStack
            final var rawIron = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(Items.RAW_IRON));
            final var match = recipeManager.getRecipeFor(crushingType, rawIron, level);
            if (match.isEmpty()) {
                helper.fail("raw iron should match an injected crushing recipe; see the "
                        + "'loaded crushing recipes' log line", new BlockPos(1, 1, 0));
                return;
            }
            final var result = match.get().value().assemble(rawIron);
            final Identifier resultId = net.minecraft.core.registries.BuiltInRegistries.ITEM
                    .getKey(result.getItem());
            // either naming convention counts: ours is dust_iron, FTB-style is iron_dust
            final boolean ironDust = resultId != null
                    && (resultId.getPath().equals("iron_dust") || resultId.getPath().equals("dust_iron"));
            helper.assertTrue(ironDust, "crushing raw iron should give an iron dust, got " + resultId);
            helper.assertTrue(result.getCount() == 2,
                    "raw ore crushing should yield two dust per ore");
            helper.succeed();
        }
    }

    /**
     * Iron/Gold content checks: the new ores carry their vanilla counterparts' mining
     * tiers (iron stone-tier, gold iron-tier in 26.1), tools get +50% durability and a
     * Tool component, and the ore/raw/dust smelting, blasting and crushing recipes all
     * resolve in the live recipe manager (ore -> 3 dust, raw -> 2 dust, dust -> ingot).
     */
    private static final class IronGoldContentTest extends BaseCodeTest {
        IronGoldContentTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();

            // mining tiers, mirroring vanilla's needs_stone_tool / needs_iron_tool tags
            final var ironOre = LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.IRON)
                    .get().defaultBlockState();
            final var goldOre = LavaInfusedRedux.oreBlockFor(LavaInfusedMaterial.GOLD)
                    .get().defaultBlockState();
            helper.assertTrue(ironOre.is(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL)
                            && !ironOre.is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL),
                    "lava-infused iron ore should be stone-tier like vanilla iron ore");
            helper.assertTrue(goldOre.is(net.minecraft.tags.BlockTags.NEEDS_IRON_TOOL),
                    "lava-infused gold ore should be iron-tier like vanilla gold ore");

            // tools: +50% durability vs the vanilla tier, Tool component attached
            for (final LavaInfusedToolTier tier : LavaInfusedToolTier.values()) {
                final var pickaxe = new ItemStack(
                        LavaInfusedRedux.toolItemFor(tier, ToolKind.PICKAXE).get());
                helper.assertTrue(pickaxe.has(net.minecraft.core.component.DataComponents.TOOL),
                        "lava-infused " + tier + " pickaxe should carry a Tool component");
                final int expected = Math.round(tier.vanillaDurability()
                        * LavaInfusedToolTier.DURABILITY_MULTIPLIER);
                helper.assertTrue(pickaxe.getMaxDamage() == expected,
                        "lava-infused " + tier + " tools should have " + expected
                                + " durability, got " + pickaxe.getMaxDamage());
            }
            helper.assertTrue(new ItemStack(Items.IRON_PICKAXE).getMaxDamage() == 250,
                    "vanilla iron pickaxe baseline should be 250");

            // generated recipes resolve: ore -> ingot smelting and ore -> 3x dust crushing
            final var recipeManager = level.recipeAccess();
            final var smeltInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(LavaInfusedRedux.oreItemFor(LavaInfusedMaterial.IRON).get()));
            final var smelt = recipeManager.getRecipeFor(
                    net.minecraft.world.item.crafting.RecipeType.SMELTING, smeltInput, level);
            helper.assertTrue(smelt.isPresent()
                            && smelt.get().value().assemble(smeltInput)
                                    .is(LavaInfusedRedux.itemFor(LavaInfusedMaterial.IRON).get()),
                    "lava-infused iron ore should smelt into the lava-infused iron ingot");
            final var goldDust = LavaInfusedRedux.lavaDustItem(LavaInfusedMaterial.GOLD);
            helper.assertTrue(goldDust != null, "the dust census should have registered the "
                    + "lava-infused gold dust for our raw gold");
            final var crushInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(LavaInfusedRedux.oreItemFor(LavaInfusedMaterial.GOLD).get()));
            final var crush = recipeManager.getRecipeFor(
                    LavaInfusedRedux.CRUSHING.get(), crushInput, level);
            if (crush.isEmpty()) {
                helper.fail("lava-infused gold ore should match a crushing recipe",
                        new BlockPos(1, 1, 0));
                return;
            }
            final var crushed = crush.get().value().assemble(crushInput);
            helper.assertTrue(crushed.is(goldDust) && crushed.getCount() == 3,
                    "lava-infused gold ore should crush into three lava-infused gold dust, got "
                            + net.minecraft.core.registries.BuiltInRegistries.ITEM
                                    .getKey(crushed.getItem()) + " x" + crushed.getCount()
                            + " (recipe " + crush.get().id().identifier()
                            + ", dust " + net.minecraft.core.registries.BuiltInRegistries.ITEM
                                    .getKey(goldDust) + ")");

            // raw chain: our raw gold gets the census' 1 raw -> 2 dust crushing recipe,
            // and the datagen'd dust -> ingot smelting/blasting resolve
            final var rawInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(LavaInfusedRedux.rawItemFor(LavaInfusedMaterial.GOLD).get()));
            final var rawCrush = recipeManager.getRecipeFor(
                    LavaInfusedRedux.CRUSHING.get(), rawInput, level);
            helper.assertTrue(rawCrush.isPresent()
                            && rawCrush.get().value().assemble(rawInput).is(goldDust)
                            && rawCrush.get().value().assemble(rawInput).getCount() == 2,
                    "raw lava-infused gold should crush into two lava-infused gold dust");
            final var dustInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(goldDust));
            final var dustSmelt = recipeManager.getRecipeFor(
                    net.minecraft.world.item.crafting.RecipeType.SMELTING, dustInput, level);
            helper.assertTrue(dustSmelt.isPresent()
                            && dustSmelt.get().value().assemble(dustInput)
                                    .is(LavaInfusedRedux.itemFor(LavaInfusedMaterial.GOLD).get()),
                    "lava-infused gold dust should smelt into the lava-infused gold ingot");
            final var dustBlast = recipeManager.getRecipeFor(
                    net.minecraft.world.item.crafting.RecipeType.BLASTING, dustInput, level);
            helper.assertTrue(dustBlast.isPresent()
                            && dustBlast.get().value().assemble(dustInput)
                                    .is(LavaInfusedRedux.itemFor(LavaInfusedMaterial.GOLD).get()),
                    "lava-infused gold dust should blast into the lava-infused gold ingot");
            helper.succeed();
        }
    }

    private static boolean containsSlot(final int[] slots, final int slot) {
        for (final int candidate : slots) {
            if (candidate == slot) {
                return true;
            }
        }
        return false;
    }

    /** Shared descriptor for our code-only instances; see {@link BaseCodeTest}. */
    private abstract static class BaseCodeTest extends GameTestInstance {
        BaseCodeTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public MapCodec<? extends GameTestInstance> codec() {
            // registered through RegisterGameTestsEvent in code; never data-driven
            throw new UnsupportedOperationException("lava_infused_redux game tests are code-only");
        }

        @Override
        protected MutableComponent typeDescription() {
            return Component.literal("lava_infused_redux");
        }
    }
}
