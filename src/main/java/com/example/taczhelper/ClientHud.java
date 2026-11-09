package com.example.taczhelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;

/** フォートナイト風の「シールド」と「HP」のバー（クライアント側の表示） */
public final class ClientHud {
    public static boolean active = false;

    /** サーバーから「設定画面を開いて」と言われたとき */
    public static void openSettings(CompoundTag cfg, BlockPos origin) {
        Minecraft.getInstance().setScreen(new GameSettingsScreen(cfg, origin));
    }

    /** ゲーム中は、バニラのハート・防具・空腹ゲージを隠す */
    public static void onOverlayPre(RenderGuiOverlayEvent.Pre e) {
        if (!active) return;
        if (e.getOverlay() == VanillaGuiOverlay.PLAYER_HEALTH.type()
                || e.getOverlay() == VanillaGuiOverlay.ARMOR_LEVEL.type()
                || e.getOverlay() == VanillaGuiOverlay.FOOD_LEVEL.type()) {
            e.setCanceled(true);
        }
    }

    public static void render(ForgeGui gui, GuiGraphics g, float partialTick, int w, int h) {
        if (!active) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || p.isSpectator()) return;

        int hp = Math.round(p.getHealth() * 5.0F);
        int maxHp = Math.round(p.getMaxHealth() * 5.0F);
        int sh = Math.min(100, Math.round(p.getAbsorptionAmount() * 5.0F));

        int x = w / 2 - 91;
        int shieldY = h - 63;
        int hpY = h - 52;

        bar(g, x, shieldY, 182, 8, sh / 100.0F, 0xFF2D9CFF, 0xFF8FD0FF);
        bar(g, x, hpY, 182, 10, maxHp == 0 ? 0 : hp / (float) maxHp, 0xFF3DDC4B, 0xFF9CF0A0);
        g.drawString(mc.font, String.valueOf(sh), x + 3, shieldY, 0xFFFFFFFF, true);
        g.drawString(mc.font, String.valueOf(hp), x + 3, hpY + 1, 0xFFFFFFFF, true);
    }

    private static void bar(GuiGraphics g, int x, int y, int width, int height, float ratio, int color, int light) {
        g.fill(x - 1, y - 1, x + width + 1, y + height + 1, 0xFF101018);
        g.fill(x, y, x + width, y + height, 0xFF303040);
        int fill = (int) (width * Math.max(0.0F, Math.min(1.0F, ratio)));
        if (fill > 0) {
            g.fill(x, y, x + fill, y + height, color);
            g.fill(x, y, x + fill, y + Math.max(1, height / 3), light);
        }
        for (int i = 1; i < 4; i++) {
            int lx = x + width * i / 4;
            g.fill(lx, y, lx + 1, y + height, 0xAA101018);
        }
    }

    private ClientHud() {}
}
