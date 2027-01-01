package com.skylark193.lava_infused_redux.material;

import java.util.Locale;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;

/**
 * The five tool kinds every Lava-Infused tier is crafted in. Sword/pickaxe/shovel use the
 * same attack-damage/attack-speed baselines across all tiers (vanilla's), while axe and hoe
 * baselines differ per vanilla material and come from {@link LavaInfusedToolTier}.
 */
public enum ToolKind {
    PICKAXE("Pickaxe", 1.0F, -2.8F),
    SHOVEL("Shovel", 1.5F, -3.0F),
    AXE("Axe", 0.0F, 0.0F),
    SWORD("Sword", 3.0F, -2.4F),
    HOE("Hoe", 0.0F, 0.0F);

    private final String displayName;
    private final float damageBaseline;
    private final float speedBaseline;

    ToolKind(final String displayName, final float damageBaseline, final float speedBaseline) {
        this.displayName = displayName;
        this.damageBaseline = damageBaseline;
        this.speedBaseline = speedBaseline;
    }

    /** Registry path fragment ("pickaxe"), appended to the tier prefix. */
    public String path() {
        return name().toLowerCase(Locale.ROOT);
    }

    public String displayName() {
        return displayName;
    }

    /** Build the tool item, mirroring how vanilla 26.1 registers its own tools. */
    public Item create(final LavaInfusedToolTier tier, final ResourceKey<Item> key) {
        final Item.Properties properties = new Item.Properties().setId(key);
        return switch (this) {
            case PICKAXE -> new Item(properties.pickaxe(tier.material(), damageBaseline, speedBaseline));
            case SWORD -> new Item(properties.sword(tier.material(), damageBaseline, speedBaseline));
            case SHOVEL -> new ShovelItem(tier.material(), damageBaseline, speedBaseline, properties);
            case AXE -> new AxeItem(tier.material(), tier.axeDamageBaseline(), tier.axeSpeedBaseline(), properties);
            case HOE -> new HoeItem(tier.material(), tier.hoeDamageBaseline(), tier.hoeSpeedBaseline(), properties);
        };
    }
}
