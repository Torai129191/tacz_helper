package com.example.taczhelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

/** 独自デザインのゲーム設定画面。左のタブで切り替えて、数字を入力するだけで全部の設定ができる */
public class GameSettingsScreen extends Screen {
    private static final String[] TABS = {"ゲーム", "バス・降下", "場所", "ルート", "ストーム"};
    private static final String[] KIT_LABELS = {"バトロワ（拳銃だけ）", "1v1（AK＋防具）", "なし（拾って戦う）"};

    private final GameConfig cfg = new GameConfig();
    private final BlockPos origin;
    private int tab = 0;
    private int px, py, pw, ph;
    private int rows = 0;
    private final List<String[]> labels = new ArrayList<>();
    private String toast = "";
    private int toastTicks = 0;

    public GameSettingsScreen(CompoundTag tag, BlockPos origin) {
        super(Component.literal("ゲーム設定"));
        this.cfg.fromTag(tag);
        this.origin = origin;
    }

    @Override
    protected void init() {
        pw = Math.min(width - 16, 470);
        ph = Math.min(height - 16, 290);
        px = (width - pw) / 2;
        py = (height - ph) / 2;
        labels.clear();
        rows = 0;

        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            addRenderableWidget(new Ui.TabButton(px + 8, py + 40 + i * 26, 84, 22, TABS[i], tab == i, () -> {
                tab = idx;
                rebuildWidgets();
            }));
        }

        switch (tab) {
            case 0 -> tabGame();
            case 1 -> tabBus();
            case 2 -> tabPlace();
            case 3 -> tabLoot();
            default -> tabStorm();
        }

