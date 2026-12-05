package com.firelight.hoverboard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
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
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayDeque;

public class HoverboardEntity extends Entity {
    // --- Tuning ---
    private static final double HOVER_HEIGHT = 1.0;   // default blocks above the ground
    private static final double MIN_HEIGHT = 0.8;     // lowest hover height
    private static final double MAX_HEIGHT = 10.0;    // highest hover height
    private static final double RISE_RATE = 0.12;     // blocks per tick of change while a key is held
    private static final double MAX_SPEED = 0.9;      // blocks per tick
    private static final double ACCEL = 0.06;
    private static final float STANCE_OFFSET = 90.0f; // body turn relative to travel; use -90 for the other foot forward
    private static final double DECK_TOP = 0.25;      // height of the deck surface above the entity origin
    private static final double PLAYER_VEHICLE_ATTACH = 0.6; // vanilla player vehicle attachment height
    private static final double CRASH_SPEED = 0.35;   // hitting a wall faster than this makes the crash effects

    // Firelight green
    private static final DustParticleOptions GREEN = new DustParticleOptions(new Vector3f(0.45f, 1.0f, 0.2f), 1.1f);

    private static final int TRAIL_POINTS = 40; // about two seconds of light trail

    // Client-only visuals and input
    /** The light trail: where the tail of the board has been, newest first. Drawn by the renderer. */
    public final ArrayDeque<Vec3> trail = new ArrayDeque<>();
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

    /** The trail reaches well beyond the board, so keep drawing the board while any of it could be on screen. */
    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(20.0);
    }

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
        if (!level().isClientSide) {
            // A crash that throws you off the board is safe too: three seconds of no wall-impact damage.
            passenger.getPersistentData().putLong(KineticGuard.SAFE_UNTIL, level().getGameTime() + 60);
        }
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
        double speedBefore = Math.hypot(vx, vz);
        move(MoverType.SELF, getDeltaMovement());

        // Hitting a wall: the board stops dead and throws sparks, but the rider is never hurt (see KineticGuard).
        if (horizontalCollision && speedBefore > CRASH_SPEED) {
            level().playLocalSound(getX(), getY(), getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.NEUTRAL, 0.8f, 0.7f, false);
            for (int i = 0; i < 8; i++) {
                level().addParticle(ParticleTypes.CRIT, getX(), getY() + 0.3, getZ(),
                        (this.random.nextDouble() - 0.5) * 0.5, 0.2, (this.random.nextDouble() - 0.5) * 0.5);
            }
        }
    }

    /** Fan spin, banking, light streak, rear flare, foot flames, glow, sparks and dust. Runs on every client that can see the board. */
    private void clientEffects() {
        if (tickCount <= 1) { lastX = getX(); lastY = getY(); lastZ = getZ(); lastYaw = getYRot(); }
        double dy = getY() - lastY;
        double speed = Math.min(2.0, Math.hypot(getX() - lastX, getZ() - lastZ));
        visualSpeed = speed;
        float yawDelta = Mth.wrapDegrees(getYRot() - lastYaw);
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
        final double rear = 1.2;
        double rx = getX() - fx * rear, rz = getZ() - fz * rear, ry = getY() + 0.2;

        // Light trail: remember where the tail has been while moving, and let it fade away when stopped
        if (speed > 0.06) {
            trail.addFirst(new Vec3(rx, ry, rz));
            while (trail.size() > TRAIL_POINTS) {
                trail.removeLast();
            }
        } else if (!trail.isEmpty()) {
            trail.removeLast();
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
