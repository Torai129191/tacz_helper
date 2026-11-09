package com.example.taczhelper;

import net.minecraft.nbt.CompoundTag;

/** ゲームの設定ぜんぶ。画面で数字を入力して変えられる（保存・通信はNBTで行う） */
public final class GameConfig {
    // ゲーム
    public String mode = "solo";
    public String kit = "br";
    public int countdown = 5;
    public boolean protect = true;
    // 場所
    public boolean useIsland = true;
    public boolean customCenter = false;
    public int centerX = 0;
    public int centerZ = 0;
    public int mapRadius = 100;
    // バス・降下
    public boolean busEnabled = true;
    public int busHeight = 200;
    public int busSpeed = 16;      // ブロック/秒
    public int autoGlide = 70;     // 地面からこの高さで自動展開 (0=手動)
    public int spawnHeight = 150;  // バスを使わないときの降下の高さ
    public int spawnSpread = 10;
    public int slowFall = 30;
    // ルート
    public int lootChance = 100;
    public int scatterCount = 20;
    // ストーム
    public boolean stormEnabled = true;
    public int stormRadius = 0;    // 0=自動（マップ半径の1.15倍）
    public int stormSpeed = 100;   // %

    public GameMode gameMode() {
        return GameMode.byId(mode);
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public void clampAll() {
        countdown = clamp(countdown, 0, 300);
        centerX = clamp(centerX, -29_000_000, 29_000_000);
        centerZ = clamp(centerZ, -29_000_000, 29_000_000);
        mapRadius = clamp(mapRadius, 20, 1000);
        busHeight = clamp(busHeight, 80, 320);
        busSpeed = clamp(busSpeed, 4, 80);
        autoGlide = clamp(autoGlide, 0, 300);
        spawnHeight = clamp(spawnHeight, 70, 300);
        spawnSpread = clamp(spawnSpread, 0, 500);
        slowFall = clamp(slowFall, 0, 120);
        lootChance = clamp(lootChance, 0, 100);
        scatterCount = clamp(scatterCount, 0, 300);
        stormRadius = clamp(stormRadius, 0, 1500);
        stormSpeed = clamp(stormSpeed, 10, 500);
        if (!Kits.NAMES.contains(kit)) kit = "br";
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putString("mode", mode);
        t.putString("kit", kit);
        t.putInt("countdown", countdown);
        t.putBoolean("protect", protect);
        t.putBoolean("useIsland", useIsland);
        t.putBoolean("customCenter", customCenter);
        t.putInt("centerX", centerX);
        t.putInt("centerZ", centerZ);
        t.putInt("mapRadius", mapRadius);
        t.putBoolean("busEnabled", busEnabled);
        t.putInt("busHeight", busHeight);
        t.putInt("busSpeed", busSpeed);
        t.putInt("autoGlide", autoGlide);
        t.putInt("spawnHeight", spawnHeight);
        t.putInt("spawnSpread", spawnSpread);
        t.putInt("slowFall", slowFall);
        t.putInt("lootChance", lootChance);
        t.putInt("scatterCount", scatterCount);
        t.putBoolean("stormEnabled", stormEnabled);
        t.putInt("stormRadius", stormRadius);
        t.putInt("stormSpeed", stormSpeed);
        return t;
    }

    public void fromTag(CompoundTag t) {
        if (t == null) return;
        if (t.contains("mode")) mode = t.getString("mode");
        if (t.contains("kit")) kit = t.getString("kit");
        if (t.contains("countdown")) countdown = t.getInt("countdown");
        if (t.contains("protect")) protect = t.getBoolean("protect");
        if (t.contains("useIsland")) useIsland = t.getBoolean("useIsland");
        if (t.contains("customCenter")) customCenter = t.getBoolean("customCenter");
        if (t.contains("centerX")) centerX = t.getInt("centerX");
        if (t.contains("centerZ")) centerZ = t.getInt("centerZ");
        if (t.contains("mapRadius")) mapRadius = t.getInt("mapRadius");
        if (t.contains("busEnabled")) busEnabled = t.getBoolean("busEnabled");
        if (t.contains("busHeight")) busHeight = t.getInt("busHeight");
        if (t.contains("busSpeed")) busSpeed = t.getInt("busSpeed");
        if (t.contains("autoGlide")) autoGlide = t.getInt("autoGlide");
        if (t.contains("spawnHeight")) spawnHeight = t.getInt("spawnHeight");
        if (t.contains("spawnSpread")) spawnSpread = t.getInt("spawnSpread");
        if (t.contains("slowFall")) slowFall = t.getInt("slowFall");
        if (t.contains("lootChance")) lootChance = t.getInt("lootChance");
        if (t.contains("scatterCount")) scatterCount = t.getInt("scatterCount");
        if (t.contains("stormEnabled")) stormEnabled = t.getBoolean("stormEnabled");
        if (t.contains("stormRadius")) stormRadius = t.getInt("stormRadius");
        if (t.contains("stormSpeed")) stormSpeed = t.getInt("stormSpeed");
        clampAll();
    }
}
