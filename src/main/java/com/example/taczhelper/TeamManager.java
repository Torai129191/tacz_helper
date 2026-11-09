package com.example.taczhelper;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** チーム戦のチーム分け（バニラのスコアボードチームを使うので、名前の色・味方への攻撃なしも効く） */
public final class TeamManager {
    private static final ChatFormatting[] COLORS = {
            ChatFormatting.RED, ChatFormatting.BLUE, ChatFormatting.GREEN, ChatFormatting.YELLOW,
            ChatFormatting.AQUA, ChatFormatting.LIGHT_PURPLE, ChatFormatting.GOLD, ChatFormatting.WHITE,
            ChatFormatting.DARK_GREEN, ChatFormatting.DARK_AQUA, ChatFormatting.DARK_PURPLE, ChatFormatting.GRAY};
    private static final String[] NAMES = {"赤", "青", "緑", "黄", "水", "桃", "橙", "白", "深緑", "紺", "紫", "灰"};
    private static final List<String> CREATED = new ArrayList<>();

    /** 戻り値 = チームの数（チームなしモードなら 0） */
    public static int assign(MinecraftServer server, List<ServerPlayer> players, GameMode mode) {
        clear(server);
        if (!mode.isTeam() || players.isEmpty()) return 0;
        List<ServerPlayer> list = new ArrayList<>(players);
        Collections.shuffle(list);
        int teams = mode.teamCount > 0 ? mode.teamCount : (int) Math.ceil(list.size() / (double) mode.teamSize);
        teams = Math.max(1, Math.min(teams, COLORS.length));

        Scoreboard sb = server.getScoreboard();
        PlayerTeam[] ts = new PlayerTeam[teams];
        for (int i = 0; i < teams; i++) {
            String id = "tacz_team_" + i;
            PlayerTeam t = sb.getPlayerTeam(id);
            if (t == null) t = sb.addPlayerTeam(id);
            t.setColor(COLORS[i]);
            t.setDisplayName(Component.literal(NAMES[i] + "チーム"));
            t.setPlayerPrefix(Component.literal("[" + NAMES[i] + "] "));
            t.setAllowFriendlyFire(false);
            t.setSeeFriendlyInvisibles(true);
            ts[i] = t;
            CREATED.add(id);
        }
        for (int i = 0; i < list.size(); i++) {
            int ti = mode.teamCount > 0 ? i % teams : Math.min(i / mode.teamSize, teams - 1);
            sb.addPlayerToTeam(list.get(i).getScoreboardName(), ts[ti]);
            list.get(i).sendSystemMessage(Component.literal("§eあなたは §l" + NAMES[ti] + "チーム §r§eです"));
        }
        return teams;
    }

    public static void clear(MinecraftServer server) {
        Scoreboard sb = server.getScoreboard();
        for (String id : CREATED) {
            PlayerTeam t = sb.getPlayerTeam(id);
            if (t != null) sb.removePlayerTeam(t);
        }
        CREATED.clear();
    }

    /** チームの名前。チームなしなら null */
    public static String teamKey(ServerPlayer p) {
        return p.getTeam() == null ? null : p.getTeam().getName();
    }

    private TeamManager() {}
}
