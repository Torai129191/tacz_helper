package com.example.taczhelper;

import net.minecraft.util.RandomSource;
import net.minecraftforge.fml.loading.FMLPaths;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * 武器のレアリティ表。config/taczhelper-weapons.txt を書き換えれば、武器を自由に変えられる。
 * 1行 = 「レアリティ,銃ID,弾ID,マガジン弾数」
 */
public final class LootConfig {
    public record Weapon(int tier, String gun, String ammo, int mag) {}

    public static final String[] TIER_NAME = {"§7コモン", "§aアンコモン", "§9レア", "§5エピック", "§6レジェンダリー"};
    private static final String[] TIER_KEY = {"common", "uncommon", "rare", "epic", "legendary"};
    private static final int[] TIER_WEIGHT = {40, 28, 18, 10, 4};

    private static final String DEFAULT = """
            # 武器リスト。1行 = レアリティ,銃ID,弾ID,マガジン弾数
            # レアリティは common / uncommon / rare / epic / legendary のどれか
            # 銃IDは、クリエイティブのタブや /give で出した銃の GunId と同じ名前にしてね
            common,tacz:glock_17,tacz:9mm,17
            common,tacz:p320,tacz:9mm,17
            common,tacz:cz75,tacz:9mm,16
            common,tacz:m1911,tacz:45acp,7
            uncommon,tacz:hk_mp5a5,tacz:9mm,30
            uncommon,tacz:uzi,tacz:9mm,32
            uncommon,tacz:m870,tacz:12g,8
            uncommon,tacz:db_short,tacz:12g,2
            rare,tacz:ak47,tacz:762x39,30
            rare,tacz:m4a1,tacz:556x45,30
            rare,tacz:hk416d,tacz:556x45,30
            rare,tacz:sks_tactical,tacz:762x39,10
            epic,tacz:scar_h,tacz:308,20
            epic,tacz:m700,tacz:308,5
            epic,tacz:spr15hb,tacz:556x45,10
            epic,tacz:m249,tacz:556x45,100
            legendary,tacz:deagle_golden,tacz:50ae,7
            legendary,tacz:ai_awp,tacz:338,5
            legendary,tacz:m95,tacz:50bmg,5
            """;

    private static List<Weapon> weapons = null;

    private static void ensureLoaded() {
        if (weapons != null) return;
        List<Weapon> list = new ArrayList<>();
        try {
            Path path = FMLPaths.CONFIGDIR.get().resolve("taczhelper-weapons.txt");
            if (!Files.exists(path)) Files.writeString(path, DEFAULT, StandardCharsets.UTF_8);
            for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                String[] p = line.split(",");
                if (p.length < 4) continue;
                int tier = -1;
                for (int i = 0; i < TIER_KEY.length; i++) if (TIER_KEY[i].equalsIgnoreCase(p[0].trim())) tier = i;
                if (tier < 0) continue;
                try {
                    list.add(new Weapon(tier, p[1].trim(), p[2].trim(), Integer.parseInt(p[3].trim())));
                } catch (NumberFormatException ignored) {
                }
            }
        } catch (IOException ignored) {
        }
        if (list.isEmpty()) list.add(new Weapon(0, "tacz:glock_17", "tacz:9mm", 17));
        weapons = list;
    }

    /** レアリティをくじ引きして、その中から武器を1つ選ぶ */
    public static Weapon pick(RandomSource r) {
        ensureLoaded();
        int total = 0;
        for (int w : TIER_WEIGHT) total += w;
        int roll = r.nextInt(total);
        int tier = 0;
        for (int i = 0; i < TIER_WEIGHT.length; i++) {
            if (roll < TIER_WEIGHT[i]) {
                tier = i;
                break;
            }
            roll -= TIER_WEIGHT[i];
        }
        for (int attempt = 0; attempt < 5; attempt++) {
            List<Weapon> pool = new ArrayList<>();
            for (Weapon w : weapons) if (w.tier() == tier) pool.add(w);
            if (!pool.isEmpty()) return pool.get(r.nextInt(pool.size()));
            tier = Math.max(0, tier - 1);
        }
        return weapons.get(r.nextInt(weapons.size()));
    }

    private LootConfig() {}
}
