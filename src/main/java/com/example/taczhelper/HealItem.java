package com.example.taczhelper;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * フォートナイト風の回復アイテム。HP=20(表示100)、シールド=黄色いハート(最大20、表示100)。
 * ゲーム内の 1 = フォートナイトの 5。
 */
public class HealItem extends Item {
    public enum Kind {
        BANDAGE("包帯", 60, "HP +15 （最大75まで）", UseAnim.EAT),
        MEDKIT("メディキット", 200, "HP を全回復", UseAnim.EAT),
        SHIELD_SMALL("小さなシールド", 40, "シールド +25 （最大50まで）", UseAnim.DRINK),
        SHIELD_BIG("シールドポーション", 100, "シールド +50 （最大100まで）", UseAnim.DRINK),
        SLURP("スラープジュース", 80, "HP +20 と シールド +20", UseAnim.DRINK);

        public final String label;
        public final int ticks;
        public final String desc;
        public final UseAnim anim;

        Kind(String label, int ticks, String desc, UseAnim anim) {
            this.label = label;
            this.ticks = ticks;
            this.desc = desc;
            this.anim = anim;
        }
    }

    private final Kind kind;

    public HealItem(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.literal((kind.anim == UseAnim.DRINK ? "§b" : "§a") + kind.label);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind.anim;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return kind.ticks;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide) {
            float hp = entity.getHealth();
            float max = entity.getMaxHealth();
            float sh = entity.getAbsorptionAmount();
            switch (kind) {
                case BANDAGE -> {
                    if (hp < 15.0F) entity.setHealth(Math.min(15.0F, hp + 3.0F));
                }
                case MEDKIT -> entity.setHealth(max);
                case SHIELD_SMALL -> {
                    if (sh < 10.0F) entity.setAbsorptionAmount(Math.min(10.0F, sh + 5.0F));
                }
                case SHIELD_BIG -> entity.setAbsorptionAmount(Math.min(20.0F, sh + 10.0F));
                case SLURP -> {
                    entity.setHealth(Math.min(max, hp + 4.0F));
                    entity.setAbsorptionAmount(Math.min(20.0F, sh + 4.0F));
                }
            }
            level.playSound(null, entity.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8F, 1.4F);
        }
        if (!(entity instanceof Player p) || !p.getAbilities().instabuild) {
            stack.shrink(1);
        }
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tips, TooltipFlag flag) {
        tips.add(Component.literal("§e" + kind.desc));
        tips.add(Component.literal("§7長押しで使う（" + (kind.ticks / 20.0) + "秒）"));
    }
}
