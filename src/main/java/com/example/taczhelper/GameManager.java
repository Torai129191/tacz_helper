package com.example.taczhelper;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = TaczHelper.MODID)
public final class GameManager {
    private static int countdownTicks = -1;
    private static BlockPos center = BlockPos.ZERO;
    private static int activeRadius = 100;
    private static boolean gameActive = false;
    private static int startSides = 0;
    private static GameMode activeMode = GameMode.SOLO;
    private static final List<BlockPos> placedChests = new ArrayList<>();

    // バス降下: 1=バスに乗っている 2=降下中
    private static final Map<UUID, Integer> PHASE = new HashMap<>();
    private static BattleBusEntity bus = null;
    private static double busVx = 0, busVz = 0;
    private static int autoGlide = 70;

    public static boolean isActive() {
        return gameActive;
    }

    /** origin = 試合の中心のもと（開始ブロックの位置や、画面を開いた場所）。設定で中心を決めていればそちらを使う */
    public static void start(MinecraftServer server, BlockPos origin) {
        GameData d = GameData.get(server);
        GameConfig cfg = d.config();
        if (cfg.useIsland && d.hasIsland()) {
            center = d.islandCenter();
            activeRadius = d.islandRadius();
        } else if (cfg.customCenter) {
            center = new BlockPos(cfg.centerX, origin.getY(), cfg.centerZ);
            activeRadius = cfg.mapRadius;
        } else {
            center = origin;
            activeRadius = cfg.mapRadius;
        }
        activeMode = cfg.gameMode();
        if (cfg.countdown <= 0) {
            begin(server);
        } else {
            countdownTicks = cfg.countdown * 20;
            broadcast(server, "§e" + cfg.countdown + "秒後にゲーム開始！ モード: §f" + activeMode.label);
        }
    }

    public static void stop(MinecraftServer server) {
        countdownTicks = -1;
        if (bus != null && bus.isAlive()) bus.discard();
        bus = null;
        for (UUID id : new ArrayList<>(PHASE.keySet())) {
            ServerPlayer p = server.getPlayerList().getPlayer(id);
            if (p != null) removeGlider(p);
        }
        PHASE.clear();
        clearChests(server.overworld());
        StormManager.stop(server);
        TeamManager.clear(server);
        if (gameActive) {
            server.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(true, server);
            Net.sendAll(false);
            for (ServerPlayer p : server.getPlayerList().getPlayers()) p.setAbsorptionAmount(0.0F);
        }
        gameActive = false;
        broadcast(server, "§cゲームを終了しました");
    }

    private static boolean isAlive(ServerPlayer p) {
        return p.isAlive() && p.gameMode.getGameModeForPlayer() == GameType.SURVIVAL;
    }

    /** 生き残っている(サバイバルで生きている)人数 */
    public static int aliveCount(MinecraftServer server) {
        int n = 0;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (isAlive(p)) n++;
        return n;
    }

    /** 勝負の「陣営」の数。チーム戦ならチーム数、ソロなら人数 */
    private static Set<String> aliveSides(MinecraftServer server) {
        Set<String> sides = new HashSet<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (!isAlive(p)) continue;
            String key = TeamManager.teamKey(p);
            sides.add(key != null ? key : p.getStringUUID());
        }
        return sides;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        if (!PHASE.isEmpty()) tickDrop(server);

