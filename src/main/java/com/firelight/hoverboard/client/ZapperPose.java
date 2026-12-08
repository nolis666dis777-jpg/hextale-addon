package com.firelight.hoverboard.client;

import net.minecraft.world.item.ItemDisplayContext;

/**
 * Where the zapper sits in the hand, in first and third person. The numbers can be changed live with the
 * /zapperpose command, so the hold can be tuned in game; /zapperpose show prints them.
 * Each view is {rotX, rotY, rotZ (degrees), x, y, z (sixteenths of a block), scale}.
 */
public final class ZapperPose {
    private ZapperPose() {}

    public static final String[] FIELDS = {"rx", "ry", "rz", "x", "y", "z", "s"};

    public static final float[] FIRST = {0f, 95f, -45f, 0f, 3f, -6f, 1.15f};
    public static final float[] THIRD = {0f, 90f, -45f, 0f, 4f, -7f, 1.0f};

    public static void reset() {
        System.arraycopy(new float[]{0f, 95f, -45f, 0f, 3f, -6f, 1.15f}, 0, FIRST, 0, 7);
        System.arraycopy(new float[]{0f, 90f, -45f, 0f, 4f, -7f, 1.0f}, 0, THIRD, 0, 7);
    }

    /** The pose for this way of drawing the item, or null for the inventory, ground and item frames. */
    public static float[] forContext(ItemDisplayContext context) {
        return switch (context) {
            case FIRST_PERSON_LEFT_HAND, FIRST_PERSON_RIGHT_HAND -> FIRST;
            case THIRD_PERSON_LEFT_HAND, THIRD_PERSON_RIGHT_HAND -> THIRD;
            default -> null;
        };
    }

    public static boolean isLeft(ItemDisplayContext context) {
        return context == ItemDisplayContext.FIRST_PERSON_LEFT_HAND || context == ItemDisplayContext.THIRD_PERSON_LEFT_HAND;
    }

    public static String describe(String name, float[] p) {
        return String.format("%s: rx=%.1f ry=%.1f rz=%.1f  x=%.1f y=%.1f z=%.1f  s=%.2f", name, p[0], p[1], p[2], p[3], p[4], p[5], p[6]);
    }
}
