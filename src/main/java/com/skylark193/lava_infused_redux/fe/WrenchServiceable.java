package com.skylark193.lava_infused_redux.fe;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * Implemented by every FE machine and cable: the wrench's configure action applied to one
 * face. Machines cycle the clicked face's {@link EnergyIoMode}; cables switch their whole
 * run's {@link CableTransferMode}. Called on the server only — the {@link
 * WrenchInteractions} entry points already gate the side and run this after the sneak/
 * instant-break check.
 */
public interface WrenchServiceable {
    void wrenchConfigure(Level level, BlockPos pos, Direction face, Player player);
}
