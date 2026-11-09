package com.example.taczhelper;

import java.util.ArrayList;
import java.util.List;

/** 巨大島の設計図（地形の高さ・湖・山・建物の場所）。世界には触らない計算だけのクラス */
public final class IslandPlan {

    /** 島に置く建物1つ分。ox,oz は建物の原点、px,pz,pr は地面を平らにする円 */
    public static final class Poi {
        public final Blueprints.Shape shape;
        public final int ox, oz, px, pz, pr;
        public int py;

        Poi(Blueprints.Shape shape, int ox, int oz, int px, int pz, int pr) {
            this.shape = shape;
            this.ox = ox;
            this.oz = oz;
            this.px = px;
            this.pz = pz;
            this.pr = pr;
        }
    }

    public final int radius;
    public final int y0; // 水面（湖の水面）の高さ
    public final List<Poi> pois = new ArrayList<>();
    private final long seed;
    private final double[][] mountains; // 中心x, 中心z, 半径, 高さ
    private final double[][] lakes;     // 中心x, 中心z, 半径, 深さ

    public IslandPlan(int radius, long seed, int y0) {
        this.radius = radius;
        this.seed = seed;
        this.y0 = y0;
        if (radius >= 100) {
            // ---- 大きい島 (半径130を基準) ----
            poi(Blueprints.Shape.TOWN, 0, -38, 0, -3, 48);
            poi(Blueprints.Shape.FORTRESS, -80, -20, -80, 0, 32);
            poi(Blueprints.Shape.ARENA, 88, -20, 88, -10, 14);
            poi(Blueprints.Shape.MARKET, 75, 30, 75, 36, 13);
            poi(Blueprints.Shape.CHURCH, 62, 2, 62, 8, 10);
            poi(Blueprints.Shape.MAZE, 0, 72, 0, 79, 12);
            poi(Blueprints.Shape.PYRAMID, 45, 80, 45, 86, 10);
            poi(Blueprints.Shape.WINDMILL, -15, 100, -15, 104, 9);
            poi(Blueprints.Shape.GARDEN, -75, 45, -75, 52, 11);
            poi(Blueprints.Shape.LIGHTHOUSE, 95, 45, 95, 49, 7);
            poi(Blueprints.Shape.CAMP, 55, -70, 55, -68, 10);
            poi(Blueprints.Shape.TREEHOUSE, -45, -80, -45, -77, 8);
            poi(Blueprints.Shape.UFO, 70, 68, 70, 75, 10);
            poi(Blueprints.Shape.ROCKET, 30, 52, 30, 55, 7);
            mountains = new double[][]{{-10, -95, 22, 30}, {95, -60, 18, 22}};
            lakes = new double[][]{{-50, 75, 15, 9}};
        } else {
            // ---- 小さい島 (半径70) ----
            poi(Blueprints.Shape.FOUNTAIN, 0, -7, 0, 0, 11);
            poi(Blueprints.Shape.COTTAGE, -30, -6, -30, -4, 7);
            poi(Blueprints.Shape.COTTAGE, 30, -6, 30, -4, 7);
            poi(Blueprints.Shape.MUSHROOM, -22, 24, -22, 26, 8);
            poi(Blueprints.Shape.WINDMILL, 20, 30, 20, 34, 9);
            poi(Blueprints.Shape.CAMP, -5, -45, -5, -43, 10);
            poi(Blueprints.Shape.DOME, 40, -32, 40, -26, 8);
            poi(Blueprints.Shape.LIGHTHOUSE, -40, 35, -40, 39, 7);
            mountains = new double[][]{{25, -45, 14, 14}};
            lakes = new double[][]{{-35, -35, 10, 7}};
        }
        for (Poi p : pois) {
            p.py = Math.max(rawTop(p.px, p.pz), y0 + 1);
        }
    }

    private void poi(Blueprints.Shape s, int ox, int oz, int px, int pz, int pr) {
        pois.add(new Poi(s, ox, oz, px, pz, pr));
    }

    // ---------- 値のノイズ ----------

    private double hash(int x, int z) {
        long h = seed + x * 341873128712L + z * 132897987541L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        h ^= h >>> 16;
        return (h & 0xFFFFFF) / (double) 0x1000000;
    }

