package com.skylark193.lava_infused_redux.gametest;

import java.util.List;
import java.util.Objects;

import com.mojang.serialization.MapCodec;
import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherBlockEntity;
import com.skylark193.lava_infused_redux.crusher.CrusherMenu;
import com.skylark193.lava_infused_redux.drill.DrillInteractions;
import com.skylark193.lava_infused_redux.drill.DrillItem;
import com.skylark193.lava_infused_redux.fe.BatteryBlockEntity;
import com.skylark193.lava_infused_redux.fe.BatteryMenu;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.CableNetwork;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.CableTransferMode;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlock;
import com.skylark193.lava_infused_redux.fe.EnergyCableBlockEntity;
import com.skylark193.lava_infused_redux.fe.WrenchInteractions;
import com.skylark193.lava_infused_redux.fe.WrenchServiceable;
import com.skylark193.lava_infused_redux.fe.Wrenches;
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
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;

import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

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
                new FurnaceBonusSlotTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("crusher_placement"),
                new CrusherPlacementTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("dust_crushing_recipes"),
                new DustCrushingRecipesTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("iron_gold_content"),
                new IronGoldContentTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("infuser_content"),
                new InfuserContentTest(testData(batch, 1000)));
        event.registerTest(LavaInfusedRedux.id("fe_chain"),
                new FeChainTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_battery_battery_charge"),
                new FeBatteryBatteryChargeTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_cable_buffer"),
                new FeCableBufferTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_generator_faces"),
                new FeGeneratorFacesTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_menus_persistence"),
                new FeMenusPersistenceTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_in_out_faces"),
                new FeInOutFacesTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_cable_network"),
                new FeCableNetworkTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_cable_connections"),
                new FeCableConnectionsTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_generator_tier_rate"),
                new FeGeneratorTierRateTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_power_line_scale"),
                new FePowerLineScaleTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fe_power_line_grow"),
                new FePowerLineGrowTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("fuel_registration"),
                new FuelRegistrationTest(testData(batch, 40)));
        event.registerTest(LavaInfusedRedux.id("generator_coal_bonus"),
                new GeneratorCoalBonusTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("furnace_bonus_kit"),
                new FurnaceBonusKitTest(testData(batch, 600)));
        event.registerTest(LavaInfusedRedux.id("crusher_bonus_kit"),
                new CrusherBonusKitTest(testData(batch, 600)));
        // infusing is deliberately slow (800 ticks per item at 100%; the 125% bonus burn
        // still needs ~640), so this kit gets a wider tick budget than the furnace/crusher
        event.registerTest(LavaInfusedRedux.id("infuser_bonus_kit"),
                new InfuserBonusKitTest(testData(batch, 900)));
        event.registerTest(LavaInfusedRedux.id("cable_mode_inheritance"),
                new CableModeInheritanceTest(testData(batch, 40)));
        event.registerTest(LavaInfusedRedux.id("tool_enchantability"),
                new ToolEnchantabilityTest(testData(batch, 40)));
        event.registerTest(LavaInfusedRedux.id("drill_mining"),
                new DrillTest(testData(batch, 40)));
        event.registerTest(LavaInfusedRedux.id("fe_wrench_service"),
                new FeWrenchServiceTest(testData(batch, 100)));
        event.registerTest(LavaInfusedRedux.id("config_command_roundtrip"),
                new ConfigCommandTest(testData(batch, 100)));
    }

    /**
     * Roomy test data for every code-planned layout here. The framework's grid spawner
     * spaces tests only <template width> + 5 apart, and vanilla's "empty" template is
     * 1x1x1 — so tests landed 6 blocks apart while their code-placed blocks reach +7:
     * a neighbour's generator materialised on a power-line cable and the test blamed
     * the cable network. Padding inflates each test's bounds (and the space cleared
     * around it), keeping neighbouring layouts apart.
     */
    private static TestData<Holder<TestEnvironmentDefinition<?>>> testData(
            final Holder<TestEnvironmentDefinition<?>> batch, final int maxTicks) {
        return new TestData<>(batch, Identifier.withDefaultNamespace("empty"), maxTicks, 0, true,
                net.minecraft.world.level.block.Rotation.NONE, false, 1, 1, false, 10);
    }

    // canEnchant is the exact gate /enchant, the anvil and JEI consult (vanilla calls
    // it itself); marked deprecated upstream in favour of the definition component,
    // but it stays the truest reproduction of "does the game accept this enchant".
    @SuppressWarnings("deprecation")
    private static boolean canEnchant(final HolderLookup.RegistryLookup<Enchantment> enchantments,
                                      final String name, final ItemStack stack) {
        final ResourceKey<Enchantment> key = ResourceKey.create(Registries.ENCHANTMENT,
                Identifier.withDefaultNamespace(name));
        return enchantments.get(key)
                .map(holder -> holder.value().canEnchant(stack))
                .orElseThrow(() -> new IllegalStateException("missing enchantment " + name));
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
     * capability registration, the generator's burn/push loop, the cable network's
     * buffering + per-tick distribution, and the battery's accepting In/Out face in one
     * live end-to-end run.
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
     * Battery→battery charging (unlocked deliberately): a source battery with an OUTPUT
     * face charges an adjacent battery directly, and a battery behind a cable run charges
     * through the network buffer. Both paths must move energy; every hop stays capped by
     * the tier's transfer budget, so this equalises rather than recirculates.
     */
    private static final class FeBatteryBatteryChargeTest extends BaseCodeTest {
        FeBatteryBatteryChargeTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            // direct adjacency: A east=OUTPUT -> B west (default In/Out)
            final BlockPos sourcePos = new BlockPos(0, 1, 0);
            final BlockPos adjacentPos = new BlockPos(1, 1, 0);
            // cable relay: C east=OUTPUT -> cable -> D (default In/Out)
            final BlockPos relaySourcePos = new BlockPos(0, 1, 3);
            final BlockPos relayCablePos = new BlockPos(1, 1, 3);
            final BlockPos relayTargetPos = new BlockPos(2, 1, 3);
            for (final BlockPos pos : new BlockPos[]{sourcePos, adjacentPos,
                    relaySourcePos, relayTargetPos}) {
                helper.setBlock(pos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                        .get().defaultBlockState());
            }
            helper.setBlock(relayCablePos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());

            final var level = helper.getLevel();
            final var source = level.getBlockEntity(helper.absolutePos(sourcePos));
            final var adjacent = level.getBlockEntity(helper.absolutePos(adjacentPos));
            final var relaySource = level.getBlockEntity(helper.absolutePos(relaySourcePos));
            final var relayTarget = level.getBlockEntity(helper.absolutePos(relayTargetPos));
            if (!(source instanceof BatteryBlockEntity sourceEntity)
                    || !(adjacent instanceof BatteryBlockEntity adjacentEntity)
                    || !(relaySource instanceof BatteryBlockEntity relaySourceEntity)
                    || !(relayTarget instanceof BatteryBlockEntity relayTargetEntity)) {
                helper.fail("placing batteries/cables should create their block entities", adjacentPos);
                return;
            }
            helper.assertTrue(adjacentEntity.ioMode(Direction.WEST) == EnergyIoMode.IN_OUT,
                    "battery faces should default to In/Out");

            sourceEntity.setIoModeForTesting(Direction.EAST, EnergyIoMode.OUTPUT);
            sourceEntity.setEnergyForTesting(10_000);
            relaySourceEntity.setIoModeForTesting(Direction.EAST, EnergyIoMode.OUTPUT);
            relaySourceEntity.setEnergyForTesting(10_000);

            helper.succeedWhen(() -> {
                helper.assertTrue(adjacentEntity.getEnergyStored() > 0,
                        "an OUTPUT face must charge an adjacent battery directly (received "
                                + adjacentEntity.getEnergyStored() + " FE)");
                helper.assertTrue(relayTargetEntity.getEnergyStored() > 0,
                        "a battery must charge another through a cable network (received "
                                + relayTargetEntity.getEnergyStored() + " FE)");
                helper.assertTrue(sourceEntity.getEnergyStored() < 10_000
                                && relaySourceEntity.getEnergyStored() < 10_000,
                        "charging sources should drain as their targets fill");
                helper.succeed();
            });
        }
    }

    /**
     * Cable network buffer: a base generator feeding a two-base-cable run with no
     * consumers must park energy in the run's shared buffer — capacity 2× each cable's
     * transfer rate — without ever exceeding it.
     */
    private static final class FeCableBufferTest extends BaseCodeTest {
        FeCableBufferTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos generatorPos = new BlockPos(0, 1, 0);
            final BlockPos cablePos = new BlockPos(1, 1, 0);
            helper.setBlock(generatorPos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(cablePos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(new BlockPos(2, 1, 0), LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());

            final var level = helper.getLevel();
            if (!(level.getBlockEntity(helper.absolutePos(generatorPos))
                    instanceof GeneratorBlockEntity generatorEntity)
                    || !(level.getBlockEntity(helper.absolutePos(cablePos))
                            instanceof EnergyCableBlockEntity cableEntity)) {
                helper.fail("placing a generator/cables should create their block entities", cablePos);
                return;
            }
            generatorEntity.setFuelForTesting(new ItemStack(Items.COAL));

            helper.succeedWhen(() -> {
                final int stored = cableEntity.networkStoredFe();
                helper.assertTrue(stored > 0,
                        "a cable run should buffer energy from the generator when nothing "
                                + "consumes it (stored " + stored + " FE)");
                final int capacity = cableEntity.jadeStats().networkCapacity();
                helper.assertTrue(capacity
                                == 2 * CableNetwork.BUFFER_MULTIPLE * cableEntity.transferFePerTick(),
                        "a two-cable run should buffer 2x each cable's transfer rate "
                                + "(capacity " + capacity + ")");
                helper.assertTrue(stored <= capacity,
                        "the network buffer must never exceed its capacity");
                helper.succeed();
            });
        }
    }

    /**
     * Generator tiers are not throttled to the base tier: a golden generator produces
     * 512 FE/t (filling 1,024 FE of buffer within two lit ticks, not four) and lets a
     * consumer extract its 1,024 FE/t bus worth in one operation. Guards the audit's
     * High finding that {@code SimpleEnergyHandler}'s insert/extract clamps must be
     * re-set with the tier, not left at the constructor's base 256.
     */
    private static final class FeGeneratorTierRateTest extends BaseCodeTest {
        FeGeneratorTierRateTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.GOLD)
                    .get().defaultBlockState());
            final var level = helper.getLevel();
            if (!(level.getBlockEntity(helper.absolutePos(pos))
                    instanceof GeneratorBlockEntity generator)) {
                helper.fail("placing a golden generator should create its block entity", pos);
                return;
            }
            final long startTick = level.getGameTime();
            generator.setFuelForTesting(new ItemStack(Items.COAL));

            helper.succeedWhen(() -> {
                final int stored = generator.getEnergyStored();
                if (stored < 1_024) {
                    helper.fail("retry while the buffer fills");
                }
                // 512 FE/t means 1,024 FE two lit ticks after fuelling; the old 256/t
                // production clamp needs at least four
                helper.assertTrue(level.getGameTime() - startTick <= 3,
                        "a golden generator should accumulate its 512 FE/t generation, not"
                                + " a throttled 256 (1,024 FE took "
                                + (level.getGameTime() - startTick) + " ticks)");
                // one extract through a face may move the whole 1,024 FE/t bus
                final var eastFace = generator.getEnergyHandler(Direction.EAST);
                if (eastFace == null) {
                    helper.fail("an OUTPUT face must expose an energy handler", pos);
                    return;
                }
                final int extracted;
                try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.open(null)) {
                    extracted = eastFace.extract(1_000, tx);
                    tx.commit();
                }
                helper.assertTrue(extracted == 1_000,
                        "a golden generator face should hand out more than the base-tier"
                                + " 256 clamp allows (extracted " + extracted + ")");
                helper.succeed();
            });
        }
    }

    /**
     * Power line at player scale (mirrors a reported live build): a base generator feeds a
     * six-cable run carrying three base batteries — one perched on top of the run, one
     * hanging off the side, one at the far end. All default face modes. Every battery must
     * be charging within the tick budget: on a supply-limited run the distribution pass
     * must give every cable its share, not let the first cable with a consumer drain the
     * pool so everything beyond it starves (the reported empty-buffer dead-battery line).
     */
    private static final class FePowerLineScaleTest extends BaseCodeTest {
        FePowerLineScaleTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var cableState = LavaInfusedRedux.cableBlockFor(CableTier.BASE).get().defaultBlockState();
            final var batteryState = LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE).get().defaultBlockState();
            final var generatorState =
                    LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE).get().defaultBlockState();

            final BlockPos generatorPos = new BlockPos(0, 1, 0);
            helper.setBlock(generatorPos, generatorState);
            for (int x = 1; x <= 6; x++) {
                helper.setBlock(new BlockPos(x, 1, 0), cableState);
            }
            // batteries along the run: on top of a middle cable, off the side, at the end
            final var batteryPos = new BlockPos(3, 2, 0);
            final var sideBatteryPos = new BlockPos(5, 1, 1);
            final var endBatteryPos = new BlockPos(7, 1, 0);
            helper.setBlock(batteryPos, batteryState);
            helper.setBlock(sideBatteryPos, batteryState);
            helper.setBlock(endBatteryPos, batteryState);

            if (!(level.getBlockEntity(helper.absolutePos(generatorPos))
                    instanceof GeneratorBlockEntity generator)) {
                helper.fail("placing the generator should create its block entity", generatorPos);
                return;
            }
            final BatteryBlockEntity[] batteries = new BatteryBlockEntity[3];
            for (int i = 0; i < 3; i++) {
                final BlockPos p = new BlockPos[]{batteryPos, sideBatteryPos, endBatteryPos}[i];
                if (!(level.getBlockEntity(helper.absolutePos(p)) instanceof BatteryBlockEntity battery)) {
                    helper.fail("placing a battery should create its block entity", p);
                    return;
                }
                batteries[i] = battery;
            }
            generator.setFuelForTesting(new ItemStack(Items.COAL));

            final EnergyCableBlockEntity leaderCable = (EnergyCableBlockEntity)
                    level.getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 0)));

            helper.succeedWhen(() -> {
                for (int i = 0; i < 3; i++) {
                    helper.assertTrue(batteries[i].getEnergyStored() > 0,
                            "every battery on the power line must be charging (battery "
                                    + i + " holds " + batteries[i].getEnergyStored() + " FE; generator holds "
                                    + generator.getEnergyStored() + " FE; cable network holds "
                                    + leaderCable.networkStoredFe() + " FE, capacity "
                                    + leaderCable.networkCapacityOfOwnRun() + ")");
                }
            });
        }

    }

    /**
     * Extending a <b>live</b> power line must not kill it. The generator's cached
     * handler for the first cable is pinned in its BlockCapabilityCache before the
     * extension; placing the new cable rebuilds the run and swaps the CableNetwork
     * under every member. A face handler bound to the old network object silently
     * fed a dead pool — the generator's buffer filled, generation paused, and both
     * batteries froze (found by the 2027-01 performance audit; fixed by resolving
     * the network live per call in {@code NetworkFaceHandler}).
     */
    private static final class FePowerLineGrowTest extends BaseCodeTest {
        private long battery1AtExtend = -1;

        FePowerLineGrowTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var cableState = LavaInfusedRedux.cableBlockFor(CableTier.BASE).get().defaultBlockState();
            final var batteryState = LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE).get().defaultBlockState();
            final var generatorState =
                    LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE).get().defaultBlockState();

            helper.setBlock(new BlockPos(0, 1, 0), generatorState);
            for (int x = 1; x <= 4; x++) {
                helper.setBlock(new BlockPos(x, 1, 0), cableState);
            }
            helper.setBlock(new BlockPos(5, 1, 0), batteryState);
            if (!(level.getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)))
                    instanceof GeneratorBlockEntity generator)) {
                helper.fail("placing the generator should create its block entity", new BlockPos(0, 1, 0));
                return;
            }
            if (!(level.getBlockEntity(helper.absolutePos(new BlockPos(5, 1, 0)))
                    instanceof BatteryBlockEntity battery1)) {
                helper.fail("placing the battery should create its block entity", new BlockPos(5, 1, 0));
                return;
            }
            generator.setFuelForTesting(new ItemStack(Items.COAL));

            // let the supply path run (this is what pins the generator's cached cable
            // handler), then extend the run off a middle cable and attach battery 2
            helper.runAfterDelay(20, () -> {
                helper.assertTrue(battery1.getEnergyStored() > 0,
                        "battery 1 should already be charging before the extension "
                                + "(holds " + battery1.getEnergyStored() + " FE)");
                battery1AtExtend = battery1.getEnergyStored();
                helper.setBlock(new BlockPos(2, 1, 1), cableState);
                helper.setBlock(new BlockPos(2, 1, 2), batteryState);
                generator.setFuelForTesting(new ItemStack(Items.COAL));
            });

            helper.succeedWhen(() -> {
                final var battery2 = level.getBlockEntity(helper.absolutePos(new BlockPos(2, 1, 2)));
                helper.assertTrue(battery2 instanceof BatteryBlockEntity b2 && b2.getEnergyStored() > 0,
                        "battery 2 on the extension must charge (holds "
                                + (battery2 instanceof BatteryBlockEntity b2 ? b2.getEnergyStored() : -1)
                                + " FE; battery 1 holds " + battery1.getEnergyStored()
                                + " FE; generator holds " + generator.getEnergyStored() + " FE)");
                helper.assertTrue(battery1.getEnergyStored() > battery1AtExtend + 100,
                        "battery 1 must keep charging after the extension; it froze at "
                                + battery1AtExtend + " FE and holds " + battery1.getEnergyStored()
                                + " FE now (generator holds " + generator.getEnergyStored() + " FE)");
            });
        }
    }

    /**
     * /lavaconfig round trip: the command registry must cover exactly the spec's
     * options (drift fails here), set applies live values and refuses out-of-range
     * input, reset restores the spec default, and the browse commands run cleanly.
     */
    private static final class ConfigCommandTest extends BaseCodeTest {
        ConfigCommandTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final java.util.TreeSet<String> specPaths = new java.util.TreeSet<>();
            collectSpecPaths("", Config.SPEC.getSpec(), specPaths);
            final java.util.TreeSet<String> registryPaths = new java.util.TreeSet<>();
            for (final var option : Config.COMMAND_OPTIONS) {
                registryPaths.add(option.path());
            }
            helper.assertTrue(specPaths.equals(registryPaths),
                    "the /lavaconfig registry must cover exactly the spec's options (spec: "
                            + specPaths + " vs registry: " + registryPaths + ")");

            final var server = helper.getLevel().getServer();
            final var source = server.createCommandSourceStack();
            server.getCommands().performPrefixedCommand(source,
                    "lavaconfig set batteries.baseBatteryCapacityFe 4321");
            helper.assertTrue(Config.BASE_BATTERY_CAPACITY.get() == 4321,
                    "set must apply the live value (got " + Config.BASE_BATTERY_CAPACITY.get() + ")");
            server.getCommands().performPrefixedCommand(source,
                    "lavaconfig set batteries.baseBatteryCapacityFe 10");
            helper.assertTrue(Config.BASE_BATTERY_CAPACITY.get() == 4321,
                    "out-of-range values must be refused (got " + Config.BASE_BATTERY_CAPACITY.get() + ")");
            server.getCommands().performPrefixedCommand(source, "lavaconfig set retroactiveGeneration true");
            helper.assertTrue(Config.RETROGEN_ENABLED.get(), "boolean options must be settable");

            // per-family bonus-fuel options must set, clamp-check and reset too
            server.getCommands().performPrefixedCommand(source,
                    "lavaconfig set furnaces.furnaceCoalBonusOutputChancePercent 100");
            helper.assertTrue(Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() == 100,
                    "family bonus options must be settable (got "
                            + Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() + ")");
            server.getCommands().performPrefixedCommand(source,
                    "lavaconfig set furnaces.furnaceCoalBonusOutputChancePercent 101");
            helper.assertTrue(Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() == 100,
                    "family bonus out-of-range values must be refused (got "
                            + Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() + ")");
            server.getCommands().performPrefixedCommand(source,
                    "lavaconfig reset furnaces.furnaceCoalBonusOutputChancePercent");
            helper.assertTrue(Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() == 10,
                    "reset must restore the family bonus default (got "
                            + Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get() + ")");

            server.getCommands().performPrefixedCommand(source,
                    "lavaconfig reset batteries.baseBatteryCapacityFe");
            helper.assertTrue(Config.BASE_BATTERY_CAPACITY.get() == BatteryTier.BASE.defaultCapacityFe(),
                    "reset must restore the spec default (got " + Config.BASE_BATTERY_CAPACITY.get() + ")");
            server.getCommands().performPrefixedCommand(source, "lavaconfig reset retroactiveGeneration");
            helper.assertTrue(!Config.RETROGEN_ENABLED.get(), "reset must clear a set boolean");

            // the browse paths must run without throwing
            server.getCommands().performPrefixedCommand(source, "lavaconfig list");
            server.getCommands().performPrefixedCommand(source, "lavaconfig list generators");
            server.getCommands().performPrefixedCommand(source, "lavaconfig get cables.baseCableTransferFePerTick");
            helper.succeed();
        }

        /** Every leaf path in the spec model, dotted ("furnaces.baseFurnaceSpeedPercent"). */
        private static void collectSpecPaths(final String prefix,
                                             final com.electronwill.nightconfig.core.UnmodifiableConfig config,
                                             final java.util.TreeSet<String> out) {
            for (final var entry : config.entrySet()) {
                final String path = prefix.isEmpty() ? entry.getKey() : prefix + '.' + entry.getKey();
                if (entry.getValue() instanceof com.electronwill.nightconfig.core.UnmodifiableConfig child) {
                    collectSpecPaths(path, child, out);
                } else {
                    out.add(path);
                }
            }
        }
    }

    /**
     * Wrench service round: the wrench is recognised (own + shared tags), its configure
     * action cycles machine face modes and the whole cable run's routing mode, and the
     * sneak-break path instantly removes the block. (The left-click cancel itself is a
     * client+event concern; the server-visible effect is the same wrenchConfigure call.)
     */
    private static final class FeWrenchServiceTest extends BaseCodeTest {
        FeWrenchServiceTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final BlockPos generatorPos = new BlockPos(0, 1, 0);
            final BlockPos batteryPos = new BlockPos(1, 1, 0);
            final BlockPos cablePos = new BlockPos(2, 1, 0);
            final BlockPos cableNeighbourPos = new BlockPos(3, 1, 0);
            helper.setBlock(generatorPos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(batteryPos, LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(cablePos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(cableNeighbourPos, LavaInfusedRedux.cableBlockFor(CableTier.BASE)
                    .get().defaultBlockState());

            // recognition: our wrench is a wrench in every tag the mod reads; a rock is not
            final var wrench = new ItemStack(LavaInfusedRedux.LAVA_WRENCH.get());
            helper.assertTrue(Wrenches.isWrench(wrench),
                    "the Lava-Infused Wrench must be recognised as a wrench");
            helper.assertTrue(wrench.is(Wrenches.WRENCHES) && wrench.is(WRENCH_CONVENTION_TAG),
                    "the wrench must sit in our tag and the c: convention tag");
            helper.assertTrue(!Wrenches.isWrench(new ItemStack(Items.COBBLESTONE)),
                    "an ordinary item must not count as a wrench");

            // configure: generator face Out -> Off -> Out
            final var generatorBlock = LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE).get();
            if (!(level.getBlockEntity(helper.absolutePos(generatorPos))
                    instanceof GeneratorBlockEntity generator)) {
                helper.fail("placing a generator should create its block entity", generatorPos);
                return;
            }
            helper.assertTrue(generator.ioMode(Direction.NORTH) == EnergyIoMode.OUTPUT,
                    "generator faces default to OUTPUT");
            generatorBlock.wrenchConfigure(level, helper.absolutePos(generatorPos), Direction.NORTH,
                    helper.makeMockPlayer(GameType.SURVIVAL));
            helper.assertTrue(generator.ioMode(Direction.NORTH) == EnergyIoMode.OFF,
                    "a wrench hit on a face must cycle it Out -> Off");
            generatorBlock.wrenchConfigure(level, helper.absolutePos(generatorPos), Direction.NORTH,
                    helper.makeMockPlayer(GameType.SURVIVAL));
            helper.assertTrue(generator.ioMode(Direction.NORTH) == EnergyIoMode.OUTPUT,
                    "a second wrench hit must cycle Off -> Out");

            // configure: battery face follows the documented cycle In/Out -> Off
            if (!(level.getBlockEntity(helper.absolutePos(batteryPos))
                    instanceof BatteryBlockEntity battery)) {
                helper.fail("placing a battery should create its block entity", batteryPos);
                return;
            }
            ((WrenchServiceable) LavaInfusedRedux.batteryBlockFor(BatteryTier.BASE).get())
                    .wrenchConfigure(level, helper.absolutePos(batteryPos), Direction.EAST,
                            helper.makeMockPlayer(GameType.SURVIVAL));
            helper.assertTrue(battery.ioMode(Direction.EAST) == EnergyIoMode.OFF,
                    "a wrench hit must cycle the battery face In/Out -> Off");

            // configure: one cable wrench hit switches the whole run's routing mode
            final var cable = (EnergyCableBlockEntity) level.getBlockEntity(helper.absolutePos(cablePos));
            final var cableNeighbour =
                    (EnergyCableBlockEntity) level.getBlockEntity(helper.absolutePos(cableNeighbourPos));
            helper.assertTrue(cable.getTransferMode() == CableTransferMode.FIRST_FOUND
                            && cableNeighbour.getTransferMode() == CableTransferMode.FIRST_FOUND,
                    "cables default to First Found");
            ((WrenchServiceable) LavaInfusedRedux.cableBlockFor(CableTier.BASE).get())
                    .wrenchConfigure(level, helper.absolutePos(cablePos), Direction.EAST,
                            helper.makeMockPlayer(GameType.SURVIVAL));
            helper.assertTrue(cable.getTransferMode() == CableTransferMode.ROUND_ROBIN
                            && cableNeighbour.getTransferMode() == CableTransferMode.ROUND_ROBIN,
                    "a wrench hit must switch every cable in the run together");

            // instant break: sneak + wrench right-click removes the cable in one go
            final var player = helper.makeMockPlayer(GameType.SURVIVAL);
            player.setShiftKeyDown(true);
            // hit coords stay test-relative (only the face is read; the pos arg is absolute)
            final var hit = new net.minecraft.world.phys.BlockHitResult(
                    Vec3.atCenterOf(cablePos), Direction.EAST, cablePos, false);
            WrenchInteractions.wrenchRightClick(
                    (WrenchServiceable) LavaInfusedRedux.cableBlockFor(CableTier.BASE).get(),
                    level, helper.absolutePos(cablePos), player, hit);
            helper.assertTrue(level.isEmptyBlock(helper.absolutePos(cablePos)),
                    "sneak right-click with a wrench must instantly break the cable");
            helper.succeed();
        }

        private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> WRENCH_CONVENTION_TAG =
                net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM,
                        net.minecraft.resources.Identifier.fromNamespaceAndPath("c", "wrenches"));
    }
    private static final class FeGeneratorFacesTest extends BaseCodeTest {
        FeGeneratorFacesTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final BlockPos pos = new BlockPos(1, 1, 0);
            final BlockPos legacyPos = new BlockPos(2, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE)
                    .get().defaultBlockState());
            helper.setBlock(legacyPos, LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE)
                    .get().defaultBlockState());
            final var level = helper.getLevel();
            if (!(level.getBlockEntity(helper.absolutePos(pos)) instanceof GeneratorBlockEntity generator)
                    || !(level.getBlockEntity(helper.absolutePos(legacyPos))
                            instanceof GeneratorBlockEntity legacyGenerator)) {
                helper.fail("placing generators should create their block entities", pos);
                return;
            }

            helper.assertTrue(generator.ioMode(Direction.EAST) == EnergyIoMode.OUTPUT,
                    "generator faces default to OUTPUT");
            generator.cycleIoMode(Direction.UP);
            helper.assertTrue(generator.ioMode(Direction.UP) == EnergyIoMode.OFF,
                    "one cycle from OUTPUT must land on OFF");
            generator.cycleIoMode(Direction.UP);
            helper.assertTrue(generator.ioMode(Direction.UP) == EnergyIoMode.OUTPUT,
                    "two cycles from OUTPUT must return to OUTPUT (never In or In/Out)");

            // no face ever accepts energy
            final var eastFace = generator.getEnergyHandler(Direction.EAST);
            if (eastFace == null) {
                helper.fail("an OUTPUT face must expose an energy handler", pos);
                return;
            }
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.open(null)) {
                helper.assertTrue(eastFace.insert(1_000, tx) == 0,
                        "a generator must refuse every incoming insert — it only provides");
            }
            generator.setIoModeForTesting(Direction.NORTH, EnergyIoMode.OFF);
            helper.assertTrue(generator.getEnergyHandler(Direction.NORTH) == null,
                    "an OFF face must expose no energy handler");

            // legacy drops carrying INPUT faces normalise to OUTPUT on placement
            final var carried = new ItemStack(
                    LavaInfusedRedux.generatorItemFor(GeneratorTier.BASE).get());
            carried.set(FeDataComponents.FE_IO.get(), EnergyIoMode.packAll(EnergyIoMode.INPUT));
            legacyGenerator.applyComponentsFromItemStack(carried);
            helper.assertTrue(legacyGenerator.ioMode(Direction.DOWN) == EnergyIoMode.OUTPUT,
                    "a legacy INPUT face restored from a drop must normalise to OUTPUT");

            // ten ticks of transfer of internal buffer on the base tier (256 FE/t -> 2,560)
            helper.assertTrue(generator.bufferCapacity() == 2_560,
                    "the base generator buffer should hold 10x its 256 FE/t transfer, got "
                            + generator.bufferCapacity());
            helper.succeed();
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
            batteryEntity.cycleIoMode(Direction.UP); // IN_OUT (default) -> OFF
            batteryEntity.cycleIoMode(Direction.UP); // OFF -> INPUT

            final var player = helper.makeMockPlayer(GameType.SURVIVAL);
            final BatteryMenu batteryMenu =
                    new BatteryMenu(0, player.getInventory(), batteryEntity);
            helper.assertTrue(batteryMenu.slots.size() == 37,
                    "battery menu should expose 1 charge + 36 player slots");
            helper.assertTrue(batteryMenu.faceMode(Direction.UP) == EnergyIoMode.INPUT,
                    "the synced face config should show the cycled In mode");
            helper.assertTrue(batteryMenu.getEnergyStored() == 12_345,
                    "the menu's data slice should read the battery's stored FE");

            // face rows: clickMenuButton(id) cycles the real block entity's face
            helper.assertTrue(batteryMenu.clickMenuButton(player,
                            BatteryMenu.FACE_BUTTON_BASE + Direction.NORTH.ordinal()),
                    "face button ids 1..6 must be accepted by the battery menu");
            helper.assertTrue(batteryEntity.ioMode(Direction.NORTH) == EnergyIoMode.OFF,
                    "the north face should have cycled In/Out -> Off via the GUI row");

            final GeneratorMenu generatorMenu =
                    new GeneratorMenu(0, player.getInventory(), generatorEntity);
            helper.assertTrue(generatorMenu.slots.size() == 37,
                    "generator menu should expose 1 fuel + 36 player slots");
            helper.assertTrue(generatorMenu.faceMode(Direction.DOWN) == EnergyIoMode.OUTPUT,
                    "generator faces default to OUTPUT");
            helper.assertTrue(generatorMenu.clickMenuButton(player,
                            GeneratorMenu.FACE_BUTTON_BASE + Direction.DOWN.ordinal()),
                    "face button ids 1..6 must be accepted by the generator menu");
            helper.assertTrue(generatorEntity.ioMode(Direction.DOWN) == EnergyIoMode.OFF,
                    "the down face should have cycled Out -> Off (generators only offer Out/Off)");

            // break capture: exactly the two FE components ride on the block entity's
            // collected component map (never slot items)
            final var components = batteryEntity.collectComponents();
            helper.assertTrue(Objects.equals(components.get(FeDataComponents.FE_ENERGY.get()), 12_345),
                    "the drop should carry the battery's stored FE");
            helper.assertTrue(Objects.equals(components.get(FeDataComponents.FE_IO.get()),
                            EnergyIoMode.pack(new EnergyIoMode[]{
                                    // Direction.ordinal order: DOWN, UP, NORTH, SOUTH, WEST, EAST
                                    EnergyIoMode.IN_OUT, EnergyIoMode.INPUT, EnergyIoMode.OFF,
                                    EnergyIoMode.IN_OUT, EnergyIoMode.IN_OUT, EnergyIoMode.IN_OUT})),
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
     * In/Out face safeguards: an IN_OUT face (the battery default) both accepts pushes
     * and allows extraction, an INPUT face refuses extraction, and OFF exposes no
     * handler at all. The battery cycle order is In/Out → Off → In → Out → In/Out.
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

            // batteries default to In/Out on every face
            helper.assertTrue(battery.ioMode(Direction.EAST) == EnergyIoMode.IN_OUT,
                    "battery faces should default to IN_OUT");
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

            // an INPUT face refuses extraction
            battery.setIoModeForTesting(Direction.WEST, EnergyIoMode.INPUT);
            final var inFace = battery.getEnergyHandler(Direction.WEST);
            if (inFace == null) {
                helper.fail("an INPUT face must expose an energy handler", batteryPos);
                return;
            }
            try (var tx = net.neoforged.neoforge.transfer.transaction.Transaction.open(null)) {
                helper.assertTrue(inFace.extract(100, tx) == 0,
                        "an INPUT face must never hand energy out");
            }

            // OFF (one cycle from the In/Out default) exposes nothing
            battery.cycleIoMode(Direction.DOWN);
            helper.assertTrue(battery.ioMode(Direction.DOWN) == EnergyIoMode.OFF,
                    "one cycle from IN_OUT must land on OFF");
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

    /**
     * Lava-Infused Coal must actually be a furnace fuel: generators (and any vanilla
     * furnace) resolve burn times through {@code level.fuelValues()}, so a missing fuel
     * registration means the bonus fuel silently never ignites anywhere in the world.
     */
    private static final class FuelRegistrationTest extends BaseCodeTest {
        FuelRegistrationTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var lavaCoal = new ItemStack(LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get());
            final int burn = lavaCoal.getBurnTime(
                    net.minecraft.world.item.crafting.RecipeType.SMELTING, level.fuelValues());
            helper.assertTrue(burn > 0,
                    "Lava-Infused Coal must be registered as a furnace fuel (burn time: "
                            + burn + " ticks)");
            final int vanillaCoal = new ItemStack(Items.COAL).getBurnTime(
                    net.minecraft.world.item.crafting.RecipeType.SMELTING, level.fuelValues());
            helper.assertTrue(vanillaCoal > 0, "vanilla coal should still burn (sanity)");
            helper.succeed();
        }
    }

    /**
     * Lava-Infused tools must accept enchantments exactly like their vanilla counterparts.
     * Enchantment applicability in 26.1 is purely tag-driven: {@code Enchantment#canEnchant}
     * — the gate used by /enchant, the enchanting table, anvils and JEI's compatible-
     * enchantment list — tests the stack against {@code #minecraft:enchantable/*}, and every
     * one of those pulls in vanilla's tool-type tags. Our tools were in none of them, so they
     * rejected every enchantment; this pins the fix (datagen membership) and the interop
     * contract other mods' tool/enchantment addons rely on.
     */
    private static final class ToolEnchantabilityTest extends BaseCodeTest {
        ToolEnchantabilityTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final HolderLookup.RegistryLookup<Enchantment> enchantments = helper.getLevel()
                    .registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

            final ItemStack pickaxe = toolStack(LavaInfusedToolTier.DIAMOND, ToolKind.PICKAXE);
            final ItemStack sword = toolStack(LavaInfusedToolTier.STONE, ToolKind.SWORD);
            final ItemStack axe = toolStack(LavaInfusedToolTier.IRON, ToolKind.AXE);

            helper.assertTrue(pickaxe.is(ItemTags.PICKAXES) && sword.is(ItemTags.SWORDS)
                            && axe.is(ItemTags.AXES),
                    "our tools must sit in the vanilla tool-type tags (mod/enchant interop)");

            helper.assertTrue(canEnchant(enchantments, "efficiency", pickaxe),
                    "a Lava-Infused pickaxe must accept Efficiency");
            helper.assertTrue(canEnchant(enchantments, "fortune", pickaxe),
                    "a Lava-Infused pickaxe must accept Fortune");
            helper.assertTrue(canEnchant(enchantments, "unbreaking", pickaxe),
                    "a Lava-Infused pickaxe must accept Unbreaking");
            helper.assertTrue(canEnchant(enchantments, "mending", pickaxe),
                    "a Lava-Infused pickaxe must accept Mending");
            helper.assertTrue(canEnchant(enchantments, "sharpness", sword),
                    "a Lava-Infused sword must accept Sharpness");
            helper.assertTrue(canEnchant(enchantments, "looting", sword),
                    "a Lava-Infused sword must accept Looting");
            helper.assertTrue(canEnchant(enchantments, "fire_aspect", sword),
                    "a Lava-Infused sword must accept Fire Aspect");
            helper.assertTrue(canEnchant(enchantments, "sharpness", axe)
                            && canEnchant(enchantments, "efficiency", axe),
                    "a Lava-Infused axe must accept both weapon and mining enchantments");
            // vanilla-parity exclusions: a sword is not a mining tool
            helper.assertTrue(!canEnchant(enchantments, "efficiency", sword),
                    "a Lava-Infused sword must not accept Efficiency (vanilla behaviour)");
            helper.succeed();
        }

        private static ItemStack toolStack(final LavaInfusedToolTier tier, final ToolKind kind) {
            return new ItemStack(LavaInfusedRedux.toolItemFor(tier, kind).get());
        }
    }

    /**
     * The Lava-Infused Drill's FE contract end-to-end: mining-tag membership (which is
     * also its enchantment/interop contract), the enchantment cost ladder — 100 base,
     * +50/Efficiency, +100/Fortune, +200 Silk Touch, less 10% per Unbreaking level to a
     * hard 40% — a charged break draining exactly the cost, and an uncharged drill
     * refusing the break on both the server gate and the BreakSpeed mining gate.
     */
    private static final class DrillTest extends BaseCodeTest {
        DrillTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var enchantments = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);

            // membership: pickaxe + shovel + axe at once (enchant/interop contract)
            final ItemStack drill = new ItemStack(LavaInfusedRedux.LAVA_DRILL.get());
            helper.assertTrue(drill.is(ItemTags.PICKAXES) && drill.is(ItemTags.SHOVELS)
                            && drill.is(ItemTags.AXES),
                    "the drill must sit in the pickaxe/shovel/axe tags");
            for (final String enchant : List.of("efficiency", "fortune", "silk_touch",
                    "unbreaking", "mending")) {
                helper.assertTrue(canEnchant(enchantments, enchant, drill),
                        "the drill must accept " + enchant);
            }

            // cost ladder: 100 base; eff2 (+100) + fort1 (+100) + silk (+200) = 500
            // surcharged, unb3 discounts 30% -> 350; unb5 stays capped at 4 levels -> 300
            final int base = DrillItem.energyCostPerBlock(drill, enchantments);
            helper.assertTrue(base == 100, "the drill's base cost must be 100 FE (got " + base + ")");
            drill.enchant(enchantments.getOrThrow(Enchantments.EFFICIENCY), 2);
            drill.enchant(enchantments.getOrThrow(Enchantments.FORTUNE), 1);
            drill.enchant(enchantments.getOrThrow(Enchantments.SILK_TOUCH), 1);
            drill.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 3);
            final int discounted = DrillItem.energyCostPerBlock(drill, enchantments);
            helper.assertTrue(discounted == 350,
                    "surcharges and the unbreaking discount must stack to 350 (got " + discounted + ")");
            drill.enchant(enchantments.getOrThrow(Enchantments.UNBREAKING), 5);
            final int capped = DrillItem.energyCostPerBlock(drill, enchantments);
            helper.assertTrue(capped == 300,
                    "the unbreaking discount must hard-cap at 40% (got cost " + capped + ", expected 300)");

            // The break path, method-for-method as ServerPlayerGameMode#destroyBlock
            // runs it: canDestroyBlock gates the break, then ItemStack#mineBlock bills
            // the FE. (26.1's mock player is a plain Player — no ServerPlayer, no
            // gameMode — but these two hooks are the drill's entire break contract.)
            final var player = helper.makeMockPlayer(GameType.SURVIVAL);
            final var stone = net.minecraft.world.level.block.Blocks.STONE.defaultBlockState();
            final var abs = helper.absolutePos(new BlockPos(1, 1, 0));
            helper.setBlock(new BlockPos(1, 1, 0), stone);
            final var drillItem = LavaInfusedRedux.LAVA_DRILL.get();

            // uncharged: the exact gate refuses, the block stands, BreakSpeed zeroes
            final ItemStack empty = new ItemStack(drillItem);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, empty);
            helper.assertTrue(!drillItem.canDestroyBlock(empty, stone, level, abs, player),
                    "an uncharged drill must not break blocks");
            helper.assertTrue(level.getBlockState(abs).is(net.minecraft.world.level.block.Blocks.STONE),
                    "the refused block must still be in the world");
            final var breakSpeed = new PlayerEvent.BreakSpeed(player, stone, 1.5F, abs);
            DrillInteractions.onBreakSpeed(breakSpeed);
            helper.assertTrue(breakSpeed.getNewSpeed() == 0.0F,
                    "an uncharged drill must zero the mining speed");

            // charged (the same stack the cost ladder enchanted, capped cost 300):
            // the gate opens, BreakSpeed stays whole, and mineBlock drains exactly that
            helper.assertTrue(BatteryBlockEntity.isChargeable(new ItemStack(drillItem)),
                    "the drill must expose the FE item capability (chargeable in a battery)");
            drill.set(FeDataComponents.DRILL_ENERGY.get(), 1_000);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, drill);
            helper.assertTrue(drillItem.canDestroyBlock(drill, stone, level, abs, player),
                    "a charged drill must break blocks");
            final var chargedSpeed = new PlayerEvent.BreakSpeed(player, stone, 1.5F, abs);
            DrillInteractions.onBreakSpeed(chargedSpeed);
            helper.assertTrue(chargedSpeed.getNewSpeed() == 1.5F,
                    "a charged drill must mine at full speed");
            drill.mineBlock(level, stone, abs, player);
            final int left = DrillItem.storedEnergy(drill);
            helper.assertTrue(left == 1_000 - capped,
                    "a break must spend exactly the enchanted cost (tank left " + left
                            + ", expected " + (1_000 - capped) + ")");

            // plain drill (in hand, like every real mining tool): the unenchanted
            // 100 FE cost is what its break spends
            final ItemStack plain = new ItemStack(drillItem);
            plain.set(FeDataComponents.DRILL_ENERGY.get(), 500);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, plain);
            plain.mineBlock(level, stone, abs, player);
            helper.assertTrue(DrillItem.storedEnergy(plain) == 400,
                    "a plain drill break must spend exactly 100 FE (tank left "
                            + DrillItem.storedEnergy(plain) + ", expected 400)");
            helper.succeed();
        }
    }

    /**
     * The generator's Lava-Infused Coal perk end-to-end: the bonus fuel ignites, and
     * while its cycle burns, output is multiplied by the configured
     * {@code *GeneratorCoalBonusPercent} (and the burn itself lasts +bonus% longer).
     */
    private static final class GeneratorCoalBonusTest extends BaseCodeTest {
        GeneratorCoalBonusTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var generatorState =
                    LavaInfusedRedux.generatorBlockFor(GeneratorTier.BASE).get().defaultBlockState();
            helper.setBlock(new BlockPos(0, 1, 0), generatorState);
            helper.setBlock(new BlockPos(4, 1, 0), generatorState);
            if (!(level.getBlockEntity(helper.absolutePos(new BlockPos(0, 1, 0)))
                    instanceof GeneratorBlockEntity bonusGen)
                    || !(level.getBlockEntity(helper.absolutePos(new BlockPos(4, 1, 0)))
                            instanceof GeneratorBlockEntity plainGen)) {
                helper.fail("placing generators should create their block entities", new BlockPos(0, 1, 0));
                return;
            }
            bonusGen.setFuelForTesting(new ItemStack(
                    LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get()));
            plainGen.setFuelForTesting(new ItemStack(Items.COAL));

            final int base = Config.BASE_GENERATOR_GENERATION.get();
            final int bonusPercent = Config.BASE_GENERATOR_COAL_BONUS.get();
            helper.succeedWhen(() -> {
                final var bonusStats = bonusGen.jadeStats();
                final var plainStats = plainGen.jadeStats();
                helper.assertTrue(bonusStats.litTimeRemaining() > 0,
                        "Lava-Infused Coal must ignite in a generator (litTime stayed "
                                + bonusStats.litTimeRemaining() + " — is it registered as fuel?)");
                helper.assertTrue(plainStats.litTimeRemaining() > 0, "plain coal must ignite");
                helper.assertTrue(bonusStats.fePerTick() == base * (100 + bonusPercent) / 100,
                        "bonus fuel must multiply generator output " + bonusPercent + "% (got "
                                + bonusStats.fePerTick() + ", expected "
                                + base * (100 + bonusPercent) / 100 + ")");
                helper.assertTrue(plainStats.fePerTick() == base,
                        "plain coal must NOT multiply generator output (got "
                                + plainStats.fePerTick() + ", expected " + base + ")");
                helper.succeed();
            });
        }
    }

    /**
     * The furnace's bonus-fuel kit end-to-end: Lava-Infused Coal ignites it, marks the
     * bonus cycle active, adds the configured speed percent while it burns, and the
     * furnace still finishes a real smelt.
     */
    private static final class FurnaceBonusKitTest extends BaseCodeTest {
        FurnaceBonusKitTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_FURNACE.get().defaultBlockState());
            if (!(level.getBlockEntity(helper.absolutePos(pos)) instanceof LavaFurnaceBlockEntity furnace)) {
                helper.fail("placing a lava-infused furnace should create its block entity", pos);
                return;
            }
            furnace.setItem(1, new ItemStack(
                    LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get()), false); // SLOT_FUEL
            furnace.setItem(0, new ItemStack(Items.RAW_IRON), false); // SLOT_INPUT

            final int expectedSpeed = Config.BASE_FURNACE_SPEED.get()
                    + Config.FURNACE_COAL_BONUS_SPEED.get();
            helper.succeedWhen(() -> {
                helper.assertTrue(furnace.isBonusFuelActive(),
                        "Lava-Infused Coal must ignite a furnace and mark the bonus cycle");
                helper.assertTrue(furnace.effectiveSpeedPercent() == expectedSpeed,
                        "bonus fuel must add the configured speed (got "
                                + furnace.effectiveSpeedPercent() + ", expected " + expectedSpeed + ")");
                helper.assertTrue(!furnace.getItem(2).isEmpty(), // SLOT_RESULT
                        "the furnace must finish a real smelt with bonus fuel (result slot empty)");
                helper.succeed();
            });
        }
    }

    /**
     * The crusher's bonus-fuel kit end-to-end, mirroring the furnace test: bonus cycle
     * active, configured speed added, and a real crushing job finishes with an output.
     */
    private static final class CrusherBonusKitTest extends BaseCodeTest {
        CrusherBonusKitTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_CRUSHER.get().defaultBlockState());
            if (!(level.getBlockEntity(helper.absolutePos(pos)) instanceof CrusherBlockEntity crusher)) {
                helper.fail("placing a lava-infused crusher should create its block entity", pos);
                return;
            }
            crusher.setItem(CrusherBlockEntity.SLOT_FUEL, new ItemStack(
                    LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get()), false);
            crusher.setItem(CrusherBlockEntity.SLOT_INPUT, new ItemStack(Items.RAW_IRON), false);

            final int expectedSpeed = Config.BASE_CRUSHER_SPEED.get()
                    + Config.CRUSHER_COAL_BONUS_SPEED.get();
            helper.succeedWhen(() -> {
                helper.assertTrue(crusher.isBonusFuelActive(),
                        "Lava-Infused Coal must ignite a crusher and mark the bonus cycle");
                helper.assertTrue(crusher.effectiveSpeedPercent() == expectedSpeed,
                        "bonus fuel must add the configured crusher speed (got "
                                + crusher.effectiveSpeedPercent() + ", expected " + expectedSpeed + ")");
                helper.assertTrue(!crusher.getItem(CrusherBlockEntity.SLOT_OUTPUT).isEmpty(),
                        "the crusher must finish a real crushing job with bonus fuel (output empty)");
                helper.succeed();
            });
        }
    }

    /**
     * The infuser's bonus-fuel kit end-to-end, mirroring furnace and crusher: bonus
     * cycle active, configured speed added, and a real infusion finishes.
     */
    private static final class InfuserBonusKitTest extends BaseCodeTest {
        InfuserBonusKitTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_INFUSER.get().defaultBlockState());
            if (!(level.getBlockEntity(helper.absolutePos(pos)) instanceof LavaInfuserBlockEntity infuser)) {
                helper.fail("placing a Lava-Infuser should create its block entity", pos);
                return;
            }
            infuser.setItem(LavaInfuserBlockEntity.SLOT_FUEL, new ItemStack(
                    LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get()), false);
            infuser.setItem(LavaInfuserBlockEntity.SLOT_INPUT, new ItemStack(Items.IRON_INGOT), false);

            final int expectedSpeed = Config.BASE_INFUSER_SPEED.get()
                    + Config.INFUSER_COAL_BONUS_SPEED.get();
            helper.succeedWhen(() -> {
                helper.assertTrue(infuser.isBonusFuelActive(),
                        "Lava-Infused Coal must ignite a Lava-Infuser and mark the bonus cycle");
                helper.assertTrue(infuser.effectiveSpeedPercent() == expectedSpeed,
                        "bonus fuel must add the configured infuser speed (got "
                                + infuser.effectiveSpeedPercent() + ", expected " + expectedSpeed + ")");
                helper.assertTrue(!infuser.getItem(LavaInfuserBlockEntity.SLOT_RESULT).isEmpty(),
                        "the infuser must finish a real infusion with bonus fuel (result slot empty)");
                helper.succeed();
            });
        }
    }

    /**
     * Cables inherit their run's routing mode on placement: cycling one cable switches
     * the whole run (pinned by fe_wrench_service), and a cable placed against a
     * configured run must join already in that mode — mid-run extensions otherwise
     * silently run a different mode than the rest of the line.
     */
    private static final class CableModeInheritanceTest extends BaseCodeTest {
        CableModeInheritanceTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            final var level = helper.getLevel();
            final var cableState = LavaInfusedRedux.cableBlockFor(CableTier.BASE).get().defaultBlockState();
            helper.setBlock(new BlockPos(1, 1, 0), cableState);
            helper.setBlock(new BlockPos(2, 1, 0), cableState);
            // cycle the run's mode once (wrench path already pinned elsewhere — here we
            // only need the mode change to exist on the run)
            ((WrenchServiceable) LavaInfusedRedux.cableBlockFor(CableTier.BASE).get())
                    .wrenchConfigure(level, helper.absolutePos(new BlockPos(1, 1, 0)), Direction.EAST,
                            helper.makeMockPlayer(GameType.SURVIVAL));
            final var first = (EnergyCableBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(1, 1, 0)));
            helper.assertTrue(first.getTransferMode() == CableTransferMode.ROUND_ROBIN,
                    "the cycle should have put the run in Round-Robin");

            helper.setBlock(new BlockPos(3, 1, 0), cableState);
            final var joined = (EnergyCableBlockEntity) level.getBlockEntity(helper.absolutePos(new BlockPos(3, 1, 0)));
            helper.assertTrue(joined.getTransferMode() == CableTransferMode.ROUND_ROBIN,
                    "a cable placed against a configured run must inherit its mode (got "
                            + joined.getTransferMode() + ")");
            helper.succeed();
        }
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
