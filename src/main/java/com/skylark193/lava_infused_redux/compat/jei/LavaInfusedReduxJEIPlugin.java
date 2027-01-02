package com.skylark193.lava_infused_redux.compat.jei;

import static com.skylark193.lava_infused_redux.compat.jei.JeiDescriptions.page;

import java.util.ArrayList;
import java.util.List;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.client.BatteryScreen;
import com.skylark193.lava_infused_redux.client.CrusherScreen;
import com.skylark193.lava_infused_redux.client.GeneratorScreen;
import com.skylark193.lava_infused_redux.client.LavaFurnaceScreen;
import com.skylark193.lava_infused_redux.client.LavaInfuserScreen;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;
import com.skylark193.lava_infused_redux.dust.DustItems;
import com.skylark193.lava_infused_redux.fe.BatteryTier;
import com.skylark193.lava_infused_redux.fe.CableTier;
import com.skylark193.lava_infused_redux.fe.GeneratorTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.infuser.InfusingRecipe;
import com.skylark193.lava_infused_redux.infuser.LavaInfuserTier;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.level.block.entity.FuelValues;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/**
 * JEI integration (loaded automatically by JEI when present, client only):
 * <ul>
 *   <li>each furnace is a catalyst for the smelting category, so its recipe tab shows
 *       what it can make;</li>
 *   <li>each furnace and each crusher exposes a per-tier speed-adjusted fuel category
 *       listing every fuel with the burn time and items-per-fuel that machine tier
 *       actually gets — opened by clicking the flame in either GUI;</li>
 *   <li>each crusher is a catalyst for a crushing category showing every
 *       {@code lava_infused_redux:crushing} recipe — including the runtime-injected
 *       raw-ore and cross-mod dust-conversion recipes — and clicking the progress arrow
 *       in the crusher GUI opens it;</li>
 *   <li>each infuser is a catalyst for an infusing category showing every
 *       {@code lava_infused_redux:infusing} recipe, and for its own fuel list — arrow
 *       and flame in the infuser GUI open them;</li>
 *   <li>twelve themed description pages (JEI's info page on an item) explain worldgen,
 *       the iron/gold chain, each machine kind at its live configured speed, the bonus
 *       fuel, the tool rules, the plain material round-trips, the glowing stone family,
 *       and the Forge Energy generators/batteries/cables at their live configured FE
 *       rates — attached to the items they are about.</li>
 * </ul>
 * Fuel listings are computed from the config when JEI (re)loads; change machine speeds or
 * the fuel-adjustment toggles then run {@code /jei reload} to refresh them.
 *
 * <p>26.1 note: vanilla no longer syncs recipe objects to clients at all (only display
 * data), so the crushing/infusing lists are built from NeoForge's client recipe resync,
 * which this plugin caches from {@link RecipesReceivedEvent} as soon as JEI loads it.
 * That resync only carries recipe types the mod opted into via
 * {@code OnDatapackSyncEvent.sendRecipes(...)} (see {@code LavaInfusedRedux.onDatapackSync})
 * — and JEI rebuilds its recipe list when the resync lands, so both categories fill on
 * world join.</p>
 */
@JeiPlugin
public final class LavaInfusedReduxJEIPlugin implements IModPlugin {
    private static final Logger LOGGER = com.mojang.logging.LogUtils.getLogger();

    /** Client recipe map from NeoForge's resync; empty until the first login. */
    private static RecipeMap clientRecipes = RecipeMap.EMPTY;

    static {
        // JEI only loads plugin classes on the client, so this listener is never registered
        // on a dedicated server; NeoForge never fires the event there either
        NeoForge.EVENT_BUS.addListener(LavaInfusedReduxJEIPlugin::onRecipesReceived);
    }