    private double noise(double x, double z) {
        int x0 = (int) Math.floor(x), z0 = (int) Math.floor(z);
        double fx = x - x0, fz = z - z0;
        fx = fx * fx * (3 - 2 * fx);
        fz = fz * fz * (3 - 2 * fz);
        double a = hash(x0, z0), b = hash(x0 + 1, z0), c = hash(x0, z0 + 1), d = hash(x0 + 1, z0 + 1);
        double top = a + (b - a) * fx;
        double bot = c + (d - c) * fx;
        return top + (bot - top) * fz;
    }

    private double fbm(double x, double z) {
        return noise(x, z) * 0.55 + noise(x * 2.1 + 17, z * 2.1 - 9) * 0.3 + noise(x * 4.3 - 5, z * 4.3 + 3) * 0.15;
    }

    private static double smooth(double edge0, double edge1, double x) {
        double t = Math.max(0, Math.min(1, (x - edge0) / (edge1 - edge0)));
        return t * t * (3 - 2 * t);
    }

    // ---------- 地形 ----------

    /** 島の縁までの割合 (0=中心, 1=縁)。1以上は島の外 */
    public double rr(int dx, int dz) {
        double d = Math.sqrt((double) dx * dx + (double) dz * dz);
        double a = Math.atan2(dz, dx);
        double reff = radius * (0.9 + 0.1 * noise(3 * Math.cos(a) + 50, 3 * Math.sin(a) - 50));
        return d / reff;
    }

    private int rawTop(int dx, int dz) {
        double rr = Math.min(rr(dx, dz), 1.0);
        double dome = 1 - rr * rr;
        double hills = (fbm(dx * 0.025, dz * 0.025) - 0.5) * 12.0;
        double fall = smooth(1.0, 0.78, rr);
        double h = y0 + 1.0 + (dome * 5.0 + hills) * fall + (1 - fall) * -1.0;
        for (double[] m : mountains) {
            double d = Math.hypot(dx - m[0], dz - m[1]);
            if (d < m[2]) {
                double t = Math.cos(d / m[2] * Math.PI / 2);
                h += m[3] * t * t * (0.75 + 0.5 * fbm(dx * 0.08, dz * 0.08));
            }
        }
        for (double[] l : lakes) {
            double d = Math.hypot(dx - l[0], dz - l[1]);
            if (d < l[2]) {
                double t = d / l[2];
                h -= l[3] * (1 - t * t);
            }
        }
        return (int) Math.floor(h);
    }

    public boolean inside(int dx, int dz) {
        return rr(dx, dz) < 1.0;
    }

    public boolean inLake(int dx, int dz) {
        for (double[] l : lakes) {
            if (Math.hypot(dx - l[0], dz - l[1]) < l[2]) return true;
        }
        return false;
    }

    /** 地面のいちばん上のブロックの高さ（建物の下は平らにならしてある） */
    public int top(int dx, int dz) {
        int h = rawTop(dx, dz);
        for (Poi p : pois) {
            double d = Math.hypot(dx - p.px, dz - p.pz);
            if (d <= p.pr) {
                h = p.py;
            } else if (d < p.pr + 8) {
                double t = smooth(0, 1, (d - p.pr) / 8.0);
                h = (int) Math.round(p.py * (1 - t) + h * t);
            }
        }
        if (!inLake(dx, dz)) h = Math.max(h, y0 + 1); // 湖以外は必ず水面より上
        return h;
    }

    /** 島の底（とがった形）の高さ */
    public int bottom(int dx, int dz, int top) {
        double rr = Math.min(rr(dx, dz), 1.0);
        double dome = 1 - rr * rr;
        double t = 4 + 18 * Math.pow(dome, 1.3) + (fbm(dx * 0.06 + 9, dz * 0.06 - 4) - 0.5) * 8;
        return top - (int) Math.max(4, t);
    }

    public boolean isBeach(int dx, int dz) {
        return rr(dx, dz) > 0.9;
    }

    /** 建物のまわりかどうか（木を生やさない） */
    public boolean nearPad(int dx, int dz, int margin) {
        for (Poi p : pois) {
            if (Math.hypot(dx - p.px, dz - p.pz) <= p.pr + margin) return true;
        }
        return false;
    }

    public double forest(int dx, int dz) {
        return fbm(dx * 0.045 + 100, dz * 0.045 + 200);
    }

    /** 乱数がわりの安定した値 0..1 */
    public double rand(int x, int z, int salt) {
        return hash(x * 31 + salt, z * 17 - salt);
    }
}
