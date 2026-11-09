package com.example.taczhelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** 空に浮かぶ巨大島を、カクつかないように少しずつ作る */
@Mod.EventBusSubscriber(modid = TaczHelper.MODID)
public final class IslandBuilder {
    private static final List<Task> TASKS = new ArrayList<>();
    private static final long BUDGET_NS = 14_000_000L; // 1tickあたり14msまで

    /** center の高さ(y)が島の水面。radius は島の半径 */
    public static void start(ServerLevel level, BlockPos center, int radius) {
        TASKS.add(new Task(level, center, radius));
        broadcast(level.getServer(), "§a島づくり開始！ 半径" + radius + "ブロック。終わるまで少し待ってね");
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TASKS.isEmpty()) return;
        Iterator<Task> it = TASKS.iterator();
        while (it.hasNext()) {
            Task t = it.next();
            t.step();
            if (t.finished) it.remove();
        }
    }

    private static void broadcast(MinecraftServer server, String msg) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
    }

    private static final class Task {
        final ServerLevel level;
        final BlockPos center;
        final int radius;
        final IslandPlan plan;
        final int size;
        final int total;
        int index = 0;
        int nextReport = 25;
        boolean finished = false;
        final BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();

        Task(ServerLevel level, BlockPos center, int radius) {
            this.level = level;
            this.center = center;
            this.radius = radius;
            this.plan = new IslandPlan(radius, level.getSeed() ^ (center.getX() * 31L + center.getZ()), center.getY());
            this.size = 2 * radius + 1;
            this.total = size * size;
        }

        void step() {
            long end = System.nanoTime() + BUDGET_NS;
            while (index < total && System.nanoTime() < end) {
                for (int k = 0; k < 48 && index < total; k++, index++) {
                    column(index % size - radius, index / size - radius);
                }
            }
            int pct = (int) (index * 100L / total);
            if (pct >= nextReport && index < total) {
                broadcast(level.getServer(), "§a島の地面… " + pct + "%");
                nextReport += 25;
            }
            if (index >= total) {
                finish();
                finished = true;
            }
        }

        private void put(int x, int y, int z, BlockState s) {
            level.setBlock(mp.set(x, y, z), s, 18);
        }

        private void column(int dx, int dz) {
            if (!plan.inside(dx, dz)) return;
            int top = plan.top(dx, dz);
            int bottom = plan.bottom(dx, dz, top);
            int wx = center.getX() + dx, wz = center.getZ() + dz;
            int sea = plan.y0;
            boolean beach = plan.isBeach(dx, dz);
            boolean lake = plan.inLake(dx, dz) && top < sea;
            double r = plan.rand(wx, wz, 1);

            for (int y = bottom; y <= top; y++) {
                BlockState st;
                if (y == top) {
                    if (beach || lake) st = Blocks.SAND.defaultBlockState();
                    else if (top >= sea + 30) st = Blocks.SNOW_BLOCK.defaultBlockState();
                    else if (top >= sea + 18) st = Blocks.STONE.defaultBlockState();
                    else st = Blocks.GRASS_BLOCK.defaultBlockState();
                } else if (y >= top - 3) {
                    if (beach || lake) st = Blocks.SAND.defaultBlockState();
                    else if (top >= sea + 18) st = Blocks.STONE.defaultBlockState();
                    else st = Blocks.DIRT.defaultBlockState();
                } else {
                    double q = plan.rand(wx + y * 7, wz - y * 5, 2);
                    if (y <= bottom + 1 && q < 0.5) st = Blocks.DEEPSLATE.defaultBlockState();
                    else if (q < 0.12) st = Blocks.ANDESITE.defaultBlockState();
                    else st = Blocks.STONE.defaultBlockState();
                }
                put(wx, y, wz, st);
            }
            if (lake) {
                for (int y = top + 1; y <= sea; y++) put(wx, y, wz, Blocks.WATER.defaultBlockState());
                return;
            }
            if (beach || top >= sea + 18) return;

            // 草・花・木
            if (plan.forest(dx, dz) > 0.58 && r < 0.045 && !plan.nearPad(dx, dz, 5) && top < sea + 16) {
                tree(wx, top, wz, plan.rand(wx, wz, 3), plan.forest(dx, dz) > 0.7);
            } else if (r < 0.12) {
                put(wx, top + 1, wz, Blocks.GRASS.defaultBlockState());
            } else if (r < 0.145) {
                put(wx, top + 1, wz, (plan.rand(wx, wz, 4) < 0.5 ? Blocks.DANDELION : Blocks.POPPY).defaultBlockState());
            }
        }

        private void tree(int x, int top, int z, double r2, boolean birch) {
            int h = 4 + (int) (r2 * 3);
            BlockState log = (birch ? Blocks.BIRCH_LOG : Blocks.OAK_LOG).defaultBlockState();
            BlockState leaf = (birch ? Blocks.BIRCH_LEAVES : Blocks.OAK_LEAVES).defaultBlockState()
                    .setValue(LeavesBlock.PERSISTENT, true);
            for (int ly = top + h - 2; ly <= top + h + 1; ly++) {
                int rad = (ly >= top + h) ? 1 : 2;
                for (int lx = -rad; lx <= rad; lx++)
                    for (int lz = -rad; lz <= rad; lz++) {
                        if (Math.abs(lx) + Math.abs(lz) > rad + (rad == 2 ? 1 : 0)) continue;
                        mp.set(x + lx, ly, z + lz);
                        if (level.getBlockState(mp).isAir()) level.setBlock(mp, leaf, 18);
                    }
            }
            for (int k = 1; k <= h; k++) put(x, top + k, z, log);
        }

        private void finish() {
            // 建物は少しずつ建てる（BuildQueue）
            Blueprints.Palette[] pals = Blueprints.Palette.values();
            for (IslandPlan.Poi p : plan.pois) {
                Blueprints.Palette pal = pals[(int) (plan.rand(p.ox, p.oz, 7) * pals.length) % pals.length];
                BlockPos origin = new BlockPos(center.getX() + p.ox, p.py + 1, center.getZ() + p.oz);
                Blueprints.build(p.shape, pal, new WorldPlacer(level, origin, Direction.SOUTH));
            }
            GameData.get(level.getServer()).setIsland(center, radius);
            MinecraftServer server = level.getServer();
            BuildQueue.add(() -> broadcast(server,
                    "§6★ 島が完成！ /game start か設定の「ゲーム開始」で、島のバトルロイヤルが始まるよ"));
            broadcast(server, "§a島の地面ができたよ。建物を建てています…");
        }
    }

    private IslandBuilder() {}
}
