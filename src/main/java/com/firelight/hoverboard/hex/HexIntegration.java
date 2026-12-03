package com.firelight.hoverboard.hex;

import com.pockyl.hextale.block.EssenceTankBlockEntity;
import com.pockyl.hextale.essence.EssenceMix;
import com.pockyl.hextale.essence.JarReach;
import com.pockyl.hextale.registry.ModParticles;
import com.pockyl.hextale.registry.ModSounds;
import com.pockyl.hextale.rune.Essence;
import com.pockyl.hextale.runework.HolderRune;
import com.pockyl.hextale.runework.PickaxeRunes;
import com.pockyl.hextale.runework.RuneHolder;
import com.pockyl.hextale.runework.SkypackRune;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Everything that touches HexTale's code lives here, so a HexTale update only ever needs changes in this one file
 * (and the one-line rune mixin). Written against HexTale 1.10.1 (1.21.1).
 *
 * The board is a rune holder exactly like the Hextech Skypack: it takes the Skypack's runes at the Hextech Altar.
 */
public final class HexIntegration {
    // The runes as bit positions in the board's synced rune word. Same order as HexTale's SkypackRune enum.
    public static final int MOTOR = 0, BELLOWS = 1, DAM = 2, BREATH = 3, FIREPROOFING = 4, FLAMETHROWER = 5;

    private static final int AIR_COLOR = 0xCFE9F2, LIFE_COLOR = 0x8FE07A;

    private HexIntegration() {}

    // ---------------------------------------------------------------- jars

    /** Whether there is an Essence Jar at this block (a Big Essence Jar counts too). */
    public static boolean isJar(Level level, BlockPos pos) {
        return EssenceTankBlockEntity.at(level, pos) != null;
    }

    /**
     * Takes up to {@code most} mB each of air and life (no more than wanted) from the jar at {@code pos}, with motes
     * flowing to {@code to}. Returns {air, life}.
     */
    public static int[] drawFromJar(ServerLevel level, BlockPos pos, Player player, Vec3 to,
                                    int wantAir, int wantLife, int most) {
        EssenceTankBlockEntity jar = EssenceTankBlockEntity.at(level, pos);
        if (jar == null || !mayDrink(level, jar, player)) {
            return new int[2];
        }
        return draw(level, jar, to, wantAir, wantLife, most);
    }

    /** Takes from the nearest jar within reach of {@code near} that has any air or life. Returns {air, life}. */
    public static int[] sip(ServerLevel level, BlockPos near, Player player, Vec3 to,
                            int wantAir, int wantLife, int most) {
        for (EssenceTankBlockEntity jar : JarReach.around(level, near)) {
            if (!mayDrink(level, jar, player)) {
                continue;
            }
            int[] got = draw(level, jar, to, wantAir, wantLife, most);
            if (got[0] + got[1] > 0) {
                return got;
            }
        }
        return new int[2];
    }

    private static int[] draw(ServerLevel level, EssenceTankBlockEntity jar, Vec3 to,
                              int wantAir, int wantLife, int most) {
        EssenceMix contents = jar.tank().contents();
        int air = Math.max(0, Math.min(Math.min(most, wantAir), contents.get(Essence.AIR)));
        int life = Math.max(0, Math.min(Math.min(most, wantLife), contents.get(Essence.LIFE)));
        if (air + life <= 0) {
            return new int[2];
        }
        if (!jar.isCreative()) {
            if (air > 0) jar.tank().remove(EssenceMix.pure(Essence.AIR, air));
            if (life > 0) jar.tank().remove(EssenceMix.pure(Essence.LIFE, life));
            jar.setChanged();
        }
        // Motes flow out of the jar's lid into the board.
        Vec3 mouth = JarReach.mouth(jar.getBlockPos());
        Vec3 offset = mouth.subtract(to);
        for (int i = 0; i < 6; i++) {
            if (air > 0 && i % 2 == 0) {
                level.sendParticles(ModParticles.flow(AIR_COLOR), to.x, to.y, to.z, 0, offset.x, offset.y, offset.z, 1);
            }
            if (life > 0 && i % 2 == 1) {
                level.sendParticles(ModParticles.flow(LIFE_COLOR), to.x, to.y, to.z, 0, offset.x, offset.y, offset.z, 1);
            }
        }
        level.playSound(null, mouth.x, mouth.y, mouth.z, ModSounds.ESSENCE_DRAW.get(), SoundSource.BLOCKS, 0.35F, 1.3F);
        return new int[]{air, life};
    }

