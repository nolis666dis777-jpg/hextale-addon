package com.firelight.hoverboard;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class HoverboardEntity extends Entity {
    // --- Tuning ---
    private static final double HOVER_HEIGHT = 1.0;   // blocks above the ground
    private static final double MAX_SPEED = 0.9;      // blocks per tick
    private static final double ACCEL = 0.06;
    private static final float STANCE_OFFSET = 90.0f; // body turn relative to travel; use -90 for the other foot forward
    private static final double DECK_TOP = 0.25;      // height of the deck surface above the entity origin
    private static final double PLAYER_VEHICLE_ATTACH = 0.6; // vanilla player vehicle attachment height

    public HoverboardEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.setNoGravity(true); // we do our own vertical motion
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder builder) {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override public boolean isPickable() { return !isRemoved(); }
    @Override protected boolean canAddPassenger(Entity p) { return getPassengers().isEmpty(); }

    /** The rider stands instead of sitting. */
    @Override public boolean shouldRiderSit() { return false; }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity le ? le : null;
    }

    /** Puts the rider's feet on the deck. */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, EntityDimensions dims, float scale) {
        return new Vec3(0, DECK_TOP + PLAYER_VEHICLE_ATTACH, 0);
    }

    // Keep the rider's body turned sideways to the direction of travel (surf stance).
    private void orientRider(Entity passenger) {
        passenger.setYBodyRot(this.getYRot() + STANCE_OFFSET);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        orientRider(passenger);
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        super.positionRider(passenger, move);
        orientRider(passenger);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) return InteractionResult.PASS;
        if (!level().isClientSide) {
            return player.startRiding(this) ? InteractionResult.CONSUME : InteractionResult.PASS;
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && !isRemoved() && source.getEntity() instanceof Player) {
            spawnAtLocation(FirelightHoverboard.HOVERBOARD_ITEM.get());
            discard();
            return true;
        }
        return false;
    }

    /** Height of the surface below us, or NaN if nothing within range. */
    private double groundY() {
        Vec3 from = position().add(0, 0.5, 0);
        Vec3 to = from.add(0, -4.0, 0);
        BlockHitResult hit = level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        return hit.getType() == HitResult.Type.MISS ? Double.NaN : hit.getLocation().y;
    }

    @Override
    public void tick() {
        super.tick();

        // Only one side simulates: the riding player's client, or the server when nobody rides.
        if (!isControlledByLocalInstance()) return;

        LivingEntity rider = getControllingPassenger();
        Vec3 vel = getDeltaMovement();

        // Vertical: damped spring toward ground + HOVER_HEIGHT
        double ground = groundY();
        double vy;
        if (Double.isNaN(ground)) {
            vy = vel.y - 0.04; // nothing below: fall
        } else {
            double error = (ground + HOVER_HEIGHT) - getY();
            vy = vel.y * 0.75 + error * 0.12;
        }

        // Horizontal: rider input along the rider's facing, with friction
        double vx = vel.x * 0.92, vz = vel.z * 0.92;
        if (rider != null) {
            setYRot(rider.getYRot());
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            double fx = -Mth.sin(yaw), fz = Mth.cos(yaw); // forward
            double lx = Mth.cos(yaw), lz = Mth.sin(yaw);  // left
            vx += (fx * rider.zza + lx * rider.xxa) * ACCEL;
            vz += (fz * rider.zza + lz * rider.xxa) * ACCEL;
            double speed = Math.hypot(vx, vz);
            if (speed > MAX_SPEED) {
                vx *= MAX_SPEED / speed;
                vz *= MAX_SPEED / speed;
            }
        }

        setDeltaMovement(vx, vy, vz);
        move(MoverType.SELF, getDeltaMovement());
    }
}
