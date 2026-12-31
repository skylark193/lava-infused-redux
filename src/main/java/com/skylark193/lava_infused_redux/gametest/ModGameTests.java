package com.skylark193.lava_infused_redux.gametest;

import java.util.List;

import com.skylark193.lava_infused_redux.LavaInfusedRedux;
import com.skylark193.lava_infused_redux.furnace.LavaFurnaceBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import com.mojang.serialization.MapCodec;

import net.neoforged.neoforge.event.RegisterGameTestsEvent;

/**
 * In-world game tests for machine placement — the class of bug that shipped in v0.7.0:
 * the furnace block entity grew its inventory in the constructor via {@code list.add()},
 * which throws on a fixed-size 26.1 {@code NonNullList} and crashed the game the moment
 * a furnace was placed. Headless build/gametest runs never constructed a furnace BE, so
 * nothing else caught it. Run with {@code ./gradlew runGameTestServer}.
 */
public final class ModGameTests {
    private ModGameTests() {
    }

    public static void register(final RegisterGameTestsEvent event) {
        event.registerTest(LavaInfusedRedux.id("furnace_bonus_slot"),
                new FurnaceBonusSlotTest(new TestData<>(
                        event.registerEnvironment(LavaInfusedRedux.id("empty_batch"),
                                new TestEnvironmentDefinition.AllOf(List.of())),
                        // vanilla's bundled empty template: a plain 3x3 air platform
                        Identifier.withDefaultNamespace("empty"),
                        100, 0, true)));
    }

    private static final class FurnaceBonusSlotTest extends GameTestInstance {
        FurnaceBonusSlotTest(final TestData<Holder<TestEnvironmentDefinition<?>>> info) {
            super(info);
        }

        @Override
        public void run(final GameTestHelper helper) {
            // this throws (pre-fix) exactly like BlockItem#placeBlock does in-game
            final BlockPos pos = new BlockPos(1, 1, 0);
            helper.setBlock(pos, LavaInfusedRedux.LAVA_FURNACE.get().defaultBlockState());

            final BlockEntity blockEntity = helper.getLevel().getBlockEntity(helper.absolutePos(pos));
            if (!(blockEntity instanceof LavaFurnaceBlockEntity furnace)) {
                helper.fail("placing a lava-infused furnace should create its block entity", pos);
                return;
            }
            helper.assertTrue(furnace.getContainerSize() == LavaFurnaceBlockEntity.SLOT_BONUS + 1,
                    "furnace should carry a fourth bonus output slot");
            helper.assertTrue(!furnace.canPlaceItem(LavaFurnaceBlockEntity.SLOT_BONUS, new ItemStack(Items.COAL)),
                    "the bonus slot must never accept inserted items");
            helper.assertTrue(containsSlot(furnace.getSlotsForFace(Direction.DOWN),
                            LavaFurnaceBlockEntity.SLOT_BONUS),
                    "the bonus slot should be extractable through the bottom face");
            helper.succeed();
        }

        private static boolean containsSlot(final int[] slots, final int slot) {
            for (final int candidate : slots) {
                if (candidate == slot) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public MapCodec<? extends GameTestInstance> codec() {
            // registered through RegisterGameTestsEvent in code; never data-driven
            throw new UnsupportedOperationException("lava_infused_redux game tests are code-only");
        }

        @Override
        protected MutableComponent typeDescription() {
            return Component.literal("lava_infused_redux");
        }
    }
}
