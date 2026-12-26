package com.ssbleach.seireitei;

import com.ssbleach.hueco.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** A slope of round tiles. It turns corners the way stairs do, and always lies right side up. */
public final class RoofTiles extends StairBlock {
    public RoofTiles(Properties p) {
        super(() -> ModBlocks.PAVING.get().defaultBlockState(), p);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext c) {
        BlockState s = super.getStateForPlacement(c);
        return s == null ? null : s.setValue(HALF, Half.BOTTOM);
    }

    /** @param up the way the slope climbs */
    static BlockState slope(Direction up) {
        return ModBlocks.ROOF_TILES.get().defaultBlockState().setValue(FACING, up);
    }

    /** An outside corner that climbs towards both {@code up} and the direction to its left. */
    static BlockState corner(Direction up) {
        return slope(up).setValue(SHAPE, StairsShape.OUTER_LEFT);
    }
}
