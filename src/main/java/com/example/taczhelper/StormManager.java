package com.example.taczhelper;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Random;

/** フォートナイト風のストーム。安全地帯がだんだん縮んでいって、外にいるとダメージ（ワールドボーダーを使う） */
@Mod.EventBusSubscriber(modid = TaczHelper.MODID)
public final class StormManager {
    // 各段階: 最終的な半径の割合 / 待つ秒数 / 縮む秒数 / ボーダーダメージ
    private static final double[] FRACTION = {0.72, 0.50, 0.32, 0.18, 0.08, 0.02};
    private static final int[] WAIT = {90, 60, 50, 40, 30, 20};
    private static final int[] SHRINK = {60, 50, 40, 30, 25, 20};
    private static final double[] DAMAGE = {1.0, 1.0, 2.0, 3.0, 5.0, 10.0};

    private static boolean active = false;
    private static int phase = 0;
    private static boolean shrinking = false;
    private static boolean finalPhase = false;
    private static int ticksLeft = 0;
    private static int ticksTotal = 1;
    private static double timeMult = 1.0;
    private static double startRadius;
    private static double fromX, fromZ, fromR;
    private static double toX, toZ, toR;
    private static ServerBossEvent bar = null;
    private static final Random RND = new Random();

    public static boolean isActive() {
        return active;
    }

    public static void start(MinecraftServer server, double cx, double cz, double radius, int speedPercent) {
        stop(server);
        active = true;
        phase = 0;
        shrinking = false;
        finalPhase = false;
        timeMult = 100.0 / Math.max(10, speedPercent);
        startRadius = radius;
        fromX = cx;
        fromZ = cz;
        fromR = radius;
        WorldBorder b = server.overworld().getWorldBorder();
        b.setCenter(cx, cz);
        b.setSize(radius * 2);
        b.setDamageSafeZone(0.0);
        b.setDamagePerBlock(DAMAGE[0]);
        b.setWarningBlocks(12);
        bar = new ServerBossEvent(Component.literal("ストーム"), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) bar.addPlayer(p);
        pickTarget();
        ticksTotal = ticksLeft = (int) (WAIT[0] * 20 * timeMult);
    }

    public static void stop(MinecraftServer server) {
        if (bar != null) {
            bar.removeAllPlayers();
            bar = null;
        }
        if (active) {
            WorldBorder b = server.overworld().getWorldBorder();
            b.setCenter(0, 0);
            b.setSize(5.9999968E7);
            b.setDamagePerBlock(0.2);
            b.setDamageSafeZone(5.0);
            b.setWarningBlocks(5);
        }
        active = false;
    }

    /** 次の安全地帯の円（いまの円の中におさまるランダムな場所） */
    private static void pickTarget() {
        toR = startRadius * FRACTION[Math.min(phase, FRACTION.length - 1)];
        double room = Math.max(0, fromR - toR);
        double ang = RND.nextDouble() * Math.PI * 2;
        double dist = Math.sqrt(RND.nextDouble()) * room;
        toX = fromX + Math.cos(ang) * dist;
        toZ = fromZ + Math.sin(ang) * dist;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (!active || e.phase != TickEvent.Phase.END) return;
        MinecraftServer server = e.getServer();
        WorldBorder b = server.overworld().getWorldBorder();

        if (!finalPhase) {
            ticksLeft--;
            if (shrinking) {
                double t = 1.0 - Math.max(0, ticksLeft) / (double) ticksTotal;
                if (ticksLeft % 2 == 0) {
                    b.setCenter(fromX + (toX - fromX) * t, fromZ + (toZ - fromZ) * t);
                    b.setSize(Math.max(2.0, (fromR + (toR - fromR) * t) * 2));
                }
            }
            if (ticksLeft <= 0) {
                if (shrinking) {
                    shrinking = false;
                    fromX = toX;
                    fromZ = toZ;
                    fromR = toR;
                    b.setCenter(fromX, fromZ);
                    b.setSize(Math.max(2.0, fromR * 2));
                    phase++;
                    if (phase >= FRACTION.length) {
                        finalPhase = true;
                    } else {
                        pickTarget();
                        ticksTotal = ticksLeft = (int) (WAIT[phase] * 20 * timeMult);
                    }
                } else {
                    shrinking = true;
                    b.setDamagePerBlock(DAMAGE[phase]);
                    ticksTotal = ticksLeft = (int) (SHRINK[phase] * 20 * timeMult);
                    server.getPlayerList().broadcastSystemMessage(
                            Component.literal("§c§lストームが縮み始めた！ 安全地帯へ急げ！"), false);
                }
            }
        }

        if (bar != null && server.getTickCount() % 10 == 0) {
            int sec = Math.max(0, ticksLeft) / 20;
            String time = String.format("%d:%02d", sec / 60, sec % 60);
            String title;
            if (finalPhase) title = "§cストーム 最終段階";
            else if (shrinking) title = "§cストーム " + (phase + 1) + "/" + FRACTION.length + " 縮小中 " + time;
            else title = "§bストーム " + (phase + 1) + "/" + FRACTION.length + " 縮小まで " + time;
            bar.setName(Component.literal(title + "  §f生存 " + GameManager.aliveCount(server) + "人"));
            bar.setColor(shrinking || finalPhase ? BossEvent.BossBarColor.RED : BossEvent.BossBarColor.BLUE);
            bar.setProgress(finalPhase ? 1.0F : (float) Math.max(0, Math.min(1, ticksLeft / (double) ticksTotal)));
        }
    }

    public static void addPlayer(ServerPlayer p) {
        if (bar != null) bar.addPlayer(p);
    }

    private StormManager() {}
}
