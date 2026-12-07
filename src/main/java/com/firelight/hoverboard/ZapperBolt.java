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

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                level().addParticle(ZapperFx.PINK_TRAIL,
                        getX() + (random.nextDouble() - 0.5) * 0.06, getY() + (random.nextDouble() - 0.5) * 0.06,
                        getZ() + (random.nextDouble() - 0.5) * 0.06, 0, 0.004, 0);
            }
            if (random.nextInt(3) == 0) {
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
