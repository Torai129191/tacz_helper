package com.example.taczhelper;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** ワールドに保存されるデータ（設定・スポーン地点・ルート地点・島） */
public class GameData extends SavedData {
    public final Set<BlockPos> spawnPoints = new HashSet<>();
    public final Set<BlockPos> lootPoints = new HashSet<>();
    private final GameConfig config = new GameConfig();
    private BlockPos islandCenter = null;
    private int islandRadius = 0;

    public static GameData get(MinecraftServer server) {
        return server.overworld().getDataStorage()
                .computeIfAbsent(GameData::load, GameData::new, "taczhelper_game");
    }

    public GameConfig config() {
        return config;
    }

    /** 設定を書き換えたら呼ぶ（保存される） */
    public void touch() {
        config.clampAll();
        setDirty();
    }

    public void setIsland(BlockPos center, int radius) {
        this.islandCenter = center.immutable();
        this.islandRadius = radius;
        setDirty();
    }

    public boolean hasIsland() {
        return islandCenter != null && islandRadius > 0;
    }

    public BlockPos islandCenter() {
        return islandCenter;
    }

    public int islandRadius() {
        return islandRadius;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putLongArray("spawn", spawnPoints.stream().mapToLong(BlockPos::asLong).toArray());
        tag.putLongArray("loot", lootPoints.stream().mapToLong(BlockPos::asLong).toArray());
        tag.put("config", config.toTag());
        if (hasIsland()) {
            tag.putLong("islandPos", islandCenter.asLong());
            tag.putInt("islandR", islandRadius);
        }
        return tag;
    }

    public static GameData load(CompoundTag tag) {
        GameData d = new GameData();
        for (long l : tag.getLongArray("spawn")) d.spawnPoints.add(BlockPos.of(l));
        for (long l : tag.getLongArray("loot")) d.lootPoints.add(BlockPos.of(l));
        if (tag.contains("config")) d.config.fromTag(tag.getCompound("config"));
        if (tag.contains("islandPos")) {
            d.islandCenter = BlockPos.of(tag.getLong("islandPos"));
            d.islandRadius = tag.getInt("islandR");
        }
        return d;
    }
}
