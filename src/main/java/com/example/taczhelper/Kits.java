package com.example.taczhelper;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Kits {
    /** この並び順が設定ブロックのキット番号になる */
    public static final List<String> NAMES = List.of("br", "1v1", "none");

    public static boolean give(ServerPlayer p, String name) {
        switch (name) {
            case "1v1" -> {
                armor(p, Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
                p.addItem(gun("tacz:ak47", 30));
                p.addItem(ammo("tacz:762x39", 64));
                p.addItem(ammo("tacz:762x39", 64));
                p.addItem(gun("tacz:glock_17", 17));
                p.addItem(ammo("tacz:9mm", 64));
                p.addItem(new ItemStack(Items.GOLDEN_APPLE, 3));
            }
            case "br" -> {
                p.addItem(gun("tacz:glock_17", 17));
                p.addItem(ammo("tacz:9mm", 32));
                p.addItem(new ItemStack(Items.COOKED_BEEF, 8));
            }
            case "none" -> { }
            default -> { return false; }
        }
        return true;
    }

    public static List<ItemStack> randomLoot(RandomSource r) {
        List<ItemStack> out = new ArrayList<>();
        LootConfig.Weapon w = LootConfig.pick(r);
        ItemStack g = gun(w.gun(), w.mag());
        if (!g.isEmpty()) {
            CompoundTag display = g.getOrCreateTagElement("display");
            ListTag lore = new ListTag();
            lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal(LootConfig.TIER_NAME[w.tier()]))));
            display.put("Lore", lore);
        }
        out.add(g);
        out.add(ammo(w.ammo(), 30 + r.nextInt(35)));
        int extra = 1 + (r.nextInt(4) == 0 ? 1 : 0);
        for (int i = 0; i < extra; i++) out.add(randomSupply(r));
        return out;
    }

    /** 回復・シールド・グレネードのどれか */
    private static ItemStack randomSupply(RandomSource r) {
        int roll = r.nextInt(100);
        if (roll < 30) return new ItemStack(ModItems.BANDAGE.get(), 2 + r.nextInt(3));
        if (roll < 55) return new ItemStack(ModItems.SHIELD_SMALL.get(), 1 + r.nextInt(2));
        if (roll < 68) return new ItemStack(ModItems.SHIELD_BIG.get(), 1);
        if (roll < 76) return new ItemStack(ModItems.MEDKIT.get(), 1);
        if (roll < 81) return new ItemStack(ModItems.SLURP.get(), 1);
        return new ItemStack(ModItems.GRENADE.get(), 1 + r.nextInt(2));
    }

    /** チェストにランダムなルートを入れる */
    public static void fillChest(ChestBlockEntity chest, RandomSource r) {
        List<ItemStack> loot = randomLoot(r);
        List<Integer> slots = new ArrayList<>();
        for (int i = 0; i < 27; i++) slots.add(i);
        Collections.shuffle(slots);
        for (int i = 0; i < loot.size(); i++) chest.setItem(slots.get(i), loot.get(i));
    }

    private static void armor(ServerPlayer p, Item head, Item chest, Item legs, Item feet) {
        p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(head));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(chest));
        p.setItemSlot(EquipmentSlot.LEGS, new ItemStack(legs));
        p.setItemSlot(EquipmentSlot.FEET, new ItemStack(feet));
    }

    private static ItemStack gun(String gunId, int mag) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "modern_kinetic_gun"));
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(item);
        CompoundTag t = s.getOrCreateTag();
        t.putString("GunId", gunId);
        t.putInt("GunCurrentAmmoCount", mag);
        return s;
    }

    private static ItemStack ammo(String ammoId, int count) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation("tacz", "ammo"));
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        ItemStack s = new ItemStack(item, count);
        s.getOrCreateTag().putString("AmmoId", ammoId);
        return s;
    }

    private Kits() {}
}
