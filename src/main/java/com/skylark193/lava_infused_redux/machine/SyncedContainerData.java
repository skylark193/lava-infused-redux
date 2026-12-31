package com.skylark193.lava_infused_redux.machine;

import net.minecraft.world.inventory.ContainerData;
import org.jspecify.annotations.Nullable;

/**
 * Menu-side view over a slice of a machine block entity's {@link ContainerData}.
 *
 * <p>Server menus read/write the block entity's live values so {@code
 * AbstractContainerMenu#broadcastChanges} pushes fresh stats every tick. Client menus
 * instead <em>cache</em> whatever the server pushes through {@code setData}: the derived
 * stats (effective speed including the Lava-Infused Coal bonus, items left on the current
 * fuel, bonus-fuel flag) are computed server-side and must not be recomputed from client
 * block-entity state, which never sees the bonus flag or live timers for those indices.
 * Caching them in the menu is what makes the info fly-outs show the real values.</p>
 */
public final class SyncedContainerData implements ContainerData {
    private final ContainerData source;
    private final int offset;
    private final int count;
    private final @Nullable int[] clientCache;

    public SyncedContainerData(final ContainerData source, final int offset, final int count,
                               final boolean clientSide) {
        this.source = source;
        this.offset = offset;
        this.count = count;
        this.clientCache = clientSide ? new int[count] : null;
    }

    @Override
    public int get(final int index) {
        return clientCache != null ? clientCache[index] : source.get(offset + index);
    }

    @Override
    public void set(final int index, final int value) {
        if (clientCache != null) {
            clientCache[index] = value;
        } else {
            source.set(offset + index, value);
        }
    }

    @Override
    public int getCount() {
        return count;
    }
}
