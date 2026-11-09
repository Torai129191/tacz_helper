package com.example.taczhelper;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.function.Supplier;

/** サーバーとクライアントの通信（設定画面を開く / 設定を保存する / ゲーム中かどうかを伝える） */
public final class Net {
    private static final String VERSION = "2";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(TaczHelper.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    public static void init() {
        CHANNEL.registerMessage(0, GameState.class, GameState::encode, GameState::decode, GameState::handle);
        CHANNEL.registerMessage(1, OpenSettings.class, OpenSettings::encode, OpenSettings::decode, OpenSettings::handle);
        CHANNEL.registerMessage(2, SettingsAction.class, SettingsAction::encode, SettingsAction::decode, SettingsAction::handle);
    }

    public static void sendAll(boolean active) {
        CHANNEL.send(PacketDistributor.ALL.noArg(), new GameState(active));
    }

    public static void sendTo(ServerPlayer p, boolean active) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new GameState(active));
    }

    /** 設定画面を、その人の画面に開く */
    public static void openSettings(ServerPlayer p, BlockPos origin) {
        MinecraftServer server = p.getServer();
        if (server == null) return;
        CompoundTag cfg = GameData.get(server).config().toTag();
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new OpenSettings(cfg, origin));
    }

    // ---------- ゲーム中かどうか (サーバー → クライアント) ----------
    public static final class GameState {
        private final boolean active;

        public GameState(boolean active) {
            this.active = active;
        }

        public static void encode(GameState msg, FriendlyByteBuf buf) {
            buf.writeBoolean(msg.active);
        }

        public static GameState decode(FriendlyByteBuf buf) {
            return new GameState(buf.readBoolean());
        }

        public static void handle(GameState msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHud.active = msg.active));
            ctx.get().setPacketHandled(true);
        }
    }

    // ---------- 設定画面を開く (サーバー → クライアント) ----------
    public static final class OpenSettings {
        private final CompoundTag cfg;
        private final BlockPos origin;

        public OpenSettings(CompoundTag cfg, BlockPos origin) {
            this.cfg = cfg;
            this.origin = origin;
        }

        public static void encode(OpenSettings msg, FriendlyByteBuf buf) {
            buf.writeNbt(msg.cfg);
            buf.writeBlockPos(msg.origin);
        }

        public static OpenSettings decode(FriendlyByteBuf buf) {
            return new OpenSettings(buf.readNbt(), buf.readBlockPos());
        }

        public static void handle(OpenSettings msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() ->
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHud.openSettings(msg.cfg, msg.origin)));
            ctx.get().setPacketHandled(true);
        }
    }

    // ---------- 設定の保存・開始・終了 (クライアント → サーバー) ----------
    public static final class SettingsAction {
        public static final int SAVE = 0, SAVE_AND_START = 1, STOP = 2;
        private final CompoundTag cfg;
        private final int action;
        private final BlockPos origin;

        public SettingsAction(CompoundTag cfg, int action, BlockPos origin) {
            this.cfg = cfg;
            this.action = action;
            this.origin = origin;
        }

        public static void encode(SettingsAction msg, FriendlyByteBuf buf) {
            buf.writeNbt(msg.cfg);
            buf.writeVarInt(msg.action);
            buf.writeBlockPos(msg.origin);
        }

        public static SettingsAction decode(FriendlyByteBuf buf) {
            return new SettingsAction(buf.readNbt(), buf.readVarInt(), buf.readBlockPos());
        }

        public static void handle(SettingsAction msg, Supplier<NetworkEvent.Context> ctx) {
            ctx.get().enqueueWork(() -> {
                ServerPlayer sp = ctx.get().getSender();
                if (sp == null || !sp.hasPermissions(2)) return;
                MinecraftServer server = sp.getServer();
                if (server == null) return;
                GameData d = GameData.get(server);
                if (msg.action == SAVE || msg.action == SAVE_AND_START) {
                    d.config().fromTag(msg.cfg);
                    d.touch();
                    sp.displayClientMessage(Component.literal("§a設定を保存したよ"), true);
                }
                if (msg.action == SAVE_AND_START) GameManager.start(server, msg.origin);
                if (msg.action == STOP) GameManager.stop(server);
            });
            ctx.get().setPacketHandled(true);
        }
    }

    private Net() {}
}
