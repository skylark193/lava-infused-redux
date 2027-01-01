package com.skylark193.lava_infused_redux.gametest;

import java.util.List;
import java.util.Objects;

import com.mojang.serialization.MapCodec;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherBlockEntity;
import com.skylark193.lava_infused_redux.crusher.CrusherMenu;
import com.skylark193.lava_infused_redux.fe.BatteryBlockEntity;
import com.skylark193.lava_infused_redux.fe.BatteryMenu;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.CableTransferMode;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlock;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlockEntity;
import com.skylark193.lava_infused_redux.fe.EnergyIoMode;
import com.skylark193.lava_infused_redux.fe.FeDataComponents;
import com.skylark193.lava_infused_redux.fe.GeneratorBlockEntity;
import com.skylark193.lava_infused_redux.fe.GeneratorMenu;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceMenu;
import com.skylark193.lava_infused_redux.infuser.InfusingRecipe;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserBlockEntity;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserMenu;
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
        event.registerTest(LavaInfusedRedux.id("infuser_content"),
                new InfuserContentTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        // the run() below ticks the machine through a real 800-tick infusion
                        1000, 0, true)));
        event.registerTest(LavaInfusedRedux.id("fe_chain"),
                new FeChainTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("fe_battery_anti_loop"),
                new FeBatteryAntiLoopTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("fe_menus_persistence"),
                new FeMenusPersistenceTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("fe_in_out_faces"),
                new FeInOutFacesTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("fe_cable_network"),
                new FeCableNetworkTest(new TestData<>(batch,
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
        event.registerTest(LavaInfusedRedux.id("fe_cable_connections"),
                new FeCableConnectionsTest(new TestData<>(batch,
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

    /**
     * Infuser content checks: placement builds the block entity with its bonus slot and
     * the menu's synced data (40 slots), infusing recipes resolve (vanilla iron ingot →
     * Lava-Infused iron ingot at 800 ticks / 2-per-coal), and the Lava-Infused Smooth Stone
     * smelt resolves. Guards the whole infuser feature against the registration/machinery
     * mistakes the furnace tests already guard against.
     */
    private static final class InfuserContentTest extends BaseCodeTest {
        InfuserContentTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();

            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_INFUSER.get().defaultBlockState());
            final BlockEntity blockEntity = level.getBlockEntity(helper.absolutePos(pos));
            if (!(blockEntity instanceof LavaInfuserBlockEntity infuser)) {
                helper.fail("placing a Lava-Infuser should create its block entity", pos);
                return;
            }
            helper.assertTrue(infuser.getContainerSize() == LavaInfuserBlockEntity.SLOT_BONUS + 1,
                    "infuser should carry a fourth bonus output slot");
            helper.assertTrue(!infuser.canPlaceItem(LavaInfuserBlockEntity.SLOT_BONUS, new ItemStack(Items.COAL)),
                    "the infuser bonus slot must never accept inserted items");
            final AbstractContainerMenu menu = new LavaInfuserMenu(
                    0, helper.makeMockPlayer(GameType.SURVIVAL).getInventory(), infuser);
            helper.assertTrue(menu.slots.size() == 40,
                    "infuser menu should expose 3 machine + 36 player + 1 bonus slots");

            // infusing recipes resolve: vanilla iron ingot -> Lava-Infused iron ingot
            final var recipeManager = level.recipeAccess();
            final var infusingType = LavaInfusedRedux.INFUSING.get();
            final var infuseInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(Items.IRON_INGOT));
            final var infuse = recipeManager.getRecipeFor(infusingType, infuseInput, level);
            if (infuse.isEmpty()) {
                helper.fail("a vanilla iron ingot should match an infusing recipe", pos);
                return;
            }
            helper.assertTrue(infuse.get().value().assemble(infuseInput)
                            .is(LavaInfusedRedux.itemFor(LavaInfusedMaterial.IRON).get()),
                    "infusing an iron ingot should give the Lava-Infused iron ingot");
            helper.assertTrue(infuse.get().value().cookingTime() == InfusingRecipe.DEFAULT_COOKING_TIME,
                    "infusing recipes should take 800 ticks (2 per coal at base speed)");

            // an infuser must NOT accept standard smelting: an ore only resolves in SMELTING,
            // never in INFUSING
            final var oreInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(LavaInfusedRedux.oreItemFor(LavaInfusedMaterial.IRON).get()));
            helper.assertTrue(recipeManager.getRecipeFor(infusingType, oreInput, level).isEmpty(),
                    "an infusing machine should never match a smelting-only ingredient");

            // Lava-Infused Smooth Stone smelt resolves from Lava-Infused Stone
            final var smoothInput = new net.minecraft.world.item.crafting.SingleRecipeInput(
                    new ItemStack(LavaInfusedRedux.LAVA_INFUSED_STONE.get()));
            final var smooth = recipeManager.getRecipeFor(
                    net.minecraft.world.item.crafting.RecipeType.SMELTING, smoothInput, level);
            helper.assertTrue(smooth.isPresent()
                            && smooth.get().value().assemble(smoothInput)
                                    .is(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE_ITEM.get()),
                    "Lava-Infused Stone should smelt into Lava-Infused Smooth Stone");

            // run a real infusion on the tick loop: one coal (1600 fuel-ticks, adjusted
            // 1:1 at base speed) powers exactly 2 infusions (1600 * 100/100 / 800 == 2),
            // so the first Lava-Infused iron ingot must appear inside the 1000-tick
            // budget. The input-consumption half is the regression guard: vanilla's
            // burn() shrinks the input, and a clone that forgets it would infuse one
            // ingot forever.
            infuser.setItem(LavaInfuserBlockEntity.SLOT_INPUT, new ItemStack(Items.IRON_INGOT), false);
            infuser.setItem(LavaInfuserBlockEntity.SLOT_FUEL, new ItemStack(Items.COAL), false);
            helper.succeedWhen(() -> {
                helper.assertContainerContains(pos, LavaInfusedRedux.itemFor(LavaInfusedMaterial.IRON).get());
                helper.assertTrue(infuser.countItem(Items.IRON_INGOT) == 0,
                        "an infusion must consume exactly one input, not run on it forever");
            });
        }
    }

    /**
     * Forge Energy chain check: a base generator fed coal must push energy through a base
     * cable into a base battery (all default face modes) within the tick budget. Covers
     * capability registration, the generator's burn/push loop, the cable's zero-buffer
     * forwarding, and the battery's accepting face in one live end-to-end run.
     */
    private static final class FeChainTest extends BaseCodeTest {
        FeChainTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos generatorPos = new BlockPos(0, 1, 0);
            final BlockPos cablePos = new BlockPos(1, 1, 0);
            final BlockPos batteryPos = new BlockPos(2, 1, 0);
            helper.setBlock(generatorPos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(cablePos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(batteryPos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());

            final var level = helper.getLevel();
            final var generator = level.getBlockEntity(helper.absolutePos(generatorPos));
            final var battery = level.getBlockEntity(helper.absolutePos(batteryPos));
            if (!(generator instanceof GeneratorBlockEntity generatorEntity)
                    || !(battery instanceof BatteryBlockEntity batteryEntity)) {
                helper.fail("placing a generator/cable/battery should create their block entities",
                        batteryPos);
                return;
            }
            generatorEntity.setFuelForTesting(new ItemStack(Items.COAL));
            helper.succeedWhen(() -> helper.assertTrue(batteryEntity.getEnergyStored() > 0,
                    "energy should flow generator -> cable -> battery (stored after "
                            + "a burning coal: " + batteryEntity.getEnergyStored() + " FE)"));
        }
    }

    /**
     * Anti-looping guard: a charged battery with its cable-facing side set to OUTPUT must
     * never push into the cable or the second battery behind it, and must not drain. Two
     * batteries can share a network, but one can never charge the other — the loop-free
     * rule that keeps cable rings and battery banks stable.
     */
    private static final class FeBatteryAntiLoopTest extends BaseCodeTest {
        FeBatteryAntiLoopTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos sourcePos = new BlockPos(0, 1, 0);
            final BlockPos cablePos = new BlockPos(1, 1, 0);
            final BlockPos targetPos = new BlockPos(2, 1, 0);
            helper.setBlock(sourcePos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(cablePos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(targetPos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());

            final var level = helper.getLevel();
            final var source = level.getBlockEntity(helper.absolutePos(sourcePos));
            final var target = level.getBlockEntity(helper.absolutePos(targetPos));
            if (!(source instanceof BatteryBlockEntity sourceEntity)
                    || !(target instanceof BatteryBlockEntity targetEntity)) {
                helper.fail("placing batteries should create their block entities", targetPos);
                return;
            }
            sourceEntity.cycleIoMode(Direction.EAST); // INPUT -> OUTPUT, facing the cable
            sourceEntity.setEnergyForTesting(10_000);

            // let the source run many push attempts (base transfer is 256 FE/t, so 40
            // ticks would be ~10k FE if the anti-loop rule were broken), then assert
            // nothing moved
            final int[] checks = {0};
            helper.succeedWhen(() -> {
                if (++checks[0] < 4) { // succeedWhen retries every 10 ticks
                    helper.fail("waiting for the battery to attempt pushes");
                    return;
                }
                helper.assertTrue(targetEntity.getEnergyStored() == 0,
                        "a battery must never feed a cable or another battery (received "
                                + targetEntity.getEnergyStored() + " FE)");
                helper.assertTrue(sourceEntity.getEnergyStored() == 10_000,
                        "a battery facing a cable must not drain (lost "
                                + (10_000 - sourceEntity.getEnergyStored()) + " FE)");
            });
        }
    }

    /**
     * Generator/battery GUI wiring and break-persistence: both menus construct against a
     * live block entity with 37 slots (1 machine + 36 player), the face-button
     * clickMenuButton path cycles the real block entity, and the FE + face-config
     * components are collected on break and re-applied on placement (the exact vanilla
     * shulker-box path our BlockItem placement rides on).
     */
    private static final class FeMenusPersistenceTest extends BaseCodeTest {
        FeMenusPersistenceTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos batteryPos = new BlockPos(1, 1, 0);
            final BlockPos generatorPos = new BlockPos(2, 1, 0);
            final BlockPos rePlacePos = new BlockPos(3, 1, 0);
            helper.setBlock(batteryPos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(generatorPos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE)
                    .get().defaultBlockState());

            final var level = helper.getLevel();
            final var battery = level.getBlockEntity(helper.absolutePos(batteryPos));
            final var generator = level.getBlockEntity(helper.absolutePos(generatorPos));
            if (!(battery instanceof BatteryBlockEntity batteryEntity)
                    || !(generator instanceof GeneratorBlockEntity generatorEntity)) {
                helper.fail("placing a battery/generator should create their block entities",
                        generatorPos);
                return;
            }

            batteryEntity.setEnergyForTesting(12_345);
            batteryEntity.cycleIoMode(Direction.UP); // INPUT -> OUTPUT
            batteryEntity.cycleIoMode(Direction.UP); // OUTPUT -> IN_OUT

            final var player = helper.makeMockPlayer(GameType.SURVIVAL);
            final BatteryMenu batteryMenu =
                    new BatteryMenu(0, player.getInventory(), batteryEntity);
            helper.assertTrue(batteryMenu.slots.size() == 37,
                    "battery menu should expose 1 charge + 36 player slots");
            helper.assertTrue(batteryMenu.faceMode(Direction.UP) == EnergyIoMode.IN_OUT,
                    "the synced face config should show the cycled In/Out mode");
            helper.assertTrue(batteryMenu.getEnergyStored() == 12_345,
                    "the menu's data slice should read the battery's stored FE");

            // face buttons: clickMenuButton(id) cycles the real block entity's face
            helper.assertTrue(batteryMenu.clickMenuButton(player,
                            BatteryMenu.FACE_BUTTON_BASE + Direction.NORTH.ordinal()),
                    "face button ids 1..6 must be accepted by the battery menu");
            helper.assertTrue(batteryEntity.ioMode(Direction.NORTH) == EnergyIoMode.OUTPUT,
                    "the north face should have cycled INPUT -> OUTPUT via the GUI button");

            final GeneratorMenu generatorMenu =
                    new GeneratorMenu(0, player.getInventory(), generatorEntity);
            helper.assertTrue(generatorMenu.slots.size() == 37,
                    "generator menu should expose 1 fuel + 36 player slots");
            helper.assertTrue(generatorMenu.faceMode(Direction.DOWN) == EnergyIoMode.OUTPUT,
                    "generator faces default to OUTPUT");
            helper.assertTrue(generatorMenu.clickMenuButton(player,
                            GeneratorMenu.FACE_BUTTON_BASE + Direction.DOWN.ordinal()),
                    "face button ids 1..6 must be accepted by the generator menu");
            helper.assertTrue(generatorEntity.ioMode(Direction.DOWN) == EnergyIoMode.IN_OUT,
                    "the down face should have cycled OUTPUT -> IN_OUT via the GUI button");

            // break capture: exactly the two FE components ride on the block entity's
            // collected component map (never slot items)
            final var components = batteryEntity.collectComponents();
            helper.assertTrue(Objects.equals(components.get(FeDataComponents.FE_ENERGY.get()), 12_345),
                    "the drop should carry the battery's stored FE");
            helper.assertTrue(Objects.equals(components.get(FeDataComponents.FE_IO.get()),
                            EnergyIoMode.pack(new EnergyIoMode[]{
                                    // Direction.ordinal order: DOWN, UP, NORTH, SOUTH, WEST, EAST
                                    EnergyIoMode.INPUT, EnergyIoMode.IN_OUT, EnergyIoMode.OUTPUT,
                                    EnergyIoMode.INPUT, EnergyIoMode.INPUT, EnergyIoMode.INPUT})),
                    "the drop should carry the battery's face config");

            // placement restore: applyComponentsFromItemStack (what BlockItem#place calls)
            // puts energy and faces back on a fresh block entity
            helper.setBlock(rePlacePos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());
            if (!(level.getBlockEntity(helper.absolutePos(rePlacePos))
                    instanceof BatteryBlockEntity freshBattery)) {
                helper.fail("placing a battery should create its block entity", rePlacePos);
                return;
            }
            final var carried = new ItemStack(
                    LavaInfusedRedux.batteryItemFor(BatteryTier.BASE).get());
            carried.set(FeDataComponents.FE_ENERGY.get(), 777);
            carried.set(FeDataComponents.FE_IO.get(),
                    EnergyIoMode.pack(new EnergyIoMode[]{
                            EnergyIoMode.IN_OUT, EnergyIoMode.INPUT, EnergyIoMode.INPUT,
                            EnergyIoMode.INPUT, EnergyIoMode.INPUT, EnergyIoMode.INPUT}));
            freshBattery.applyComponentsFromItemStack(carried);
            helper.assertTrue(freshBattery.getEnergyStored() == 777,
                    "placing a charged drop should restore its FE");
            helper.assertTrue(freshBattery.ioMode(Direction.DOWN) == EnergyIoMode.IN_OUT,
                    "placing a configured drop should restore the face config");
            helper.succeed();
        }
    }

    /**
     * In/Out face safeguards: an IN_OUT face both accepts pushes and allows extraction,
     * an INPUT face refuses extraction, and OFF exposes no handler at all. The cycle
     * order is In → Out → In/Out → Off.
     */
    private static final class FeInOutFacesTest extends BaseCodeTest {
        FeInOutFacesTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos batteryPos = new BlockPos(1, 1, 0);
            helper.setBlock(batteryPos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());
            final var level = helper.getLevel();
            if (!(level.getBlockEntity(helper.absolutePos(batteryPos))
                    instanceof BatteryBlockEntity battery)) {
                helper.fail("placing a battery should create its block entity", batteryPos);
                return;
            }

            // INPUT -> OUTPUT -> IN_OUT on east
            battery.cycleIoMode(Direction.EAST);
            battery.cycleIoMode(Direction.EAST);
            helper.assertTrue(battery.ioMode(Direction.EAST) == EnergyIoMode.IN_OUT,
                    "two cycles from INPUT must land on IN_OUT");
            final var ioFace = battery.getEnergyHandler(Direction.EAST);
            if (ioFace == null) {
                helper.fail("an IN_OUT face must expose an energy handler", batteryPos);
                return;
            }
            final int inserted;
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.open(null)) {
                inserted = ioFace.insert(100, tx);
                tx.commit();
            }
            helper.assertTrue(inserted == 100,
                    "an IN_OUT face accepts pushed energy (inserted " + inserted + ")");
            final int extracted;
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.open(null)) {
                extracted = ioFace.extract(100, tx);
                tx.commit();
            }
            helper.assertTrue(extracted == 100,
                    "an IN_OUT face lets neighbours extract (extracted " + extracted + ")");
            helper.assertTrue(battery.getEnergyStored() == 0,
                    "insert-then-extract through one IN_OUT face must net to zero");

            // a default INPUT face refuses extraction
            final var inFace = battery.getEnergyHandler(Direction.WEST);
            if (inFace == null) {
                helper.fail("an INPUT face must expose an energy handler", batteryPos);
                return;
            }
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.open(null)) {
                helper.assertTrue(inFace.extract(100, tx) == 0,
                        "an INPUT face must never hand energy out");
            }

            // OFF (three cycles from INPUT) exposes nothing
            battery.cycleIoMode(Direction.DOWN);
            battery.cycleIoMode(Direction.DOWN);
            battery.cycleIoMode(Direction.DOWN);
            helper.assertTrue(battery.ioMode(Direction.DOWN) == EnergyIoMode.OFF,
                    "three cycles from INPUT must land on OFF");
            helper.assertTrue(battery.getEnergyHandler(Direction.DOWN) == null,
                    "an OFF face must expose no energy handler");
            helper.succeed();
        }
    }

    /**
     * Cable routing is per-network: cycling the mode on one cable switches every cable
     * in the connected run, and a cable placed against that run starts with its mode.
     */
    private static final class FeCableNetworkTest extends BaseCodeTest {
        FeCableNetworkTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos[] run = {
                    new BlockPos(0, 1, 0), new BlockPos(1, 1, 0), new BlockPos(2, 1, 0)};
            for (final BlockPos pos : run) {
                helper.setBlock(pos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                        .get().defaultBlockState());
            }
            // mix one other tier in: networks are tier-blind
            helper.setBlock(new BlockPos(2, 2, 0), LavaInfusedRedux.cableBlockFor(CableTier.IRON)
                    .get().defaultBlockState());

            final var level = helper.getLevel();
            EnergyCableBlockEntity.applyModeToNetwork(level, helper.absolutePos(run[0]),
                    CableTransferMode.ROUND_ROBIN);
            for (final BlockPos pos : run) {
                final var cable = level.getBlockEntity(helper.absolutePos(pos));
                helper.assertTrue(cable instanceof EnergyCableBlockEntity
                                && ((EnergyCableBlockEntity) cable).getTransferMode()
                                        == CableTransferMode.ROUND_ROBIN,
                        "every cable in the run should share the cycled mode (at " + pos + ")");
            }
            final var stacked = level.getBlockEntity(helper.absolutePos(new BlockPos(2, 2, 0)));
            helper.assertTrue(stacked instanceof EnergyCableBlockEntity ironCable
                            && ironCable.getTransferMode() == CableTransferMode.ROUND_ROBIN,
                    "the network switch must reach the iron-tier cable hanging off it");

            // a cable placed onto the run inherits its routing mode (onPlace path)
            helper.setBlock(new BlockPos(3, 1, 0), LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());
            final var joined = level.getBlockEntity(helper.absolutePos(new BlockPos(3, 1, 0)));
            helper.assertTrue(joined instanceof EnergyCableBlockEntity joinedCable
                            && joinedCable.getTransferMode() == CableTransferMode.ROUND_ROBIN,
                    "a cable placed onto a run must start with that run's transfer mode");
            helper.succeed();
        }
    }

    /**
     * Cable connection state stays in sync through placement, removal and replacement:
     * adjacent cables show arms toward each other, the neighbour's arm retracts when its
     * cable is broken, and grows back when a cable is placed there again.
     */
    private static final class FeCableConnectionsTest extends BaseCodeTest {
        FeCableConnectionsTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final BlockPos aPos = new BlockPos(0, 1, 0);
            final BlockPos bPos = new BlockPos(1, 1, 0);
            final var cableState = LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState();

            // connections run through vanilla's neighbour shape-update pass (the pane
            // mechanism); succeedWhen phases let any queued follow-up work settle between
            // actions (succeedWhen retries every 10 ticks)
            helper.setBlock(aPos, cableState);
            helper.setBlock(bPos, cableState);
            final var aAbs = helper.absolutePos(aPos);
            final var bAbs = helper.absolutePos(bPos);
            helper.assertTrue(level.getBlockState(bAbs).getValue(EnergyCableBlock.WEST),
                    "a newly placed cable should connect to its neighbour");

            final int[] phase = {0};
            helper.succeedWhen(() -> {
                switch (phase[0]++) {
                    case 0 -> {
                        helper.assertTrue(level.getBlockState(aAbs).getValue(EnergyCableBlock.EAST),
                                "the neighbour's arm must grow within a tick of the cable being placed");
                        // break cable B: A's queued neighbour update must retract its arm
                        helper.setBlock(bPos, net.minecraft.world.level.block.Blocks.AIR
                                .defaultBlockState());
                        helper.fail("retry after removal");
                    }
                    case 1 -> {
                        helper.assertTrue(!level.getBlockState(aAbs).getValue(EnergyCableBlock.EAST),
                                "the neighbour's arm must retract when its cable is removed");
                        // place a fresh cable at B: both arms must come back
                        helper.setBlock(bPos, cableState);
                        helper.fail("retry after replacement");
                    }
                    default -> {
                        helper.assertTrue(level.getBlockState(aAbs).getValue(EnergyCableBlock.EAST),
                                "the neighbour's arm must grow back when a cable is placed again");
                        helper.assertTrue(level.getBlockState(bAbs).getValue(EnergyCableBlock.WEST),
                                "a replaced cable must connect back to its neighbour");
                        helper.succeed();
                    }
                }
            });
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