    private static void onRecipesReceived(final RecipesReceivedEvent event) {
        clientRecipes = event.getRecipeMap();
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "lava_infused_furnaces");
    }

    @Override
    public void registerCategories(final IRecipeCategoryRegistration registration) {
        final var guiHelper = registration.getJeiHelpers().getGuiHelper();
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            registration.addRecipeCategories(new LavaFuelCategory(guiHelper,
                    new ItemStack(LavaInfusedRedux.itemFor(tier).get()),
                    Component.translatable("lava_infused_redux.jei.category.fuels."
                            + tier.name().toLowerCase(java.util.Locale.ROOT)),
                    LavaJeiRecipeTypes.of(tier)));
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            registration.addRecipeCategories(new LavaFuelCategory(guiHelper,
                    new ItemStack(LavaInfusedRedux.crusherItemFor(tier).get()),
                    Component.translatable("lava_infused_redux.jei.category.crusher_fuels."
                            + tier.name().toLowerCase(java.util.Locale.ROOT)),
                    LavaJeiRecipeTypes.crusherFuelOf(tier)));
        }
        registration.addRecipeCategories(new CrusherRecipeCategory(guiHelper));
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            registration.addRecipeCategories(new LavaFuelCategory(guiHelper,
                    new ItemStack(LavaInfusedRedux.infuserItemFor(tier).get()),
                    Component.translatable("lava_infused_redux.jei.category.infuser_fuels."
                            + tier.name().toLowerCase(java.util.Locale.ROOT)),
                    LavaJeiRecipeTypes.infuserFuelOf(tier)));
        }
        registration.addRecipeCategories(new InfusingRecipeCategory(guiHelper));
    }

    @Override
    public void registerRecipes(final IRecipeRegistration registration) {
        registerDescriptions(registration);

        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            LOGGER.info("[lava_infused_redux] no client level during JEI recipe registration; "
                    + "adjusted fuel lists will populate after joining a world");
            return;
        }
        final FuelValues fuels = level.fuelValues();
        // one smelt/crush is SMELT_ITEM_TICKS base item-ticks
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            registration.addRecipes(LavaJeiRecipeTypes.of(tier),
                    fuelRecipes(fuels, Config.furnaceSpeed(tier), Config.ADJUST_FURNACE_FUEL_TO_SPEED.get(),
                            SMELT_ITEM_TICKS, Config.furnaceCoalBonusBurnTicks(),
                            Config.furnaceCoalBonusSpeedPercent()));
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            registration.addRecipes(LavaJeiRecipeTypes.crusherFuelOf(tier),
                    fuelRecipes(fuels, Config.crusherSpeed(tier), Config.ADJUST_CRUSHER_FUEL_TO_SPEED.get(),
                            SMELT_ITEM_TICKS, Config.crusherCoalBonusBurnTicks(),
                            Config.crusherCoalBonusSpeedPercent()));
        }
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            registration.addRecipes(LavaJeiRecipeTypes.infuserFuelOf(tier),
                    fuelRecipes(fuels, Config.infuserSpeed(tier), Config.ADJUST_INFUSER_FUEL_TO_SPEED.get(),
                            InfusingRecipe.DEFAULT_COOKING_TIME, Config.infuserCoalBonusBurnTicks(),
                            Config.infuserCoalBonusSpeedPercent()));
        }

        // crushing/infusing recipes live in NeoForge's client recipe resync (vanilla 26.1
        // syncs no recipe objects at all); by the time JEI (re)loads, login has filled it
        final List<CrushingRecipe> crushing = clientRecipes
                .byType(LavaInfusedRedux.CRUSHING.get())
                .stream()
                .map(holder -> holder.value())
                .toList();
        if (crushing.isEmpty()) {
            LOGGER.info("[lava_infused_redux] no crushing recipes in the client recipe map; "
                    + "run '/jei reload' after joining a world if the crusher category looks empty");
        } else {
            registration.addRecipes(LavaJeiRecipeTypes.CRUSHING, crushing);
        }
        final List<InfusingRecipe> infusing = clientRecipes
                .byType(LavaInfusedRedux.INFUSING.get())
                .stream()
                .map(holder -> holder.value())
                .toList();
        if (infusing.isEmpty()) {
            LOGGER.info("[lava_infused_redux] no infusing recipes in the client recipe map; "
                    + "run '/jei reload' after joining a world if the infusing category looks empty");
        } else {
            registration.addRecipes(LavaJeiRecipeTypes.INFUSING, infusing);
        }
    }

    /** Base ticks one smelt or crush takes (200 vanilla ticks/item at 100% speed). */
    private static final int SMELT_ITEM_TICKS = 200;

    /**
     * JEI description pages (the info page shown by pressing <b>i</b> on an item). Twelve
     * themed pages, each attached to the items it is about so the right page surfaces for
     * the right lookup: worldgen on the ores, the iron/gold raw-dust-ingot chain on its
     * items (including our legacy dusts), the stone family on its five blocks, one page
     * per machine kind carrying that tier's live configured speed, the bonus fuel page on
     * Lava-Infused Coal, the tool rules on all 20 tools, the plain material round-trips on
     * the coal/redstone/lapis/diamond items and storage blocks, and one page per Forge
     * Energy family carrying that tier's live configured FE rates. Machine and FE page
     * numbers follow the config — run {@code /jei reload} after changing them.
     */
    private static void registerDescriptions(final IRecipeRegistration registration) {
        final List<ItemStack> ores = new ArrayList<>();
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedMaterial material
                : com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.values()) {
            ores.add(new ItemStack(LavaInfusedRedux.oreItemFor(material).get()));
        }
        registration.addItemStackInfo(ores, page("desc.worldgen"));

        final List<ItemStack> chain = new ArrayList<>();
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedMaterial material
                : com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.values()) {
            if (material.rawId() == null) {
                continue;
            }
            chain.add(new ItemStack(LavaInfusedRedux.rawItemFor(material).get()));
            chain.add(new ItemStack(LavaInfusedRedux.itemFor(material).get()));
            chain.add(new ItemStack(LavaInfusedRedux.storageItemFor(material).get()));
            final var dust = LavaInfusedRedux.lavaDustItem(material);
            if (dust != null) {
                chain.add(new ItemStack(dust));
            }
        }
        // legacy/auto-detected dusts we register ourselves also belong to this page
        DustItems.ourDustItems().forEach(dust -> chain.add(new ItemStack(dust)));
        registration.addItemStackInfo(chain, page("desc.chain"));

        final List<ItemStack> stones = List.of(
                new ItemStack(LavaInfusedRedux.LAVA_INFUSED_STONE_ITEM.get()),
                new ItemStack(LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE_ITEM.get()),
                new ItemStack(LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE_ITEM.get()),
                new ItemStack(LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM.get()),
                new ItemStack(LavaInfusedRedux.LAVA_INFUSED_SMOOTH_STONE_ITEM.get()));
        registration.addItemStackInfo(stones, page("desc.stone"));

        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.itemFor(tier).get()),
                    page("desc.furnace", Config.furnaceSpeed(tier),
                            Config.furnaceCoalBonusSpeedPercent(),
                            Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get()));
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.crusherItemFor(tier).get()),
                    page("desc.crusher", Config.crusherSpeed(tier),
                            Config.crusherCoalBonusSpeedPercent(),
                            Config.CRUSHER_COAL_BONUS_OUTPUT_CHANCE.get()));
        }
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.infuserItemFor(tier).get()),
                    page("desc.infuser", Config.infuserSpeed(tier),
                            Config.infuserCoalBonusSpeedPercent(),
                            Config.INFUSER_COAL_BONUS_OUTPUT_CHANCE.get()));
        }

        for (final GeneratorTier tier : GeneratorTier.values()) {
            final int generation = Config.generatorGeneration(tier);
            final int transfer = Config.generatorTransfer(tier);
            registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.generatorItemFor(tier).get()),
                    page("desc.generator", generation,
                            Config.generatorCoalBonus(tier), Config.generatorCoalBonus(tier),
                            2 * Math.max(generation, transfer)));
        }
        for (final BatteryTier tier : BatteryTier.values()) {
            registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.batteryItemFor(tier).get()),
                    page("desc.battery", Config.batteryCapacity(tier), Config.batteryTransfer(tier)));
        }
        for (final CableTier tier : CableTier.values()) {
            registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.cableItemFor(tier).get()),
                    page("desc.cable", Config.cableTransfer(tier)));
        }
        registration.addItemStackInfo(new ItemStack(LavaInfusedRedux.LAVA_WRENCH.get()),
                page("desc.wrench"));

        registration.addIngredientInfo(LavaInfusedRedux.itemFor(
                        com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.COAL).get(),
                page("desc.fuel",
                        Config.furnaceCoalBonusBurnTicks() / 200,
                        Config.furnaceCoalBonusSpeedPercent(),
                        Config.FURNACE_COAL_BONUS_OUTPUT_CHANCE.get()));

        final List<ItemStack> tools = new ArrayList<>();
        LavaInfusedRedux.allToolItems().forEach(tool -> tools.add(new ItemStack(tool)));
        registration.addItemStackInfo(tools, page("desc.tools"));

        final List<ItemStack> materials = new ArrayList<>();
        for (final com.skylark193.lava_infused_redux.material.LavaInfusedMaterial material
                : java.util.List.of(com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.COAL,
                        com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.REDSTONE,
                        com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.LAPIS,
                        com.skylark193.lava_infused_redux.material.LavaInfusedMaterial.DIAMOND)) {
            materials.add(new ItemStack(LavaInfusedRedux.itemFor(material).get()));
            materials.add(new ItemStack(LavaInfusedRedux.storageItemFor(material).get()));
        }
        registration.addItemStackInfo(materials, page("desc.material"));
    }

    // page() (title + body components with guaranteed fallback text) comes from
    // JeiDescriptions, the single home of the page texts

    /**
     * Every fuel with the values one machine (furnace, crusher or infuser) running at
     * {@code speedPercent} will actually get. Lava-Infused Coal burns
     * {@code bonusBurnTicks} in our machines (the family's
     * {@code *CoalBonusBurnTicks} config; 0 falls back to vanilla's shorter value) and
     * runs the machine {@code bonusSpeedPercent}% faster while that fuel cycle burns —
     * matching the block entities' burn math. {@code baseItemTicks} is one item's cost
     * at 100% speed (200 for smelt/crush, 800 for infusing), so the items-per-fuel
     * figure reflects each machine's real pace.
     */
    private static List<LavaFuelRecipe> fuelRecipes(final FuelValues fuels, final int speedPercent,
                                                    final boolean adjust, final int baseItemTicks,
                                                    final int bonusBurnTicks, final int bonusSpeedPercent) {
        final List<LavaFuelRecipe> recipes = new ArrayList<>();
        for (final net.minecraft.world.item.Item fuelItem : fuels.fuelItems()) {
            final ItemStack stack = new ItemStack(fuelItem);
            final boolean bonus = com.skylark193.lava_infused_redux.machine.MachineBonus.isBonusFuel(stack);
            final int baseBurn = bonus && bonusBurnTicks > 0
                    ? bonusBurnTicks
                    : stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING, fuels);
            if (baseBurn <= 0) {
                continue;
            }
            final int effectiveSpeed = speedPercent + (bonus ? bonusSpeedPercent : 0);
            final int adjustedBurn = adjust
                    ? Math.max(1, (int) Math.ceil(baseBurn * (double)
                            com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity.TICK_SCALE
                            / effectiveSpeed))
                    : baseBurn;
            // progress per tick is speed/100 items; one item costs baseItemTicks ticks
            final double itemsPerFuel = adjustedBurn * (effectiveSpeed / 100.0) / baseItemTicks;
            recipes.add(new LavaFuelRecipe(stack, baseBurn, adjustedBurn, itemsPerFuel, bonus,
                    bonus ? bonusSpeedPercent : 0));
        }
        return recipes;
    }

    @Override
    public void registerRecipeCatalysts(final IRecipeCatalystRegistration registration) {
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            final var catalyst = LavaInfusedRedux.itemFor(tier).get();
            registration.addCraftingStation(RecipeTypes.SMELTING, catalyst);
            registration.addCraftingStation(RecipeTypes.SMELTING_FUEL, catalyst);
            registration.addCraftingStation(LavaJeiRecipeTypes.of(tier), catalyst);
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            final var catalyst = LavaInfusedRedux.crusherItemFor(tier).get();
            registration.addCraftingStation(LavaJeiRecipeTypes.CRUSHING, catalyst);
            registration.addCraftingStation(LavaJeiRecipeTypes.crusherFuelOf(tier), catalyst);
        }
        for (final LavaInfuserTier tier : LavaInfuserTier.values()) {
            final var catalyst = LavaInfusedRedux.infuserItemFor(tier).get();
            // deliberately NOT RecipeTypes.SMELTING: infusers never run smelting recipes
            registration.addCraftingStation(LavaJeiRecipeTypes.INFUSING, catalyst);
            registration.addCraftingStation(LavaJeiRecipeTypes.infuserFuelOf(tier), catalyst);
        }
    }

    @Override
    public void registerGuiHandlers(final IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(LavaFurnaceScreen.class, new LavaFurnaceGuiHandler());
        registration.addGuiContainerHandler(CrusherScreen.class, new LavaCrusherGuiHandler());
        registration.addGuiContainerHandler(LavaInfuserScreen.class, new LavaInfuserGuiHandler());
        registration.addGuiContainerHandler(GeneratorScreen.class, new LavaFeGuiHandlers.GeneratorGuiHandler());
        registration.addGuiContainerHandler(BatteryScreen.class, new LavaFeGuiHandlers.BatteryGuiHandler());
    }
}
