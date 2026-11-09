package com.example.taczhelper;

/** ゲームのモード（日本語表記）。teamSize=1チームの人数 / teamCount=チーム数（どちらか一方だけ使う） */
public enum GameMode {
    SOLO("solo", "ソロ", "最後の1人になるまで戦う", 0, 0),
    DUO("duo", "デュオ", "2人1組。最後の1チームが勝ち", 2, 0),
    TRIO("trio", "トリオ", "3人1組。最後の1チームが勝ち", 3, 0),
    SQUAD("squad", "スクワッド", "4人1組。最後の1チームが勝ち", 4, 0),
    TEAMS2("teams2", "2チーム対抗", "全員を 赤・青 の2チームに分ける", 0, 2),
    TEAMS3("teams3", "3チーム対抗", "全員を 赤・青・緑 の3チームに分ける", 0, 3),
    TEAMS4("teams4", "4チーム対抗", "全員を 赤・青・緑・黄 の4チームに分ける", 0, 4);

    public final String id;
    public final String label;
    public final String desc;
    public final int teamSize;
    public final int teamCount;

    GameMode(String id, String label, String desc, int teamSize, int teamCount) {
        this.id = id;
        this.label = label;
        this.desc = desc;
        this.teamSize = teamSize;
        this.teamCount = teamCount;
    }

    public boolean isTeam() {
        return teamSize > 0 || teamCount > 0;
    }

    public static GameMode byId(String id) {
        for (GameMode m : values()) if (m.id.equals(id)) return m;
        return SOLO;
    }

    public static int indexOf(String id) {
        return byId(id).ordinal();
    }

    public static String[] labels() {
        GameMode[] all = values();
        String[] out = new String[all.length];
        for (int i = 0; i < all.length; i++) out[i] = all[i].label;
        return out;
    }
}
