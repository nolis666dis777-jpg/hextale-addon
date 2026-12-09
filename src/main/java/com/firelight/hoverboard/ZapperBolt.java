package com.firelight.hoverboard;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** A fast, nearly flat bolt that leaves pink smoke behind it and bursts into smoke and sparks where it lands. */
public class ZapperBolt extends ThrowableProjectile {
    public ZapperBolt(EntityType<? extends ZapperBolt> type, Level level) {
        super(type, level);
    }

    public ZapperBolt(Level level, LivingEntity owner) {
        super(FirelightHoverboard.ZAPPER_BOLT.get(), owner, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {}

    @Override
    protected double getDefaultGravity() {
        return 0.004; // nearly flat
    }

    /** The tracer reaches a few blocks behind the bolt, so keep it drawn while any of it could be on screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.5);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            // the tracer line is drawn by the renderer; a thin wisp of pink smoke lingers where it passed
            if (tickCount % 2 == 0) {
                level().addParticle(ZapperFx.PINK_TRAIL, getX(), getY(), getZ(), 0, 0.004, 0);
            }
            if (random.nextInt(4) == 0) {
                level().addParticle(ZapperFx.TEAL_FLECK, getX(), getY(), getZ(), 0, 0.01, 0);
            }
        } else if (tickCount > 80) {
            discard();
        }
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        target.hurt(damageSources().thrown(this, getOwner()), ZapperItem.DAMAGE);
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ZapperFx.PINK_SMOKE, getX(), getY(), getZ(), 14, 0.2, 0.2, 0.2, 0.02);
            server.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 10, 0.15, 0.15, 0.15, 0.25);
            server.playSound(null, getX(), getY(), getZ(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.25f, 2.0f);
            discard();
        }
    }
}
