package com.skylark193.lava_infused_redux.fe;

import net.minecraft.world.item.Item;

/**
 * The Lava-Infused Wrench: this mod's machine service tool (see {@link WrenchInteractions}
 * for what it does to FE blocks). Deliberately a plain, durable item — the wrench is a
 * configuration key, not a mining tool, and never wears out. It carries no extra
 * capability of its own: the mod's FE blocks recognise it through {@link Wrenches}, and
 * other mods can recognise it through the shared wrench tags.
 */
public class WrenchItem extends Item {
    public WrenchItem(final Properties properties) {
        super(properties);
    }
}
