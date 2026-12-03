package com.firelight.hoverboard;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import com.firelight.hoverboard.hex.HexIntegration;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.AABB;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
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
    private static final double MAX_SPEED = 0.9;      // blocks per tick (with life essence)
    private static final double SPUTTER_SPEED = 0.3;  // top speed with no life essence left
    private static final double LOW_HEIGHT = 0.4;     // where the board settles with no air left
    private static final double ACCEL = 0.06;
    private static final float STANCE_OFFSET = 90.0f; // body turn relative to travel; use -90 for the other foot forward
    private static final double DECK_TOP = 0.25;      // height of the deck surface above the entity origin
    private static final double PLAYER_VEHICLE_ATTACH = 0.6; // vanilla player vehicle attachment height

    // Fuel: air gives lift, life gives thrust (synced so the riding client can react to an empty tank)
    private static final EntityDataAccessor<Integer> DATA_AIR =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_LIFE =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.INT);
    // The board's runes: strengths packed 4 bits each (see HexIntegration), and the exact saved runes for the item
    private static final EntityDataAccessor<Integer> DATA_RUNES =
            SynchedEntityData.defineId(HoverboardEntity.class, EntityDataSerializers.INT);
    private Tag runesTag;
    // Server-side movement tracking, used to work out how much fuel a ride burns
    private double sLastX, sLastY, sLastZ, accRise, accSpeed;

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

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_AIR, 0);
        builder.define(DATA_LIFE, 0);
        builder.define(DATA_RUNES, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        setFuel(tag.getInt("Air"), tag.getInt("Life"));
        setRunes(tag.contains("Runes") ? tag.get("Runes") : null);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Air", getAir());
        tag.putInt("Life", getLife());
        if (runesTag != null) tag.put("Runes", runesTag);
    }

    public void setRunes(Tag saved) {
        this.runesTag = saved;
        this.entityData.set(DATA_RUNES, saved == null ? 0 : HexIntegration.pack(saved));
    }

    /** Strength (0-4) of one of the runes, by the constants in {@link HexIntegration}. Works on both sides. */
    public int rune(int which) {
        return (this.entityData.get(DATA_RUNES) >> (4 * which)) & 15;
    }

    public int getAir() { return this.entityData.get(DATA_AIR); }
    public int getLife() { return this.entityData.get(DATA_LIFE); }

    public void setFuel(int air, int life) {
        this.entityData.set(DATA_AIR, Mth.clamp(air, 0, HoverboardItem.AIR_CAPACITY));
        this.entityData.set(DATA_LIFE, Mth.clamp(life, 0, HoverboardItem.LIFE_CAPACITY));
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
        int breath = rune(HexIntegration.BREATH);
        if (!level().isClientSide && breath > 0) {
            passenger.getPersistentData().putLong(SoftLanding.UNTIL, level().getGameTime() + 100);
            passenger.getPersistentData().putFloat(SoftLanding.AMOUNT, HexIntegration.cushion(breath));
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
            ItemStack drop = new ItemStack(FirelightHoverboard.HOVERBOARD_ITEM.get());
            HoverboardItem.setFuel(drop, getAir(), getLife());
            HexIntegration.applyRunes(drop, runesTag);
            spawnAtLocation(drop);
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

        if (level().isClientSide) clientEffects(); else serverFuelTick();

        // Only one side simulates: the riding player's client, or the server when nobody rides.
        if (!isControlledByLocalInstance()) return;

        LivingEntity rider = getControllingPassenger();
        Vec3 vel = getDeltaMovement();

        // Rise and descend with the rider's input; settle back to the default height when empty
        boolean creative = rider instanceof Player p && p.isCreative();
        boolean lift = creative || getAir() > 0;      // air essence: lift
        boolean thrust = creative || getLife() > 0;   // life essence: thrust
        if (rider != null && lift) {
            targetHeight = Mth.clamp(targetHeight + verticalInput * RISE_RATE, MIN_HEIGHT, MAX_HEIGHT);
        } else if (rider != null) {
            targetHeight += (LOW_HEIGHT - targetHeight) * 0.1; // out of air: sink toward the ground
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
            // Bellows: a harder pull away from a standstill
            double accel = ACCEL * (Math.hypot(vx, vz) < 0.25 ? HexIntegration.kickScale(rune(HexIntegration.BELLOWS)) : 1.0);
            vx += (fx * rider.zza + lx * rider.xxa) * accel;
            vz += (fz * rider.zza + lz * rider.xxa) * accel;
            double speed = Math.hypot(vx, vz);
            // Motor: a higher top speed
            double cap = (thrust ? MAX_SPEED : SPUTTER_SPEED) * HexIntegration.motorScale(rune(HexIntegration.MOTOR));
            if (speed > cap) {
                vx *= cap / speed;
                vz *= cap / speed;
            }
        }

        setDeltaMovement(vx, vy, vz);
        move(MoverType.SELF, getDeltaMovement());
    }

    /**
     * Server side: burns fuel while someone rides (air for lift, life for thrust), refills from nearby Essence Jars,
     * and shows the tanks on the rider's action bar. The riding client moves the board, so the server works out
     * what a ride cost from how far the board actually moved.
     */
    private void serverFuelTick() {
        double dx = getX() - sLastX, dz = getZ() - sLastZ, dy = getY() - sLastY;
        sLastX = getX(); sLastY = getY(); sLastZ = getZ();
        if (tickCount <= 1) return;

        LivingEntity rider = getControllingPassenger();
        if (rider == null) { accRise = 0; accSpeed = 0; return; }

        accRise += Math.max(0.0, dy);
        accSpeed = Math.max(accSpeed, Math.hypot(dx, dz));
        boolean creative = rider instanceof Player p && p.isCreative();

        if (tickCount % 10 == 0) {
            if (!creative) {
                int airCost = 1 + (accSpeed > 0.15 ? 1 : 0) + (accRise > 0.3 ? 2 : 0);
                int lifeCost = (accSpeed > 0.3 ? 1 : 0) + (accSpeed > 0.6 ? 1 : 0);
                int dam = rune(HexIntegration.DAM); // Dam: a burst may cost no air
                if (dam > 0 && this.random.nextFloat() < HexIntegration.thrift(dam)) {
                    airCost = 0;
                }
                setFuel(getAir() - airCost, getLife() - lifeCost);
            }
            accRise = 0;
            accSpeed = 0;

            // Fireproofing: Fire Resistance while riding
            int fire = rune(HexIntegration.FIREPROOFING);
            if (fire > 0) {
                rider.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, HexIntegration.fireTicks(fire), 0, true, false));
            }

            // Fly near a jar and the tanks sip from it.
            if (rider instanceof Player player && level() instanceof ServerLevel server
                    && (getAir() < HoverboardItem.AIR_CAPACITY || getLife() < HoverboardItem.LIFE_CAPACITY)) {
                int[] got = HexIntegration.sip(server, blockPosition(), player, position().add(0, 0.3, 0),
                        HoverboardItem.AIR_CAPACITY - getAir(), HoverboardItem.LIFE_CAPACITY - getLife(), 8);
                if (got[0] + got[1] > 0) {
                    setFuel(getAir() + got[0], getLife() + got[1]);
                }
            }
        }

        // Flamethrower: scorch creatures in the wake (never the ground)
        int flame = rune(HexIntegration.FLAMETHROWER);
        if (flame > 0 && tickCount % 5 == 0 && Math.hypot(dx, dz) > 0.1 && level() instanceof ServerLevel sl) {
            double reach = HexIntegration.flameReach(flame);
            float yaw = getYRot() * Mth.DEG_TO_RAD;
            double fx = -Mth.sin(yaw), fz = Mth.cos(yaw);
            Vec3 mid = position().add(-fx * (1.0 + reach / 2), 0.3, -fz * (1.0 + reach / 2));
            AABB box = new AABB(mid, mid).inflate(Math.abs(fx) * reach / 2 + 0.8, 0.8, Math.abs(fz) * reach / 2 + 0.8);
            for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, box, t -> t != rider && t.isAlive())) {
                victim.igniteForTicks(HexIntegration.burnTicks(flame));
            }
            sl.sendParticles(ParticleTypes.FLAME, mid.x, mid.y, mid.z, 6, reach / 3, 0.1, reach / 3, 0.02);
        }

        if (tickCount % 20 == 0 && rider instanceof ServerPlayer sp) {
            sp.displayClientMessage(Component.translatable("hud.firelight_hoverboard.fuel",
                    Component.literal(getAir() + "/" + HoverboardItem.AIR_CAPACITY).withColor(HoverboardItem.AIR_COLOR),
                    Component.literal(getLife() + "/" + HoverboardItem.LIFE_CAPACITY).withColor(HoverboardItem.LIFE_COLOR)), true);
        }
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