        int fy = py + ph - 30;
        int x = px + pw - 8 - 80;
        addRenderableWidget(new Ui.Button(x, fy, 80, 22, "閉じる", Ui.SUB, this::onClose));
        x -= 86;
        addRenderableWidget(new Ui.Button(x, fy, 86, 22, "ゲーム終了", Ui.BAD, () -> send(Net.SettingsAction.STOP, "終了を送りました")));
        x -= 112;
        addRenderableWidget(new Ui.Button(x, fy, 106, 22, "保存して開始", Ui.GOOD, () -> send(Net.SettingsAction.SAVE_AND_START, "開始！")));
        x -= 72;
        addRenderableWidget(new Ui.Button(x, fy, 66, 22, "保存", Ui.ACCENT2, () -> send(Net.SettingsAction.SAVE, "保存しました")));
    }

    private void send(int action, String message) {
        cfg.clampAll();
        Net.CHANNEL.sendToServer(new Net.SettingsAction(cfg.toTag(), action, origin));
        toast = message;
        toastTicks = 60;
    }

    // ---------------- タブの中身 ----------------

    private void tabGame() {
        addChoice("モード", "チーム分けも自動で行います", GameMode.labels(),
                () -> GameMode.indexOf(cfg.mode), i -> cfg.mode = GameMode.values()[i].id);
        addChoice("キット", "開始時に配る持ち物", KIT_LABELS,
                () -> Math.max(0, Kits.NAMES.indexOf(cfg.kit)), i -> cfg.kit = Kits.NAMES.get(i));
        addInt("カウントダウン", "開始までの秒数", 0, 300, () -> cfg.countdown, v -> cfg.countdown = v);
        addBool("ブロック保護", "壊す・置くを禁止、爆発も地形を壊さない", () -> cfg.protect, v -> cfg.protect = v);
        addBool("巨大島を使う", "島があれば、島の中心で開催", () -> cfg.useIsland, v -> cfg.useIsland = v);
    }

    private void tabBus() {
        addBool("バスで降下", "OFFなら下の高さから直接降下", () -> cfg.busEnabled, v -> cfg.busEnabled = v);
        addInt("バスの高さ", "Y座標", 80, 320, () -> cfg.busHeight, v -> cfg.busHeight = v);
        addInt("バスの速さ", "1秒に進むブロック数", 4, 80, () -> cfg.busSpeed, v -> cfg.busSpeed = v);
        addInt("自動グライダーの高さ", "地面からこの高さで開く (0=手動)", 0, 300, () -> cfg.autoGlide, v -> cfg.autoGlide = v);
        addInt("スポーンの高さ", "バスOFFのときのY座標", 70, 300, () -> cfg.spawnHeight, v -> cfg.spawnHeight = v);
        addInt("散らばりの半径", "バスOFFのとき", 0, 500, () -> cfg.spawnSpread, v -> cfg.spawnSpread = v);
        addInt("ゆっくり落下", "バスOFFのとき、落下を弱める秒数", 0, 120, () -> cfg.slowFall, v -> cfg.slowFall = v);
    }

    private void tabPlace() {
        addBool("中心を指定する", "OFFなら島の中心か、開始ブロックの位置", () -> cfg.customCenter, v -> cfg.customCenter = v);
        addInt("中心 X", "バスはこの中心を通ります", -29000000, 29000000, () -> cfg.centerX, v -> cfg.centerX = v);
        addInt("中心 Z", "", -29000000, 29000000, () -> cfg.centerZ, v -> cfg.centerZ = v);
        addInt("マップの半径", "バス・ストーム・チェストの範囲", 20, 1000, () -> cfg.mapRadius, v -> cfg.mapRadius = v);
        label("いまの位置を中心にする", "立っている場所のX・Zを入れます");
        addRenderableWidget(new Ui.Button(px + pw - 10 - 120, rowY() + 2, 120, 22, "セットする", Ui.ACCENT, () -> {
            LocalPlayer p = Minecraft.getInstance().player;
            if (p != null) {
                cfg.centerX = p.getBlockX();
                cfg.centerZ = p.getBlockZ();
                cfg.customCenter = true;
                rebuildWidgets();
            }
        }));
        rows++;
    }

    private void tabLoot() {
        addInt("チェストの出現率", "ルートブロックの上にチェストが出る確率(%)", 0, 100, () -> cfg.lootChance, v -> cfg.lootChance = v);
        addInt("ばらまく数", "マップにランダムに撒くチェストの数", 0, 300, () -> cfg.scatterCount, v -> cfg.scatterCount = v);
        label("チェストの中身", "中身の編集画面は、次のアップデートで追加します");
        rows++;
    }

    private void tabStorm() {
        addBool("ストーム", "だんだん縮む安全地帯。外にいるとダメージ", () -> cfg.stormEnabled, v -> cfg.stormEnabled = v);
        addInt("はじめの半径", "0 = 自動（マップの半径×1.15）", 0, 1500, () -> cfg.stormRadius, v -> cfg.stormRadius = v);
        addInt("ストームの速さ(%)", "100=ふつう  200=2倍の速さ", 10, 500, () -> cfg.stormSpeed, v -> cfg.stormSpeed = v);
        label("段階ごとの細かい設定", "専用の「ストーム設定ブロック」で、次のアップデートで追加します");
        rows++;
    }

    // ---------------- 部品の置き場所 ----------------

    private int rowY() {
        return py + 40 + rows * 26;
    }

    private void label(String text, String sub) {
        labels.add(new String[]{text, sub, String.valueOf(rowY())});
    }

    private void addBool(String text, String sub, BooleanSupplier get, Consumer<Boolean> set) {
        label(text, sub);
        addRenderableWidget(new Ui.Toggle(px + pw - 10 - 56, rowY() + 3, 56, 20, get, set));
        rows++;
    }

    private void addInt(String text, String sub, int min, int max, IntSupplier get, IntConsumer set) {
        label(text, sub.isEmpty() ? "(" + min + " 〜 " + max + ")" : sub + "  (" + min + " 〜 " + max + ")");
        addRenderableWidget(new Ui.NumberBox(font, px + pw - 10 - 110, rowY() + 2, 110, 22, get.getAsInt(), min, max, set));
        rows++;
    }

    private void addChoice(String text, String sub, String[] options, IntSupplier get, IntConsumer set) {
        label(text, sub);
        addRenderableWidget(new Ui.Choice(px + pw - 10 - 190, rowY() + 2, 190, 22, options, get, set));
        rows++;
    }

    // ---------------- 描画 ----------------

    @Override
    public void tick() {
        if (toastTicks > 0) toastTicks--;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        g.fillGradient(0, 0, width, height, 0xC0080A14, 0xE0080A14);

        // ウィンドウ
        g.fill(px - 2, py - 2, px + pw + 2, py + ph + 2, 0xFF000000);
        g.fillGradient(px, py, px + pw, py + ph, 0xFF1A2040, 0xFF0D1024);
        Ui.hGradient(g, px, py, pw, 30, Ui.ACCENT2, Ui.ACCENT);
        g.pose().pushPose();
        g.pose().scale(1.3F, 1.3F, 1.0F);
        g.drawString(font, "BATTLE ROYALE  設定", (int) ((px + 10) / 1.3F), (int) ((py + 9) / 1.3F), 0xFFFFFFFF, true);
        g.pose().popPose();
        g.drawString(font, GameManager.isActive() ? "● 試合中" : "○ 待機中", px + pw - 56, py + 11,
                GameManager.isActive() ? 0xFFFFFFFF : 0xFFE6E0FF, false);

        // 左のタブの背景と、行のしま模様
        g.fill(px, py + 30, px + 96, py + ph, 0x90000000);
        for (int r = 0; r < rows; r++) {
            if (r % 2 == 0) g.fill(px + 100, py + 40 + r * 26, px + pw - 6, py + 40 + r * 26 + 26, 0x22FFFFFF);
        }

        // ラベル
        for (String[] l : labels) {
            int y = Integer.parseInt(l[2]);
            g.drawString(font, l[0], px + 106, y + 3, Ui.TEXT, false);
            if (!l[1].isEmpty()) {
                g.pose().pushPose();
                g.pose().scale(0.75F, 0.75F, 1.0F);
                g.drawString(font, l[1], (int) ((px + 106) / 0.75F), (int) ((y + 15) / 0.75F), Ui.SUB, false);
                g.pose().popPose();
            }
        }

        // モードの説明
        if (tab == 0) {
            g.drawString(font, "▶ " + cfg.gameMode().label + "： " + cfg.gameMode().desc,
                    px + 106, py + 40 + rows * 26 + 8, Ui.GOOD, false);
        }
        if (toastTicks > 0) {
            g.drawString(font, "✔ " + toast, px + 106, py + ph - 24, Ui.GOOD, false);
        }

        super.render(g, mx, my, pt);
    }
}
