package com.skylark193.lava_infused_redux.worldgen;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.skylark193.lava_infused_redux.LavaInfusedRedux;

import net.minecraft.resources.Identifier;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;

/**
 * Tracks which chunks have already been through a retroactive generation pass, per ore type,
 * so retrogen is strictly one-time per chunk. Stored in the overworld's level data
 * (level.dat) under {@code lava_infused_redux:retrogen}.
 */
public class RetrogenSavedData extends SavedData {
    private static final Codec<RetrogenSavedData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.LONG.listOf().fieldOf("processed_stone").forGetter(data -> List.copyOf(data.processedStone)),
            Codec.LONG.listOf().fieldOf("processed_deepslate").forGetter(data -> List.copyOf(data.processedDeepslate))
    ).apply(instance, (stone, deepslate) -> new RetrogenSavedData(new HashSet<>(stone), new HashSet<>(deepslate))));

    public static final SavedDataType<RetrogenSavedData> TYPE = new SavedDataType<>(
            Identifier.fromNamespaceAndPath(LavaInfusedRedux.MODID, "retrogen"),
            RetrogenSavedData::new,
            CODEC);

    private final Set<Long> processedStone = new HashSet<>();
    private final Set<Long> processedDeepslate = new HashSet<>();

    private RetrogenSavedData(Set<Long> stone, Set<Long> deepslate) {
        this.processedStone.addAll(stone);
        this.processedDeepslate.addAll(deepslate);
    }

    public RetrogenSavedData() {}

    public boolean isStoneProcessed(long packedChunkPos) {
        return processedStone.contains(packedChunkPos);
    }

    public boolean isDeepslateProcessed(long packedChunkPos) {
        return processedDeepslate.contains(packedChunkPos);
    }

    public void markStoneProcessed(long packedChunkPos) {
        if (processedStone.add(packedChunkPos)) {
            setDirty();
        }
    }

    public void markDeepslateProcessed(long packedChunkPos) {
        if (processedDeepslate.add(packedChunkPos)) {
            setDirty();
        }
    }
}
