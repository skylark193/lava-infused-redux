package com.skylark193.lava_infused_redux.client;

import com.mojang.serialization.MapCodec;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * The condition behind the drill's spin-while-mining item model (hand-written
 * {@code items/lava_infused_drill.json}): true exactly while the holder is mid-swing —
 * vanilla flips {@code LivingEntity.swinging} on every mining hit and attack swing, so
 * the bit texture's animation strip only plays while the drill is actually being
 * worked. GUI and fixed (item-frame) displays never see a swinging owner and stay on
 * the static model.
 */
public record IsDrillMining() implements ConditionalItemModelProperty {
    public static final MapCodec<IsDrillMining> MAP_CODEC = MapCodec.unit(new IsDrillMining());

    @Override
    public boolean get(final ItemStack stack, final ClientLevel level, final LivingEntity owner,
                       final int seed, final ItemDisplayContext displayContext) {
        return displayContext != ItemDisplayContext.GUI
                && owner != null && owner.swinging;
    }

    @Override
    public MapCodec<IsDrillMining> type() {
        return MAP_CODEC;
    }
}
