package com.skylark193.lava_infused_redux.drill;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.energy.EnergyHandler;

/**
 * Game-bus wiring for the Lava-Infused Drill.
 *
 * <p>{@link #onBreakSpeed} is the mining gate on both sides: with an uncharged (or
 * under-charged) drill in hand, the mining speed drops to 0, so the crosshair
 * progress never completes and the client draws the block as unbreakable — matching
 * the server's refusal in {@link DrillItem#canDestroyBlock}. The drill's FE tank is
 * network-synchronized, so both sides price and check the break identically.</p>
 */
public final class DrillInteractions {
    private DrillInteractions() {
    }

    public static void onBreakSpeed(final PlayerEvent.BreakSpeed event) {
        final var player = event.getEntity();
        if (player.hasInfiniteMaterials()) {
            return; // creative: the tank is irrelevant, mine freely
        }
        final ItemStack stack = player.getMainHandItem();
        if (!(stack.getItem() instanceof DrillItem)) {
            return;
        }
        final EnergyHandler energy = ItemAccess.forStack(stack).getCapability(Capabilities.Energy.ITEM);
        final int cost = DrillItem.energyCostPerBlock(stack,
                player.registryAccess().lookupOrThrow(Registries.ENCHANTMENT));
        if (energy == null || energy.getAmountAsInt() < cost) {
            event.setNewSpeed(0.0F);
        }
    }
}
