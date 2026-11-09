package com.example.taczhelper;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** ゲームスタートブロックなど。手に持って「空中で右クリック」すると、足元にそのブロックを敷いてくれる */
public class FunctionBlockItem extends BlockItem {
    public FunctionBlockItem(net.minecraft.world.level.block.Block block, Properties props) {
        super(block, props);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        BlockPos pos = BlockPos.containing(player.getX(), player.getY() - 0.1, player.getZ());
        if (!level.isClientSide) {
            BlockState old = level.getBlockState(pos);
            if (old.getDestroySpeed(level, pos) < 0 || !level.isInWorldBounds(pos)) {
                player.displayClientMessage(Component.literal("§cここには敷けないよ"), true);
                return InteractionResultHolder.fail(stack);
            }
            level.setBlock(pos, this.getBlock().defaultBlockState(), 3);
            level.playSound(null, pos, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            player.displayClientMessage(Component.literal("§a足元にブロックを敷いたよ"), true);
            if (!player.getAbilities().instabuild) stack.shrink(1);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