    /** Own jars and jars nobody is known to have placed always; another player's only where the player may break it. */
    private static boolean mayDrink(ServerLevel level, EssenceTankBlockEntity jar, Player player) {
        java.util.UUID placer = com.pockyl.hextale.world.WorldEdits.placer(jar);
        return placer == null || placer.equals(player.getUUID())
                || com.pockyl.hextale.world.WorldEdits.mayBreak(level, jar.getBlockPos(), player);
    }

    // ---------------------------------------------------------------- runes

    /** The board's runes as NBT (null when it has none), to carry between the item and the placed board. */
    public static Tag encodeRunes(ItemStack stack) {
        PickaxeRunes runes = RuneHolder.SKYPACK.runes(stack);
        return runes.isEmpty() ? null : PickaxeRunes.CODEC.encodeStart(NbtOps.INSTANCE, runes).result().orElse(null);
    }

    /** Puts runes saved by {@link #encodeRunes} back onto an item. */
    public static void applyRunes(ItemStack stack, Tag saved) {
        if (saved != null) {
            RuneHolder.SKYPACK.set(stack, decode(saved));
        }
    }

    private static PickaxeRunes decode(Tag saved) {
        return PickaxeRunes.CODEC.parse(NbtOps.INSTANCE, saved).result().orElse(PickaxeRunes.EMPTY);
    }

    /** Packs each rune's strength (0-4) into 4 bits, in the order of the constants above. */
    public static int pack(Tag saved) {
        PickaxeRunes runes = decode(saved);
        int packed = 0;
        for (SkypackRune rune : SkypackRune.values()) {
            packed |= (Math.min(15, runes.strength(rune.rune())) & 15) << (4 * rune.ordinal());
        }
        return packed;
    }

    /** Motor: top speed, as a multiple of the speed without the rune. */
    public static double motorScale(int strength) {
        return SkypackRune.thrust(strength) / SkypackRune.thrust(0);
    }

    /** Bellows: how much harder the board pulls away from a stop. */
    public static double kickScale(int strength) {
        return SkypackRune.kick(strength) / SkypackRune.kick(0);
    }

    /** Dam: the chance that a burst of thrust costs no air. */
    public static float thrift(int strength) {
        return HolderRune.at(SkypackRune.THRIFT, strength);
    }

    /** Breath: the share of fall damage taken away. */
    public static float cushion(int strength) {
        return strength <= 0 ? 0.0F : HolderRune.at(SkypackRune.CUSHION, strength);
    }

    /** Fireproofing: ticks of Fire Resistance kept up while riding. */
    public static int fireTicks(int strength) {
        return HolderRune.at(SkypackRune.FIRE_TICKS, strength);
    }

    /** Flamethrower: how far behind the board the flames reach, in blocks. */
    public static int flameReach(int strength) {
        return HolderRune.at(SkypackRune.FLAME_REACH, strength);
    }

    /** Flamethrower: ticks a creature caught in the flames burns. */
    public static int burnTicks(int strength) {
        return HolderRune.at(SkypackRune.BURN_TICKS, strength);
    }

    /** "Runes: n/3" as the Skypack shows it in its tooltip. */
    public static Component slotsLine(ItemStack stack) {
        return Component.translatable("item.hextale.hextech_pickaxe.slots",
                RuneHolder.SKYPACK.runes(stack).count(), SkypackRune.SLOTS).withStyle(ChatFormatting.DARK_GRAY);
    }
}
