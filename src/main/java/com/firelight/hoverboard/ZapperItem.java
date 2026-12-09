package com.firelight.hoverboard;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Jinx's zapper. Hold right-click to fire (one shot every few ticks), with camera recoil and a little blowback;
 * R reloads from Zapper Cells in your inventory. Every shot puffs pink smoke from the muzzle.
 */
public class ZapperItem extends Item {
    public static final int CAPACITY = 6;
    public static final float DAMAGE = 7.0f;
    private static final int FIRE_DELAY = 8;        // ticks between shots while holding fire
    private static final int RELOAD_TICKS = 24;     // cooldown after loading
    private static final float VELOCITY = 3.4f;
    private static final float INACCURACY = 0.8f;
    private static final float RECOIL = 3.0f;       // degrees the camera kicks up per shot
    private static final double BLOWBACK = 0.07;    // push on the shooter
    private static final int USE_TICKS = 72000;

    public ZapperItem(Properties props) {
        super(props);
    }

    public static int ammo(ItemStack stack) {
        return stack.getOrDefault(FirelightHoverboard.AMMO.get(), 0);
    }

    public static void setAmmo(ItemStack stack, int amount) {
        amount = Mth.clamp(amount, 0, CAPACITY);
        if (amount == 0) stack.remove(FirelightHoverboard.AMMO.get()); else stack.set(FirelightHoverboard.AMMO.get(), amount);
    }

    /** A zapper with a full load (for the creative tab). */
    public static ItemStack full() {
        ItemStack stack = new ItemStack(FirelightHoverboard.ZAPPER.get());
        setAmmo(stack, CAPACITY);
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (ammo(stack) <= 0) {
            if (!level.isClientSide) {
                reload(player, stack); // empty: load from the inventory if there are cells
            }
            return InteractionResultHolder.consume(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_TICKS;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.NONE;
    }

    /** Runs every tick while fire is held, on both sides: the server fires, the local client kicks the camera. */
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        int used = USE_TICKS - remaining;
        if (used % FIRE_DELAY != 0 || !(entity instanceof Player player)) {
            return;
        }
        if (ammo(stack) <= 0) {
            if (!level.isClientSide) {
                level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.8f, 1.3f);
                player.stopUsingItem();
            }
            return;
        }
        if (level.isClientSide) {
            if (player.isLocalPlayer()) {
                player.setXRot(player.getXRot() - RECOIL);
                player.setYRot(player.getYRot() + (player.getRandom().nextFloat() - 0.5f) * 1.2f);
            }
            return;
        }
        fire((ServerLevel) level, player, stack);
    }

    private static void fire(ServerLevel level, Player player, ItemStack stack) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() > 1.0E-6 ? side.normalize() : new Vec3(1, 0, 0);
        if (player.getMainArm() == HumanoidArm.LEFT) side = side.scale(-1.0);
        Vec3 muzzle = eye.add(look.scale(0.95)).add(side.scale(0.26)).add(0, -0.18, 0);
        Vec3 aim = eye.add(look.scale(48.0)).subtract(muzzle).normalize(); // so shots land where the crosshair points

        ZapperBolt bolt = new ZapperBolt(level, player);
        bolt.setPos(muzzle.x, muzzle.y, muzzle.z);
        bolt.shoot(aim.x, aim.y, aim.z, VELOCITY, INACCURACY);
        level.addFreshEntity(bolt);

        // muzzle flash: a jet of pink smoke and bright sparks shooting out along the shot, a puff that hangs at the
        // muzzle, and a little blown back toward the shooter
        var rnd = player.getRandom();
        for (int i = 0; i < 7; i++) {
            Vec3 jet = aim.add((rnd.nextDouble() - 0.5) * 0.14, (rnd.nextDouble() - 0.5) * 0.14, (rnd.nextDouble() - 0.5) * 0.14);
            level.sendParticles(ZapperFx.PINK_SMOKE, muzzle.x, muzzle.y, muzzle.z, 0, jet.x, jet.y, jet.z, 0.22);
        }
        for (int i = 0; i < 6; i++) {
            Vec3 jet = aim.add((rnd.nextDouble() - 0.5) * 0.10, (rnd.nextDouble() - 0.5) * 0.10, (rnd.nextDouble() - 0.5) * 0.10);
            level.sendParticles(ParticleTypes.END_ROD, muzzle.x, muzzle.y, muzzle.z, 0, jet.x, jet.y, jet.z, 0.4);
        }
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, muzzle.x, muzzle.y, muzzle.z, 5, 0.06, 0.06, 0.06, 0.3);
        level.sendParticles(ZapperFx.PINK_SMOKE, muzzle.x, muzzle.y, muzzle.z, 5, 0.05, 0.05, 0.05, 0.01);
        level.sendParticles(ZapperFx.TEAL_FLECK, muzzle.x, muzzle.y, muzzle.z, 4, 0.08, 0.08, 0.08, 0.06);

        level.playSound(null, player.getX(), player.getY(), player.getZ(), FirelightHoverboard.ZAPPER_SHOT.get(),
                SoundSource.PLAYERS, 1.0f, 0.95f + player.getRandom().nextFloat() * 0.1f);
        player.swing(player.getUsedItemHand(), true);

        if (!player.getAbilities().instabuild) {
            setAmmo(stack, ammo(stack) - 1);
        }
        player.setDeltaMovement(player.getDeltaMovement().add(look.scale(-BLOWBACK)));
        player.hurtMarked = true;
    }

    /** Loads cells from the inventory (server side). Returns whether anything was loaded. */
    public static boolean reload(Player player, ItemStack gun) {
        int have = ammo(gun);
        int need = CAPACITY - have;
        if (need <= 0) {
            return false;
        }
        int got = 0;
        if (player.getAbilities().instabuild) {
            got = need;
        } else {
            for (List<ItemStack> list : List.of(player.getInventory().items, player.getInventory().offhand)) {
                for (ItemStack s : list) {
                    if (got < need && s.is(FirelightHoverboard.ZAPPER_CELL.get())) {
                        int take = Math.min(s.getCount(), need - got);
                        s.shrink(take);
                        got += take;
                    }
                }
            }
        }
        Level level = player.level();
        if (got <= 0) {
            level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.DISPENSER_FAIL, SoundSource.PLAYERS, 0.8f, 1.3f);
            return false;
        }
        setAmmo(gun, have + got);
        player.stopUsingItem();
        player.getCooldowns().addCooldown(gun.getItem(), RELOAD_TICKS);
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.PLAYERS, 0.9f, 1.6f);
        return true;
    }

    /** Reloads whichever zapper the player is holding (the reload key). */
    public static void reloadHeld(Player player) {
        ItemStack main = player.getMainHandItem();
        ItemStack gun = main.getItem() instanceof ZapperItem ? main : player.getOffhandItem();
        if (gun.getItem() instanceof ZapperItem) {
            reload(player, gun);
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return ammo(stack) < CAPACITY;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.round(13.0f * ammo(stack) / CAPACITY);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return 0xFF59C8;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.firelight_hoverboard.zapper.ammo", ammo(stack), CAPACITY).withColor(0xFF59C8));
        lines.add(Component.translatable("item.firelight_hoverboard.zapper.hint").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
