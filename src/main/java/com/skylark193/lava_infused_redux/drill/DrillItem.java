package com.skylark193.lava_infused_redux.drill;

import java.util.List;
import java.util.function.Consumer;

import com.skylark193.lava_infused_redux.fe.FeDataComponents;
import com.skylark193.lava_infused_redux.material.LavaInfusedToolTier;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * The Lava-Infused Drill (test content: no crafting recipe yet): one hand tool that
 * mines everything a diamond pickaxe, shovel or axe may mine, at our diamond tier's
 * speed and mining level, but deliberately weak as a weapon — exactly 1 attack damage
 * (the player's bare-hand base; it carries no attack-damage modifier at all).
 *
 * <p>Instead of durability it runs on Forge Energy: a 10,000 FE tank lives on the item
 * (the {@code drill_energy} data component, exposed as NeoForge's standard item energy
 * capability so generators, cables and the battery GUI's charge slot all refill it with
 * no drill-specific wiring). Every block broken costs {@link #BASE_COST_FE} FE plus an
 * enchantment surcharge — Efficiency and Fortune add their own per-level line items,
 * Silk Touch a flat one — and Unbreaking discounts the total by 10% per level up to a
 * hard 40% cut (see {@link #energyCostPerBlock}). An uncharged drill simply refuses to
 * mine: {@link #canDestroyBlock} gates the server-side break and
 * {@code DrillInteractions#onBreakSpeed} zeroes the mining speed on both sides.</p>
 */
public class DrillItem extends Item {
    /** Size of the drill's FE tank. */
    public static final int CAPACITY_FE = 10_000;
    /** FE spent per block broken, before enchantment adjustments. */
    public static final int BASE_COST_FE = 100;
    /** Extra FE per Efficiency level. */
    public static final int EFFICIENCY_EXTRA_FE = 50;
    /** Extra FE per Fortune level. */
    public static final int FORTUNE_EXTRA_FE = 100;
    /** Extra FE for having Silk Touch at all (any level). */
    public static final int SILK_TOUCH_EXTRA_FE = 200;
    /** FE discount per Unbreaking level, ... */
    public static final int UNBREAKING_REDUCTION_PERCENT = 10;
    /** ... hard-capped at this many levels worth (40% total). */
    public static final int MAX_UNBREAKING_REDUCTION_LEVELS = 4;

    public DrillItem(final Properties properties) {
        super(configure(properties));
    }

    /**
     * The multi-tool wiring. Vanilla's {@code Properties#pickaxe}/{@code axe}/{@code shovel}
     * helpers each overwrite {@code DataComponents.TOOL}, so an item that is three tool
     * kinds at once needs the component built by hand: first the diamond tier's
     * incorrect-for-drops deny rule (mining level), then one mines-and-drops rule per
     * vanilla mineable tag, all at our diamond speed. Attributes carry only an attack
     * speed modifier — no attack-damage modifier means the 1.0 bare-hand base stands.
     */
    private static Properties configure(final Properties properties) {
        final HolderGetter<Block> blocks =
                BuiltInRegistries.acquireBootstrapRegistrationLookup(BuiltInRegistries.BLOCK);
        final ToolMaterial tier = LavaInfusedToolTier.DIAMOND.material();
        return properties
                .enchantable(LavaInfusedToolTier.GOLD_ENCHANTABILITY)
                .component(DataComponents.TOOL, new Tool(
                        List.of(
                                Tool.Rule.deniesDrops(blocks.getOrThrow(tier.incorrectBlocksForDrops())),
                                Tool.Rule.minesAndDrops(
                                        blocks.getOrThrow(BlockTags.MINEABLE_WITH_PICKAXE), tier.speed()),
                                Tool.Rule.minesAndDrops(
                                        blocks.getOrThrow(BlockTags.MINEABLE_WITH_SHOVEL), tier.speed()),
                                Tool.Rule.minesAndDrops(
                                        blocks.getOrThrow(BlockTags.MINEABLE_WITH_AXE), tier.speed())),
                        1.0F,
                        // no durability component exists, but 0 keeps a future one from
                        // quietly draining the "durability" of a tool that has none
                        0,
                        true))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_SPEED,
                                new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.4F,
                                        AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build())
                .component(DataComponents.WEAPON, new Weapon(2, 0.0F));
    }

    /**
     * The FE price of one block with this stack's enchantments:
     * {@code (100 + 50/efficiency level + 100/fortune level + 200 if silk touch)}
     * discounted by {@code 10% per unbreaking level, hard-capped at 40%}.
     */
    public static int energyCostPerBlock(final ItemStack stack,
                                         final HolderLookup.RegistryLookup<Enchantment> enchantments) {
        final ItemEnchantments held = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        final int efficiency = held.getLevel(enchantments.getOrThrow(Enchantments.EFFICIENCY));
        final int fortune = held.getLevel(enchantments.getOrThrow(Enchantments.FORTUNE));
        final int silkTouch = held.getLevel(enchantments.getOrThrow(Enchantments.SILK_TOUCH));
        final int unbreaking = held.getLevel(enchantments.getOrThrow(Enchantments.UNBREAKING));

        final int surcharged = BASE_COST_FE
                + EFFICIENCY_EXTRA_FE * efficiency
                + FORTUNE_EXTRA_FE * fortune
                + (silkTouch > 0 ? SILK_TOUCH_EXTRA_FE : 0);
        final int reduction = UNBREAKING_REDUCTION_PERCENT
                * Math.min(unbreaking, MAX_UNBREAKING_REDUCTION_LEVELS);
        return surcharged * (100 - reduction) / 100;
    }

    /** FE currently in the stack's tank (component read; the handler's view of the same value). */
    public static int storedEnergy(final ItemStack stack) {
        return stack.getOrDefault(FeDataComponents.DRILL_ENERGY.get(), 0);
    }

    /**
     * Server-side break gate (checked by {@code ServerPlayerGameMode#destroyBlock}): an
     * uncharged drill is dead weight — creative players are exempt, as always.
     */
    @Override
    public boolean canDestroyBlock(final ItemStack stack, final BlockState state, final Level level,
                                   final BlockPos pos, final LivingEntity user) {
        if (!(user instanceof Player player) || player.hasInfiniteMaterials()) {
            return true;
        }
        final int cost = energyCostPerBlock(stack,
                level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
        return storedEnergy(stack) >= cost;
    }

    /**
     * Called right after a successful break: pay the FE bill. Creative players mine for
     * free (the tank is irrelevant there); on the rare race where the tank emptied
     * between gate and bill, we drain what is left rather than skip the block.
     *
     * <p>The write goes through {@link ItemAccess#forPlayerInteraction} — NeoForge's
     * access for the stack a player is actively using — not a bare
     * {@code forStack(stack)}: the interaction access commits through the player's
     * actual inventory slot, so the drained stack is the one they hold. (A provider
     * handed a stack copy would write into that copy and lose it; see FeCapabilities.)
     */
    @Override
    public boolean mineBlock(final ItemStack stack, final Level level, final BlockState state,
                             final BlockPos pos, final LivingEntity owner) {
        if (!level.isClientSide() && owner instanceof Player player
                && !player.hasInfiniteMaterials()
                && player.getItemInHand(InteractionHand.MAIN_HAND) == stack) {
            final EnergyHandler energy = ItemAccess
                    .forPlayerInteraction(player, InteractionHand.MAIN_HAND)
                    .getCapability(Capabilities.Energy.ITEM);
            if (energy != null) {
                final int cost = energyCostPerBlock(stack,
                        level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
                try (Transaction transaction = Transaction.openRoot()) {
                    energy.extract(Math.min(cost, energy.getAmountAsInt()), transaction);
                    transaction.commit();
                }
            }
        }
        return super.mineBlock(stack, level, state, pos, owner);
    }

    // 26.1's tooltip hook is vanilla's five-argument appendHoverText (the list-based one
    // older mods override is gone; the TooltipDisplay parameter carries the component
    // tooltips, ours append after it) — deprecated upstream, but still the real hook
    @Override
    public void appendHoverText(final ItemStack stack, final Item.TooltipContext context,
                                final TooltipDisplay display, final Consumer<Component> tooltip,
                                final TooltipFlag flag) {
        final int stored = storedEnergy(stack);
        tooltip.accept(Component.translatable("lava_infused_redux.item.drill.charge", stored, CAPACITY_FE));
        final int cost = energyCostPerBlock(stack,
                context.registries().lookupOrThrow(Registries.ENCHANTMENT));
        tooltip.accept(Component.translatable("lava_infused_redux.item.drill.cost", cost));
        if (stored < cost) {
            tooltip.accept(Component.translatable("lava_infused_redux.item.drill.low")
                    .withStyle(ChatFormatting.RED));
        }
    }
}
