package com.example.taczhelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

/** 設計図の座標(x右, y上, z前)を、向きに合わせて世界に置く（キューに積んで少しずつ） */
public final class WorldPlacer implements Blueprints.Placer {
    private final Level level;
    private final BlockPos origin;
    private final int fx, fz, rx, rz;

    public WorldPlacer(Level level, BlockPos origin, Direction facing) {
        this.level = level;
        this.origin = origin;
        this.fx = facing.getStepX();
        this.fz = facing.getStepZ();
        this.rx = -fz;
        this.rz = fx;
    }

    private BlockPos pos(int x, int y, int z) {
        return origin.offset(rx * x + fx * z, y, rz * x + fz * z);
    }

    private Direction dir(int d) {
        int[][] v = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        int lx = v[d & 3][0], lz = v[d & 3][1];
        int wx = rx * lx + fx * lz;
        int wz = rz * lx + fz * lz;
        for (Direction dd : Direction.Plane.HORIZONTAL) {
            if (dd.getStepX() == wx && dd.getStepZ() == wz) return dd;
        }
        return Direction.NORTH;
    }

    private boolean place(BlockPos t, BlockState state) {
        if (!level.isInWorldBounds(t)) return false;
        if (level.getBlockState(t).getDestroySpeed(level, t) < 0) return false; // 岩盤などは壊さない
        level.setBlock(t, state, 2);
        return true;
    }

    @Override
    public void set(int x, int y, int z, Block b) {
        BlockPos t = pos(x, y, z);
        BuildQueue.add(() -> {
            BlockState s = b.defaultBlockState();
            if (b instanceof LeavesBlock) s = s.setValue(LeavesBlock.PERSISTENT, true);
            place(t, s);
        });
    }

    @Override
    public void stair(int x, int y, int z, Block b, int dir, boolean flip) {
        BlockPos t = pos(x, y, z);
        Direction d = dir(dir);
        BuildQueue.add(() -> place(t, b.defaultBlockState()
                .setValue(StairBlock.FACING, d)
                .setValue(StairBlock.HALF, flip ? Half.TOP : Half.BOTTOM)));
    }

    @Override
    public void slab(int x, int y, int z, Block b, boolean top) {
        BlockPos t = pos(x, y, z);
        BuildQueue.add(() -> place(t, b.defaultBlockState()
                .setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM)));
    }

    @Override
    public void ladder(int x, int y, int z, int dir) {
        BlockPos t = pos(x, y, z);
        Direction d = dir(dir);
        BuildQueue.add(() -> place(t, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, d)));
    }

    @Override
    public void chest(int x, int y, int z, int dir) {
        BlockPos t = pos(x, y, z);
        Direction d = dir(dir);
        BuildQueue.add(() -> {
            if (place(t, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, d))
                    && level.getBlockEntity(t) instanceof ChestBlockEntity chest) {
                Kits.fillChest(chest, level.getRandom());
            }
        });
    }
}
