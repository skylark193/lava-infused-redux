package com.skylark193.lava_infused_redux.compat;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import com.skylark193.lava_infused_redux.Config;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.crusher.CrusherTier;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceTier;
import com.skylark193.lava_infused_redux.machine.MachineBonus;
import com.skylark193.lava_infused_redux.material.LavaInfusedMaterial;
import com.skylark193.lava_infused_redux.material.LavaInfusedToolTier;
import com.skylark193.lava_infused_redux.material.ToolKind;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.tooltip.TooltipLocation;
import net.neoforged.neoforge.event.RegisterTooltipAppendersEvent;

/**
 * Player-facing tooltip lines for every piece of mod content: what an item is for, the
 * numbers behind it, and where it fits in the mod's chains — so hovering an item in an
 * inventory, looking it up in JEI (its item tooltips go through the same vanilla tooltip
 * assembly), or checking a recipe answers "what does this do / where does this come from"
 * without leaving the game.
 *
 * <p>26.1: the old {@code ItemDescriptionEvent} is gone; tooltip additions are registered
 * as {@link net.neoforged.neoforge.common.tooltip.TooltipAppender}s on the mod bus, and
 * run for every item at render time. Config-driven values (machine speeds, bonus-fuel
 * numbers) are read live, and the JEI-hint lines only appear when JEI is loaded.</p>
 */
public final class ItemInfoTooltips {
    private ItemInfoTooltips() {
    }

    /** Registers the appender (mod bus, client — called from the client mod class). */
    public static void registerOn(final net.neoforged.bus.api.IEventBus modEventBus) {
        modEventBus.addListener(ItemInfoTooltips::onRegisterAppenders);
    }

    private static void onRegisterAppenders(final RegisterTooltipAppendersEvent event) {
        // between the (unused) custom lore section and the data-component tooltips: right
        // under the item name for our items, ahead of durability/repair info on tools
        event.registerAppender(TooltipLocation.POST_CUSTOM, ItemInfoTooltips::appendInfo);
    }

    private static void appendInfo(final ItemStack stack, final Item.TooltipContext context,
                                   final net.minecraft.world.item.component.TooltipDisplay display,
                                   final Player player, final net.minecraft.world.item.TooltipFlag flag,
                                   final Consumer<Component> adder) {
        final List<Component> info = infoFor(stack.getItem(), player);
        if (info.isEmpty()) {
            return;
        }
        adder.accept(Component.empty());
        info.forEach(adder);
    }

