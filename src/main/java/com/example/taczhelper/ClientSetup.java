package com.example.taczhelper;

import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** クライアント側の登録（バスとグレネードの描画、HPバー） */
@Mod.EventBusSubscriber(modid = TaczHelper.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {

    @SubscribeEvent
    public static void onRenderers(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(ModEntities.BATTLE_BUS.get(), BattleBusRenderer::new);
        e.registerEntityRenderer(ModEntities.GRENADE.get(), ThrownItemRenderer::new);
    }

    @SubscribeEvent
    public static void onOverlays(RegisterGuiOverlaysEvent e) {
        e.registerAboveAll("battle_hud", ClientHud::render);
        MinecraftForge.EVENT_BUS.addListener((RenderGuiOverlayEvent.Pre ev) -> ClientHud.onOverlayPre(ev));
    }

    private ClientSetup() {}
}
