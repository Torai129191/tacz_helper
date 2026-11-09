package com.example.taczhelper;

import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;


/** 回復・シールド・グレネード */
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, TaczHelper.MODID);



    public static final RegistryObject<Item> BANDAGE = ITEMS.register("bandage",
            () -> new HealItem(new Item.Properties().stacksTo(16), HealItem.Kind.BANDAGE));
    public static final RegistryObject<Item> MEDKIT = ITEMS.register("medkit",
            () -> new HealItem(new Item.Properties().stacksTo(4), HealItem.Kind.MEDKIT));
    public static final RegistryObject<Item> SHIELD_SMALL = ITEMS.register("shield_small",
            () -> new HealItem(new Item.Properties().stacksTo(8), HealItem.Kind.SHIELD_SMALL));
    public static final RegistryObject<Item> SHIELD_BIG = ITEMS.register("shield_big",
            () -> new HealItem(new Item.Properties().stacksTo(4), HealItem.Kind.SHIELD_BIG));
    public static final RegistryObject<Item> SLURP = ITEMS.register("slurp",
            () -> new HealItem(new Item.Properties().stacksTo(4), HealItem.Kind.SLURP));
    public static final RegistryObject<Item> GRENADE = ITEMS.register("grenade",
            () -> new GrenadeItem(new Item.Properties().stacksTo(8)));


    private ModItems() {}
}