    private static List<Component> infoFor(final Item item, final Player player) {
        final List<Component> info = new ArrayList<>();

        // stone family
        if (item == LavaInfusedRedux.LAVA_INFUSED_STONE_ITEM.get()
                || item == LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE_ITEM.get()) {
            gray(info, "tooltip.stone.glow");
            return info;
        }
        if (item == LavaInfusedRedux.LAVA_INFUSED_COBBLESTONE_ITEM.get()) {
            gray(info, "tooltip.cobble.smelt", name(LavaInfusedRedux.LAVA_INFUSED_STONE_ITEM.get()));
            return info;
        }
        if (item == LavaInfusedRedux.LAVA_INFUSED_COBBLED_DEEPSLATE_ITEM.get()) {
            gray(info, "tooltip.cobble.smelt", name(LavaInfusedRedux.LAVA_INFUSED_DEEPSLATE_ITEM.get()));
            return info;
        }

        // materials: ores, material items, storage blocks, raw ores, census dusts
        for (final LavaInfusedMaterial material : LavaInfusedMaterial.values()) {
            if (item == LavaInfusedRedux.oreItemFor(material).get()) {
                oreLines(info, material);
                return info;
            }
            if (item == LavaInfusedRedux.itemFor(material).get()) {
                if (material == LavaInfusedMaterial.COAL) {
                    coalFuelLines(info, player);
                }
                return info;
            }
            if (item == LavaInfusedRedux.storageItemFor(material).get()) {
                gray(info, "tooltip.storage", name(LavaInfusedRedux.itemFor(material).get()));
                return info;
            }
            if (material.rawId() != null && item == LavaInfusedRedux.rawItemFor(material).get()) {
                gray(info, "tooltip.raw.cook", name(LavaInfusedRedux.itemFor(material).get()));
                final Item dust = LavaInfusedRedux.lavaDustItem(material);
                if (dust != null) {
                    gray(info, "tooltip.raw.crush", name(dust));
                }
                return info;
            }
            if (material.rawId() != null && item == LavaInfusedRedux.lavaDustItem(material)) {
                gray(info, "tooltip.dust.cook", name(LavaInfusedRedux.itemFor(material).get()));
                gray(info, "tooltip.dust.made", name(LavaInfusedRedux.rawItemFor(material).get()));
                return info;
            }
        }

        // tools: one stat header + the mining-level/repair rule
        for (final LavaInfusedToolTier tier : LavaInfusedToolTier.values()) {
            for (final ToolKind kind : ToolKind.values()) {
                if (item == LavaInfusedRedux.toolItemFor(tier, kind).get()) {
                    gray(info, "tooltip.tool");
                    gray(info, "tooltip.tool.level", Component.literal(tier.displayName()));
                    return info;
                }
            }
        }

        // furnaces and crushers
        for (final LavaFurnaceTier tier : LavaFurnaceTier.values()) {
            if (item == LavaInfusedRedux.itemFor(tier).get()) {
                gray(info, "tooltip.furnace.speed", Config.furnaceSpeed(tier));
                gray(info, "tooltip.furnace.bonus", bonusChancePercent());
                if (ModList.get().isLoaded("jei")) {
                    gray(info, "tooltip.furnace.jei");
                }
                return info;
            }
        }
        for (final CrusherTier tier : CrusherTier.values()) {
            if (item == LavaInfusedRedux.crusherItemFor(tier).get()) {
                gray(info, "tooltip.crusher.speed", Config.crusherSpeed(tier));
                gray(info, "tooltip.crusher.hopper");
                if (ModList.get().isLoaded("jei")) {
                    gray(info, "tooltip.crusher.jei");
                }
                return info;
            }
        }
        return List.of();
    }

    private static void oreLines(final List<Component> info, final LavaInfusedMaterial material) {
        gray(info, "tooltip.ore.replaces", Component.literal(material.displayName()));
        final Item drop = material.rawId() != null
                ? LavaInfusedRedux.rawItemFor(material).get()
                : LavaInfusedRedux.itemFor(material).get();
        gray(info, "tooltip.ore.drops", name(drop));
        final Item crushOutput = material.rawId() != null
                ? LavaInfusedRedux.lavaDustItem(material)
                : LavaInfusedRedux.itemFor(material).get();
        if (crushOutput != null) {
            gray(info, "tooltip.ore.process",
                    name(LavaInfusedRedux.itemFor(material).get()), name(crushOutput));
        }
    }

    /**
     * Lava-Infused Coal's fuel numbers: the in-mod bonus (longer burn, speed boost,
     * bonus-output roll) straight from {@link MachineBonus} so the tooltip can never drift
     * from the machine math, plus the vanilla-facing burn time as the loaded datapack
     * defines it when a world is available.
     */
    private static void coalFuelLines(final List<Component> info, final Player player) {
        if (player != null) {
            final int vanillaBurn = new ItemStack(LavaInfusedRedux.itemFor(LavaInfusedMaterial.COAL).get())
                    .getBurnTime(RecipeType.SMELTING, player.level().fuelValues());
            if (vanillaBurn > 0) {
                gray(info, "tooltip.coal.vanilla", vanillaBurn / 200);
            }
        }
        gray(info, "tooltip.coal.bonus",
                MachineBonus.BONUS_BURN_TICKS / 200,
                MachineBonus.SPEED_BONUS_PERCENT,
                bonusChancePercent());
    }

    private static int bonusChancePercent() {
        return (int) Math.round(MachineBonus.DOUBLE_OUTPUT_CHANCE * 100);
    }

    private static Component name(final Item item) {
        return Component.translatable(item.getDescriptionId());
    }

    private static void gray(final List<Component> info, final String key, final Object... args) {
        info.add(Component.translatable("lava_infused_redux." + key, args)
                .withStyle(ChatFormatting.GRAY));
    }
}
