package com.ssbleach.wide;

import com.ssbleach.hueco.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A crystal taller than a person, drawn whole by the block it stands on. The blocks it passes through are {@link Core}s: nothing to see, and solid. */
public final class GreatCrystal extends Block {
    public static final int KINDS = 4;
    public static final IntegerProperty KIND = IntegerProperty.create("kind", 0, KINDS - 1), TURN = IntegerProperty.create("turn", 0, 3);
    /** The blocks each kind fills, from its foot: x, y, z. Written to match tools/wide.py. */
    static final int[][][] FILLS = {
            {{0, 1, 0}, {0, 2, 0}, {0, 3, 0}, {0, 4, 0}, {0, 5, 0}, {0, 6, 0}, {1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {1, 1, 0}, {-1, 1, 0}, {0, 1, 1}, {0, 1, -1}},
            {{0, 1, 0}, {1, 1, 0}, {1, 2, 0}, {1, 3, 0}, {2, 3, 0}, {2, 4, 0}, {-1, 0, 0}, {-1, 1, 0}, {-2, 2, 0}},
            {{0, 1, 0}, {0, 2, 0}, {0, 3, 0}, {1, 0, 1}, {1, 1, 1}, {-1, 0, 1}, {-1, 1, 1}, {0, 0, -1}, {0, 1, -1}},
            {{0, 1, 0}, {0, 2, 0}, {1, 0, 0}, {1, 1, 0}, {0, 0, 1}, {0, 1, 1}}};

    public GreatCrystal(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(KIND, 0).setValue(TURN, 0));
    }

    static BlockPos fill(BlockPos foot, int[] f, int turn) {
        int[] at = com.ssbleach.forest.MenosTrunk.turned(f[0], f[2], turn);
        return foot.offset(at[0], f[1], at[1]);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(KIND, TURN);
    }

    @Override
    public VoxelShape getOcclusionShape(BlockState s, BlockGetter level, BlockPos pos) {
        return Shapes.empty();
    }

    @Override
    public void onRemove(BlockState s, Level level, BlockPos pos, BlockState now, boolean moved) {
        if (!now.is(this)) {
            for (int[] f : FILLS[s.getValue(KIND)]) {
                BlockPos p = fill(pos, f, s.getValue(TURN));
                if (level.getBlockState(p).is(ModBlocks.CRYSTAL_CORE.get())) {
                    level.removeBlock(p, false);
                }
            }
        }
        super.onRemove(s, level, pos, now, moved);
    }

    /** Part of a great crystal. Breaking it breaks the crystal. */
    public static final class Core extends Block {
        public Core(Properties p) {
            super(p);
        }

        @Override
        public RenderShape getRenderShape(BlockState s) {
            return RenderShape.INVISIBLE;
        }

        @Override
        public VoxelShape getOcclusionShape(BlockState s, BlockGetter level, BlockPos pos) {
            return Shapes.empty();
        }

        @Override
        public float getShadeBrightness(BlockState s, BlockGetter level, BlockPos pos) {
            return 1;
        }

        @Override
        public boolean propagatesSkylightDown(BlockState s, BlockGetter level, BlockPos pos) {
            return true;
        }

        private static BlockPos foot(LevelReader level, BlockPos pos) {
            for (BlockPos q : BlockPos.betweenClosed(pos.offset(-2, -7, -2), pos.offset(2, 0, 2))) {
                BlockState s = level.getBlockState(q);
                if (s.getBlock() instanceof GreatCrystal) {
                    for (int[] f : FILLS[s.getValue(KIND)]) {
                        if (fill(q, f, s.getValue(TURN)).equals(pos)) {
                            return q.immutable();
                        }
                    }
                }
            }
            return null;
        }

        @Override
        public void playerDestroy(Level level, net.minecraft.world.entity.player.Player who, BlockPos pos, BlockState s, net.minecraft.world.level.block.entity.BlockEntity e, net.minecraft.world.item.ItemStack with) {
            super.playerDestroy(level, who, pos, s, e, with);
            BlockPos foot = foot(level, pos);
            if (foot != null) {
                level.destroyBlock(foot, true, who);
            }
        }

        @Override
        public net.minecraft.world.item.ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState s) {
            return new net.minecraft.world.item.ItemStack(ModBlocks.GREAT_CRYSTAL.get());
        }
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext c) {
        BlockState s = defaultBlockState().setValue(KIND, c.getLevel().random.nextInt(KINDS)).setValue(TURN, c.getLevel().random.nextInt(4));
        return s;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState s, net.minecraft.world.entity.LivingEntity who, net.minecraft.world.item.ItemStack with) {
        for (int[] f : FILLS[s.getValue(KIND)]) {
            BlockPos p = fill(pos, f, s.getValue(TURN));
            if (level.getBlockState(p).canBeReplaced()) {
                level.setBlock(p, ModBlocks.CRYSTAL_CORE.get().defaultBlockState(), 3);
            }
        }
    }

    @Override
    public BlockState rotate(BlockState s, net.minecraft.world.level.block.Rotation r) {
        return s.setValue(TURN, Math.floorMod(s.getValue(TURN) + r.ordinal(), 4));
    }
}
