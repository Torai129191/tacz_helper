package com.example.taczhelper;

import net.minecraft.core.Direction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/** 投げるとバウンドして、少ししたら爆発するグレネード（ブロックは壊さない） */
public class GrenadeEntity extends ThrowableItemProjectile {
    private int fuse = 50;

    public GrenadeEntity(EntityType<? extends GrenadeEntity> type, Level level) {
        super(type, level);
    }

    public GrenadeEntity(Level level, LivingEntity owner) {
        super(ModEntities.GRENADE.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.GRENADE.get();
    }

    @Override
    public void tick() {
        super.tick();
        if (!this.level().isClientSide && --fuse <= 0) {
            this.level().explode(this, this.getX(), this.getY(), this.getZ(), 3.5F, Level.ExplosionInteraction.NONE);
            this.discard();
        }
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        Vec3 v = this.getDeltaMovement();
        Direction d = hit.getDirection();
        Vec3 nv;
        if (d.getAxis() == Direction.Axis.X) nv = new Vec3(-v.x * 0.5, v.y * 0.7, v.z * 0.7);
        else if (d.getAxis() == Direction.Axis.Y) nv = new Vec3(v.x * 0.7, -v.y * 0.4, v.z * 0.7);
        else nv = new Vec3(v.x * 0.7, v.y * 0.7, -v.z * 0.5);
        this.setDeltaMovement(nv);
        Vec3 loc = hit.getLocation().add(d.getStepX() * 0.1, d.getStepY() * 0.1, d.getStepZ() * 0.1);
        this.setPos(loc.x, loc.y, loc.z);
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
