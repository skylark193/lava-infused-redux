package com.skylark193.lava_infused_redux.compat.jei;

import java.util.ArrayList;
import java.util.List;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.client.LavaFurnaceScreen;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.crusher.CrushingRecipe;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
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
 *   <li>each furnace additionally exposes a speed-adjusted fuel category listing every
 *       fuel with the burn time and items-per-fuel that tier actually gets;</li>
 *   <li>each crusher is a catalyst for a crushing category showing every
 *       {@code lava_infused_redux:crushing} recipe — including the runtime-injected
 *       raw-ore and cross-mod dust-conversion recipes.</li>
 * </ul>
 * Fuel listings are computed from the config when JEI (re)loads; change furnace speeds or
 * the fuel-adjustment toggle then run {@code /jei reload} to refresh them.
 *
 * <p>26.1 note: vanilla no longer syncs recipe objects to clients at all (only display
 * data), so the crushing list is built from NeoForge's client recipe resync, which this
 * plugin caches from {@link RecipesReceivedEvent} as soon as JEI loads it.</p>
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
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            registration.addRecipeCategories(new LavaFuelCategory(
                    registration.getJeiHelpers().getGuiHelper(), tier, LavaJeiRecipeTypes.of(tier)));
        }
        registration.addRecipeCategories(new CrusherRecipeCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(final IRecipeRegistration registration) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            LOGGER.info("[lava_infused_redux] no client level during JEI recipe registration; "
                    + "adjusted fuel lists will populate after joining a world");
            return;
        }
        final FuelValues fuels = level.fuelValues();
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            final int speed = Config.furnaceSpeed(tier);
            final boolean adjust = Config.ADJUST_FURNACE_FUEL_TO_SPEED.get();
            final List<LavaFuelRecipe> recipes = new ArrayList<>();
            for (final net.minecraft.world.item.Item fuelItem : fuels.fuelItems()) {
                final ItemStack stack = new ItemStack(fuelItem);
                final int baseBurn = stack.getBurnTime(net.minecraft.world.item.crafting.RecipeType.SMELTING, fuels);
                if (baseBurn <= 0) {
                    continue;
                }
                final int adjustedBurn = adjust
                        ? Math.max(1, (int) Math.ceil(baseBurn * (double)
                                com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity.TICK_SCALE / speed))
                        : baseBurn;
                // progress per tick is speed/100 items; total per item is 200 ticks
                final double itemsPerFuel = adjustedBurn * (speed / 100.0) / 200.0;
                recipes.add(new LavaFuelRecipe(stack, speed, baseBurn, adjustedBurn, itemsPerFuel));
            }
            registration.addRecipes(LavaJeiRecipeTypes.of(tier), recipes);
        }

        // crushing recipes live in NeoForge's client recipe resync (vanilla 26.1 syncs no
        // recipe objects at all); by the time JEI (re)loads, login has already filled it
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
            registration.addCraftingStation(LavaJeiRecipeTypes.CRUSHING,
                    LavaInfusedRedux.crusherItemFor(tier).get());
        }
    }

    @Override
    public void registerGuiHandlers(final IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(LavaFurnaceScreen.class, new LavaFurnaceGuiHandler());
    }
}
