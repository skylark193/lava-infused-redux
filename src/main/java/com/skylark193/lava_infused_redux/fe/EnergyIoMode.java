package com.skylark193.lava_infused_redux.fe;

import java.util.Locale;

import net.minecraft.network.chat.Component;

/**
 * Per-face Forge Energy role for generators and batteries, cycled in-world by
 * sneak-right-clicking a face. One value per side, persisted with the block entity.
 *
 * <ul>
 *   <li>{@link #INPUT}: the face accepts energy pushed into it (up to the tier's
 *       transfer rate); pushing out of this face is refused.</li>
 *   <li>{@link #OUTPUT}: the face supplies energy — the machine pushes into adjacent
 *       handlers each tick, and adjacent handlers may also extract through it;
 *       pushing energy <i>into</i> this face is refused.</li>
 *   <li>{@link #OFF}: the face exposes no energy handler at all.</li>
 * </ul>
 */
public enum EnergyIoMode {
    INPUT,
    OUTPUT,
    OFF;

    /** The next mode in the sneak-click cycle: INPUT → OUTPUT → OFF → INPUT. */
    public EnergyIoMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public Component displayName() {
        return Component.translatable("lava_infused_redux.fe.io." + name().toLowerCase(Locale.ROOT));
    }
}