        if (gameActive && server.getTickCount() % 20 == 0) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                if (isAlive(p)) p.getFoodData().setFoodLevel(20); // フォートナイトは空腹なし
            }
            checkWin(server);
        }

        if (countdownTicks < 0) return;
        if (countdownTicks == 0) {
            countdownTicks = -1;
            begin(server);
            return;
        }
        if (countdownTicks % 20 == 0 && countdownTicks / 20 <= 5) {
            broadcast(server, "§e" + (countdownTicks / 20));
        }
        countdownTicks--;
    }

    /** 最後の1人（または1チーム）になったら優勝 */
    private static void checkWin(MinecraftServer server) {
        if (startSides < 2) return;
        Set<String> sides = aliveSides(server);
        if (sides.size() > 1) return;
        List<String> names = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (isAlive(p)) names.add(p.getName().getString());
        broadcast(server, names.isEmpty() ? "§c全員やられた… 引き分け！"
                : "§6§l★★★ " + String.join("、", names) + " がビクトリーロイヤル！ ★★★");
        stop(server);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer sp) {
            Net.sendTo(sp, gameActive);
            if (StormManager.isActive()) StormManager.addPlayer(sp);
        }
    }

    /** ゲーム中にやられた人は、観戦モードになる */
    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (gameActive && e.getEntity() instanceof ServerPlayer sp) {
            sp.setGameMode(GameType.SPECTATOR);
            sp.displayClientMessage(Component.literal("§cやられた！ 観戦モードです"), true);
        }
    }

    private static void begin(MinecraftServer server) {
        GameData d = GameData.get(server);
        GameConfig cfg = d.config();
        ServerLevel level = server.overworld();
        RandomSource rnd = level.getRandom();
        clearChests(level);
        if (bus != null && bus.isAlive()) bus.discard();
        bus = null;
        PHASE.clear();

        boolean useBus = cfg.busEnabled;
        int mapR = activeRadius;

        List<BlockPos> spawns = new ArrayList<>(d.spawnPoints);
        Collections.shuffle(spawns);
        int idx = 0;
        List<ServerPlayer> players = new ArrayList<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) if (!p.isSpectator()) players.add(p);

        // チーム分け
        int teams = TeamManager.assign(server, players, activeMode);
        startSides = activeMode.isTeam() ? teams : players.size();

        gameActive = true;
        server.getGameRules().getRule(GameRules.RULE_NATURAL_REGENERATION).set(false, server); // 自然回復なし
        Net.sendAll(true);

        for (ServerPlayer p : players) {
            p.setGameMode(GameType.SURVIVAL);
            p.getInventory().clearContent();
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            p.setAbsorptionAmount(0.0F);
            p.getFoodData().setFoodLevel(20);
            p.getFoodData().setSaturation(20.0F);
            Kits.give(p, cfg.kit);

            if (useBus) continue;

            BlockPos base;
            int radius;
            if (spawns.isEmpty()) {
                base = center;
                radius = mapR;
            } else {
                base = spawns.get(idx++ % spawns.size());
                radius = cfg.spawnSpread;
            }
            double ang = rnd.nextDouble() * Math.PI * 2;
            double dist = Math.sqrt(rnd.nextDouble()) * radius;
            double x = base.getX() + 0.5 + Math.cos(ang) * dist;
            double z = base.getZ() + 0.5 + Math.sin(ang) * dist;
            p.teleportTo(level, x, cfg.spawnHeight, z, p.getYRot(), 0.0F);
            p.fallDistance = 0;
            if (cfg.slowFall > 0) {
                p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, cfg.slowFall * 20, 0, false, true));
            }
        }

        if (useBus) launchBus(server, level, cfg, players);

        // ルートブロックの真上にチェストを出す
        for (BlockPos m : new ArrayList<>(d.lootPoints)) {
            if (rnd.nextInt(100) < cfg.lootChance) placeLootChest(level, m.above(), rnd);
        }

        // マップ内にランダム散布（水の上や空中は避ける）
        int placed = 0;
        for (int i = 0; i < cfg.scatterCount * 4 && placed < cfg.scatterCount; i++) {
            double ang = rnd.nextDouble() * Math.PI * 2;
            double dist = Math.sqrt(rnd.nextDouble()) * mapR * 0.85;
            BlockPos xz = BlockPos.containing(center.getX() + Math.cos(ang) * dist, 0, center.getZ() + Math.sin(ang) * dist);
            BlockPos surface = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, xz);
            if (surface.getY() <= level.getMinBuildHeight() + 1) continue;
            if (!level.getBlockState(surface.below()).getFluidState().isEmpty()) continue;
            if (placeLootChest(level, surface, rnd)) placed++;
        }

        // ストーム
        if (cfg.stormEnabled) {
            double r = cfg.stormRadius > 0 ? cfg.stormRadius : mapR * 1.15;
            StormManager.start(server, center.getX() + 0.5, center.getZ() + 0.5, r, cfg.stormSpeed);
        }

        broadcast(server, "§aゲーム開始！ モード: §f" + activeMode.label);
    }

    // ================= バスで降下 =================

    private static void launchBus(MinecraftServer server, ServerLevel level, GameConfig cfg, List<ServerPlayer> riders) {
        int h = cfg.busHeight;
        GameData d = GameData.get(server);
        if (cfg.useIsland && d.hasIsland()) h = Math.min(320, Math.max(h, center.getY() + 70));
        double speed = cfg.busSpeed / 20.0; // ブロック/tick
        autoGlide = cfg.autoGlide;

        // 中心を通って、まっすぐ飛ぶ（向きはランダム）
        double ang = level.getRandom().nextDouble() * Math.PI * 2;
        double dx = Math.cos(ang), dz = Math.sin(ang);
        double half = activeRadius * 1.3;
        double sx = center.getX() + 0.5 - dx * half;
        double sz = center.getZ() + 0.5 - dz * half;
        busVx = dx * speed;
        busVz = dz * speed;
        int ticks = (int) Math.ceil(2 * half / speed);

        bus = new BattleBusEntity(ModEntities.BATTLE_BUS.get(), level);
        bus.setPos(sx, h, sz);
        bus.launch(busVx, busVz, ticks);
        level.addFreshEntity(bus);

        for (ServerPlayer p : riders) {
            p.teleportTo(level, sx, h, sz, bus.getYRot(), 0.0F);
            p.fallDistance = 0;
            p.startRiding(bus, true);
            PHASE.put(p.getUUID(), 1);
            p.displayClientMessage(Component.literal("§bShiftキーでバスから飛び降りよう！"), true);
        }
        broadcast(server, "§bバトルバスが出発！ 好きな場所でShiftキーを押して降りよう。落ちながらジャンプでグライダー展開！");
    }

    private static void tickDrop(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> it = PHASE.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, Integer> en = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(en.getKey());
            if (p == null || !p.isAlive()) {
                it.remove();
                continue;
            }
            if (en.getValue() == 1) {
                if (!p.isPassenger()) {
                    // 飛び降りた！ バスの勢いを少し引き継ぐ
                    p.setDeltaMovement(busVx * 0.8, 0.1, busVz * 0.8);
                    p.hurtMarked = true;
                    p.fallDistance = 0;
                    equipGlider(p);
                    p.displayClientMessage(Component.literal("§bジャンプでグライダー展開！"), true);
                    en.setValue(2);
                }
            } else {
                if (p.onGround() || p.isInWater()) {
                    removeGlider(p);
                    p.displayClientMessage(Component.literal("§a着地！ グッドラック！"), true);
                    it.remove();
                    continue;
                }
                if (autoGlide > 0 && !p.isFallFlying() && p.getDeltaMovement().y < -0.5) {
                    int ground = server.overworld().getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ());
                    if (p.getY() - ground <= autoGlide) {
                        p.startFallFlying();
                        p.displayClientMessage(Component.literal("§bグライダー展開！"), true);
                    }
                }
            }
        }
    }

    private static void equipGlider(ServerPlayer p) {
        ItemStack g = new ItemStack(Items.ELYTRA);
        CompoundTag t = g.getOrCreateTag();
        t.putBoolean("Unbreakable", true);
        t.putBoolean("TaczGlider", true);
        g.setHoverName(Component.literal("§bグライダー"));
        p.setItemSlot(EquipmentSlot.CHEST, g);
    }

    private static void removeGlider(ServerPlayer p) {
        ItemStack chest = p.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.hasTag() && chest.getTag().getBoolean("TaczGlider")) {
            p.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            if (p.isFallFlying()) p.stopFallFlying();
        }
    }

    // ================= チェスト =================

    private static boolean placeLootChest(ServerLevel level, BlockPos pos, RandomSource rnd) {
        if (!level.getBlockState(pos).isAir()) return false;
        level.setBlock(pos, Blocks.CHEST.defaultBlockState(), 3);
        if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
            Kits.fillChest(chest, rnd);
        }
        placedChests.add(pos);
        return true;
    }

    private static void clearChests(ServerLevel level) {
        for (BlockPos pos : placedChests) {
            if (level.getBlockState(pos).is(Blocks.CHEST)) {
                if (level.getBlockEntity(pos) instanceof ChestBlockEntity c) c.clearContent();
                level.removeBlock(pos, false);
            }
        }
        placedChests.clear();
    }

    private static void broadcast(MinecraftServer server, String msg) {
        server.getPlayerList().broadcastSystemMessage(Component.literal(msg), false);
    }

    private GameManager() {}
}
