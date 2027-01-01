package com.skylark193.lava_infused_redux.fe;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;

/**
 * How a cable splits its per-insert budget between the handlers connected to its other
 * faces. Cycled in-world by sneak-right-clicking any cable; persisted with the block
 * entity and shown by Jade.
 *
 * <ul>
 *   <li>{@link #FIRST_FOUND}: faces in fixed order (down, up, north, south, west, east);
 *       the first connections take the whole budget before later ones see anything.</li>
 *   <li>{@link #ROUND_ROBIN}: same fixed order, but each insert starts at the next face,
 *       so several consumers connected to one cable get energy evenly over time.</li>
 *   <li>{@link #RANDOM_FILL}: a fresh shuffle per insert — even sharing without the
 *       fixed order's bias.</li>
 * </ul>
 */
public enum CableTransferMode {
    FIRST_FOUND,
    ROUND_ROBIN,
    RANDOM_FILL;

    /** The next mode in the sneak-click cycle. */
    public CableTransferMode next() {
        return values()[(ordinal() + 1) % values().length];
    }

    public Component displayName() {
        return Component.translatable("lava_infused_redux.fe.cable_mode." + name().toLowerCase(Locale.ROOT));
    }

    /**
     * The face order one distribution pass should use. {@code base} is this cable's
     * faces minus any that connect to another cable of the same run (those are served
     * from the shared pool, never face-to-face); {@code cursor} is the cable's
     * round-robin counter; {@code random} shuffles for the RANDOM mode.
     */
    public List<Direction> orderedTargets(final List<Direction> base, final int cursor,
                                          final RandomSource random) {
        final List<Direction> out = new ArrayList<>(base);
        switch (this) {
            case FIRST_FOUND -> {}
            case ROUND_ROBIN -> {
                final int start = Math.floorMod(cursor, out.size());
                Collections.rotate(out, -start);
            }
            case RANDOM_FILL -> {
                // Fisher-Yates driven by the level's RandomSource (Collections.shuffle
                // wants a java.util.Random, which RandomSource is no longer)
                for (int i = out.size() - 1; i > 0; i--) {
                    Collections.swap(out, i, random.nextInt(i + 1));
                }
            }
        }
        return out;
    }
}
