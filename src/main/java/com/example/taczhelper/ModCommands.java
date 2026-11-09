package com.example.taczhelper;

import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;

@Mod.EventBusSubscriber(modid = TaczHelper.MODID)
public final class ModCommands {

    @SubscribeEvent
    public static void register(RegisterCommandsEvent e) {
        // /kit <名前> [対象]
        e.getDispatcher().register(Commands.literal("kit")
                .requires(s -> s.hasPermission(2))
                .then(Commands.argument("name", StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(Kits.NAMES, b))
                        .executes(c -> kit(c.getSource(),
                                StringArgumentType.getString(c, "name"),
                                List.of(c.getSource().getPlayerOrException())))
                        .then(Commands.argument("targets", EntityArgument.players())
                                .executes(c -> kit(c.getSource(),
                                        StringArgumentType.getString(c, "name"),
                                        EntityArgument.getPlayers(c, "targets"))))));

        // /game start | stop | protect <true/false>
        e.getDispatcher().register(Commands.literal("game")
                .requires(s -> s.hasPermission(2))
                .then(Commands.literal("start").executes(c -> {
                    GameManager.start(c.getSource().getServer(), BlockPos.containing(c.getSource().getPosition()));
                    return 1;
                }))
                .then(Commands.literal("menu").executes(c -> {
                    ServerPlayer sp = c.getSource().getPlayerOrException();
                    Net.openSettings(sp, sp.blockPosition());
                    return 1;
                }))
                .then(Commands.literal("island")
                        .then(Commands.literal("big").executes(c -> buildIsland(c.getSource(), 130)))
                        .then(Commands.literal("small").executes(c -> buildIsland(c.getSource(), 70))))
                .then(Commands.literal("stop").executes(c -> {
                    GameManager.stop(c.getSource().getServer());
                    return 1;
                }))
                .then(Commands.literal("protect")
                        .then(Commands.argument("on", BoolArgumentType.bool()).executes(c -> {
                            boolean on = BoolArgumentType.getBool(c, "on");
                            GameData gd = GameData.get(c.getSource().getServer());
                            gd.config().protect = on;
                            gd.touch();
                            c.getSource().sendSuccess(() -> Component.literal("ブロック保護: " + (on ? "ON" : "OFF")), true);
                            return 1;
                        }))));
    }

    /** いまいる場所の60ブロック上空に、浮かぶ島を作る */
    private static int buildIsland(CommandSourceStack src, int radius) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer sp = src.getPlayerOrException();
        BlockPos p = sp.blockPosition();
        int y = Math.min(p.getY() + 60, 225);
        IslandBuilder.start(src.getLevel(), new BlockPos(p.getX(), y, p.getZ()), radius);
        return 1;
    }

    private static int kit(CommandSourceStack src, String name, Collection<ServerPlayer> targets) {
        if (!Kits.NAMES.contains(name)) {
            src.sendFailure(Component.literal("キットが見つかりません: " + name));
            return 0;
        }
        for (ServerPlayer p : targets) Kits.give(p, name);
        src.sendSuccess(() -> Component.literal("キット " + name + " を " + targets.size() + "人に配布しました"), true);
        return targets.size();
    }

    private ModCommands() {}
}
