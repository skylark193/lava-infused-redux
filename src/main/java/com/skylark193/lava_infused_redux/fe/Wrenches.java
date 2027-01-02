package com.skylark193.lava_infused_redux.fe;

import java.util.List;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What counts as a wrench for this mod's FE interactions. Our own Lava-Infused Wrench is
 * registered into every tag below by datagen, and {@link #isWrench} accepts anything any
 * of those tags claims — so other mods can hand their wrenches to our machines by adding
 * them to one shared tag (the {@code c:} convention namespace, the NeoForge namespace,
 * or the legacy Forge one their ports still respect), and our wrench is recognised by
 * any mod that reads those same tags.
 */
public final class Wrenches {
    /** This mod's wrench tag: our wrench is in it; packs may add more wrenches to it. */
    public static final TagKey<Item> WRENCHES = wrenchTag("lava_infused_redux", "wrenches");

    /** Every tag {@link #isWrench} consults — see the class doc for the compat contract. */
    private static final List<TagKey<Item>> ALL_WRENCH_TAGS = List.of(
            WRENCHES,
            wrenchTag("c", "wrenches"),
            wrenchTag("neoforge", "wrenches"),
            wrenchTag("forge", "wrenches"));

    private Wrenches() {
    }

    /** True when {@code stack} is our wrench or a wrench another mod tagged as one. */
    public static boolean isWrench(final ItemStack stack) {
        return !stack.isEmpty()
                && ALL_WRENCH_TAGS.stream().anyMatch(stack::is);
    }

    /** {@link #isWrench} without the item in hand: the player's main hand. */
    public static boolean holdingWrench(final net.minecraft.world.entity.player.Player player) {
        return isWrench(player.getMainHandItem());
    }

    private static TagKey<Item> wrenchTag(final String namespace, final String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }
}
