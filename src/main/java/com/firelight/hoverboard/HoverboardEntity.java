package com.firelight.hoverboard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public class HoverboardEntity extends Entity {
    // --- Tuning ---
    private static final double HOVER_HEIGHT = 1.0;   // blocks above the ground
    private static final double MIN_HEIGHT = 0.8;    // lowest hover height
    private static final double MAX_HEIGHT = 10.0;   // highest hover height
    private static final double RISE_RATE = 0.12;    // blocks per tick of change while a key is held
    private static final double MAX_SPEED = 0.9;      // blocks per tick
    private static final double ACCEL = 0.06;
    private static final float STANCE_OFFSET = 90.0f; // body turn relative to travel; use -90 for the other foot forward
    private static final double DECK_TOP = 0.25;      // height of the deck surface above the entity origin
    private static final double PLAYER_VEHICLE_ATTACH = 0.6; // vanilla player vehicle attachment height

    // Firelight green
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.45f, 1.0f, 0.2f), 1.1f);

    // Client-only visuals
    private static final DustParticleOptions STREAK = new DustParticleOptions(new Vector3f(0.5f, 1.0f, 0.25f), 0.7f);
    private static final DustParticleOptions FLARE = new DustParticleOptions(new Vector3f(0.6f, 1.0f, 0.3f), 2.0f);
    public double visualSpeed;                  // client-side speed, used by the engine sound
    public float verticalInput;                 // -1..1, set by client input while riding
    private double targetHeight = HOVER_HEIGHT; // current hover height above the ground
    public float fanAngle, fanAnglePrev;
    public float bank, bankPrev, pitch, pitchPrev; // degrees, used by the renderer
    private double lastX, lastY, lastZ;
    private float lastYaw;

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
        if (passenger instanceof LivingEntity living) {
            living.yBodyRotO = this.yRotO + STANCE_OFFSET; // keeps the turn smooth between ticks
        }
    }

    // --- Sounds ---
    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level().isClientSide) {
            com.firelight.hoverboard.client.ClientSounds.startLoop(this); // quiet idle hum, louder when ridden
        }
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        level().playLocalSound(getX(), getY(), getZ(), FirelightHoverboard.HOVER_START.get(),
                SoundSource.NEUTRAL, 0.8f, 1.0f, false);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        level().playLocalSound(getX(), getY(), getZ(), FirelightHoverboard.HOVER_STOP.get(),
                SoundSource.NEUTRAL, 0.8f, 1.0f, false);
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
        Vec3 to = from.add(0, -(MAX_HEIGHT + 2.0), 0);
        BlockHitResult hit = level().clip(new ClipContext(from, to,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, this));
        return hit.getType() == HitResult.Type.MISS ? Double.NaN : hit.getLocation().y;
    }

    @Override
    public void tick() {
        super.tick();

        if (level().isClientSide) clientEffects();

        // Only one side simulates: the riding player's client, or the server when nobody rides.
        if (!isControlledByLocalInstance()) return;

        LivingEntity rider = getControllingPassenger();
        Vec3 vel = getDeltaMovement();

        // Rise and descend with the rider's input; settle back to the default height when empty
        if (rider != null) {
            targetHeight = Mth.clamp(targetHeight + verticalInput * RISE_RATE, MIN_HEIGHT, MAX_HEIGHT);
        } else {
            verticalInput = 0;
            targetHeight += (HOVER_HEIGHT - targetHeight) * 0.05;
        }

        // Vertical: damped spring toward ground + targetHeight
        double ground = groundY();
        double vy;
        if (Double.isNaN(ground)) {
            vy = vel.y - 0.04; // nothing below: fall
        } else {
            double error = (ground + targetHeight) - getY();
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

    /** Fan spin, banking, light streak, rear flare, foot flames, glow, sparks and dust. Runs on every client that can see the board. */
    private void clientEffects() {
        if (tickCount <= 1) { lastX = getX(); lastY = getY(); lastZ = getZ(); lastYaw = getYRot(); }
        double dy = getY() - lastY;
        double speed = Math.min(2.0, Math.hypot(getX() - lastX, getZ() - lastZ));
        visualSpeed = speed;
        float yawDelta = Mth.wrapDegrees(getYRot() - lastYaw);
        double prevX = lastX, prevZ = lastZ;
        lastX = getX(); lastY = getY(); lastZ = getZ(); lastYaw = getYRot();

        fanAnglePrev = fanAngle;
        fanAngle += 0.35f + (float) speed * 2.5f;

        // Bank into turns and pitch with vertical movement (flip a sign if it leans the wrong way)
        bankPrev = bank;
        pitchPrev = pitch;
        float targetBank = Mth.clamp(yawDelta * 1.2f, -18f, 18f) * (float) Math.min(1.0, speed * 3.0);
        bank += (targetBank - bank) * 0.25f;
        float targetPitch = Mth.clamp((float) (-dy * 60.0), -15f, 15f);
        pitch += (targetPitch - pitch) * 0.2f;

        float yaw = getYRot() * Mth.DEG_TO_RAD;
        double fx = -Mth.sin(yaw), fz = Mth.cos(yaw); // forward
        var r = this.random;
        final double rear = 1.0;
        double rx = getX() - fx * rear, rz = getZ() - fz * rear, ry = getY() + 0.2;

        // Long thin light streak from the rear, drawn as a continuous line between ticks
        if (speed > 0.1) {
            double sx = prevX - fx * rear, sz = prevZ - fz * rear;
            int steps = Math.min(16, Math.max(1, (int) (Math.hypot(rx - sx, rz - sz) / 0.12)));
            for (int i = 0; i < steps; i++) {
                double t = (i + 1.0) / steps;
                level().addParticle(STREAK, sx + (rx - sx) * t, ry, sz + (rz - sz) * t, 0, 0, 0);
            }
            // Bright flare at the tail
            level().addParticle(FLARE, rx, ry, rz, -fx * 0.05, 0.0, -fz * 0.05);
        } else if ((tickCount & 3) == 0) {
            level().addParticle(STREAK, rx, ry, rz, -fx * 0.02, 0.01, -fz * 0.02);
        }

        // Green flames licking up around the rider's feet
        if (r.nextInt(2) == 0) {
            for (int side = -1; side <= 1; side += 2) {
                level().addParticle(GREEN,
                        getX() + fx * 0.4 * side + (r.nextDouble() - 0.5) * 0.25,
                        getY() + 0.3,
                        getZ() + fz * 0.4 * side + (r.nextDouble() - 0.5) * 0.25,
                        0, 0.06 + r.nextDouble() * 0.05, 0);
            }
        }

        // Hover glow dripping down under the board
        if ((tickCount & 1) == 0) {
            level().addParticle(GREEN,
                    getX() + (r.nextDouble() - 0.5) * 1.0, getY() + 0.05, getZ() + (r.nextDouble() - 0.5) * 1.0,
                    0, -0.04, 0);
        }

        // Crackling sparks at speed
        if (speed > 0.45 && r.nextInt(2) == 0) {
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, rx, ry, rz,
                    -fx * 0.2 + (r.nextDouble() - 0.5) * 0.2, 0.05, -fz * 0.2 + (r.nextDouble() - 0.5) * 0.2);
        }

        // Dust (or spray over water) kicked up from the ground below
        if ((tickCount & 1) == 0) {
            double g = groundY();
            if (!Double.isNaN(g) && getY() - g < 2.0) {
                BlockState st = level().getBlockState(BlockPos.containing(getX(), g - 0.1, getZ()));
                int n = 1 + (int) (speed * 5);
                for (int i = 0; i < n; i++) {
                    double px = getX() + (r.nextDouble() - 0.5) * 0.9, pz = getZ() + (r.nextDouble() - 0.5) * 0.9;
                    if (!st.getFluidState().isEmpty()) {
                        level().addParticle(ParticleTypes.SPLASH, px, g + 0.05, pz, 0, 0.1, 0);
                    } else if (!st.isAir()) {
                        level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, st),
                                px, g + 0.05, pz, 0, 0.05 + speed * 0.1, 0);
                    }
                }
            }
        }
    }
}
