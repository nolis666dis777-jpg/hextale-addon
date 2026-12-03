package com.firelight.hoverboard;

import com.firelight.hoverboard.hex.HexIntegration;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * The hoverboard. Air essence gives it lift, life essence gives it thrust. Right-click a HexTale Essence Jar
 * with it to fill the tanks; right-click anywhere else to put it down.
 */
public class HoverboardItem extends Item {
    public static final int AIR_CAPACITY = 200;
    public static final int LIFE_CAPACITY = 100;
    public static final int AIR_COLOR = 0xCFE9F2;  // HexTale's air
    public static final int LIFE_COLOR = 0x8FE07A; // HexTale's life
    /** mB drawn from a jar per click. */
    private static final int GULP = 64;
    /** mB drawn from a jar at a time while sneaking beside it, and how often (ticks). */
    private static final int SIP_MB = 8;
    private static final int SIP_TICKS = 10;

    public HoverboardItem(Properties props) {
        super(props);
    }

    public static int air(ItemStack stack) {
        return stack.getOrDefault(FirelightHoverboard.AIR.get(), 0);
    }

    public static int life(ItemStack stack) {
        return stack.getOrDefault(FirelightHoverboard.LIFE.get(), 0);
    }

    public static void setFuel(ItemStack stack, int air, int life) {
        air = Mth.clamp(air, 0, AIR_CAPACITY);
        life = Mth.clamp(life, 0, LIFE_CAPACITY);
        if (air == 0) stack.remove(FirelightHoverboard.AIR.get()); else stack.set(FirelightHoverboard.AIR.get(), air);
        if (life == 0) stack.remove(FirelightHoverboard.LIFE.get()); else stack.set(FirelightHoverboard.LIFE.get(), life);
    }

    /** A board with full tanks (the creative tab). */
    public static ItemStack full() {
        ItemStack stack = new ItemStack(FirelightHoverboard.HOVERBOARD_ITEM.get());
        setFuel(stack, AIR_CAPACITY, LIFE_CAPACITY);
        return stack;
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        ItemStack stack = ctx.getItemInHand();
        Player player = ctx.getPlayer();

        // Click on an Essence Jar: fill the tanks.
        if (HexIntegration.isJar(level, ctx.getClickedPos())) {
            if (level instanceof ServerLevel server && player != null) {
                int[] got = HexIntegration.drawFromJar(server, ctx.getClickedPos(), player, player.position().add(0, 1.1, 0),
                        AIR_CAPACITY - air(stack), LIFE_CAPACITY - life(stack), GULP);
                if (got[0] + got[1] > 0) {
                    setFuel(stack, air(stack) + got[0], life(stack) + got[1]);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        // Anywhere else: put the board down, tanks and all.
        if (!level.isClientSide) {
            Vec3 pos = Vec3.atBottomCenterOf(ctx.getClickedPos().relative(ctx.getClickedFace()));
            HoverboardEntity board = FirelightHoverboard.HOVERBOARD.get().create(level);
            if (board != null) {
                board.moveTo(pos.x, pos.y, pos.z, ctx.getRotation(), 0.0f);
                board.setFuel(air(stack), life(stack));
                board.setRunes(HexIntegration.encodeRunes(stack));
                level.addFreshEntity(board);
                if (player == null || !player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Sneaking on the ground with the board in hand, near jars: it sips air and life out of the nearest one. */
    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity holder, int slot, boolean selected) {
        if (level instanceof ServerLevel server && holder instanceof Player player
                && player.isShiftKeyDown() && player.onGround() && player.tickCount % SIP_TICKS == 0
                && (selected || player.getOffhandItem() == stack)
                && (air(stack) < AIR_CAPACITY || life(stack) < LIFE_CAPACITY)) {
            int[] got = HexIntegration.sip(server, player.blockPosition(), player, player.position().add(0, 1.1, 0),
                    AIR_CAPACITY - air(stack), LIFE_CAPACITY - life(stack), SIP_MB);
            if (got[0] + got[1] > 0) {
                setFuel(stack, air(stack) + got[0], life(stack) + got[1]);
            }
        }
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return air(stack) < AIR_CAPACITY || life(stack) < LIFE_CAPACITY;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        float total = (air(stack) + life(stack)) / (float) (AIR_CAPACITY + LIFE_CAPACITY);
        return Math.round(13.0f * total);
    }

    @Override
    public int getBarColor(ItemStack stack) {
        // Show whichever tank is lower.
        float a = air(stack) / (float) AIR_CAPACITY, l = life(stack) / (float) LIFE_CAPACITY;
        return a <= l ? AIR_COLOR : LIFE_COLOR;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.firelight_hoverboard.hoverboard.air", air(stack), AIR_CAPACITY).withColor(AIR_COLOR));
        lines.add(Component.translatable("item.firelight_hoverboard.hoverboard.life", life(stack), LIFE_CAPACITY).withColor(LIFE_COLOR));
        lines.add(HexIntegration.slotsLine(stack));
        lines.add(Component.translatable("item.firelight_hoverboard.hoverboard.hint").withStyle(net.minecraft.ChatFormatting.GRAY));
    }
}
