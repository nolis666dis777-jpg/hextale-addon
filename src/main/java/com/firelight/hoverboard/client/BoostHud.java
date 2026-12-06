package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * The boost bar: a slim green bar in an orange bracket frame with a status icon at the end. It shows while you ride a
 * hoverboard, bright while boosting, red-orange while the meter is too low to start a boost, and dimmed when full.
 */
public class BoostHud implements LayeredDraw.Layer {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "boost_bar");
    private static final ResourceLocation ICONS = ResourceLocation.fromNamespaceAndPath(
            FirelightHoverboard.MODID, "textures/gui/boost_icons.png");

    // Where it sits: pixels from the left edge and from the bottom of the screen. Change these to move it.
    private static final int MARGIN_LEFT = 16;
    private static final int MARGIN_BOTTOM = 34;
    private static final int BAR_WIDTH = 100;
    private static final int BAR_HEIGHT = 6;
    private static final float START_AT = 15.0f; // the board's minimum meter to start a boost (percent)

    private float shown = 1.0f; // the meter as drawn, eased so it glides instead of jumping

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof HoverboardEntity board)) {
            shown = 1.0f;
            return;
        }
        float target = Mth.clamp(board.boostEnergy / 100.0f, 0.0f, 1.0f);
        shown += (target - shown) * 0.3f;

        boolean boosting = board.boosting;
        boolean locked = !boosting && board.boostEnergy < START_AT;
        boolean idleFull = !boosting && board.boostEnergy >= 99.5f;
        float time = mc.player.tickCount + delta.getGameTimeDeltaPartialTick(true);

        int x = MARGIN_LEFT;
        int y = g.guiHeight() - MARGIN_BOTTOM;
        int fade = idleFull ? 0x66 : 0xFF; // dim when there's nothing going on
        int a = fade << 24;

        // dark backing
        g.fill(x - 2, y - 2, x + BAR_WIDTH + 2, y + BAR_HEIGHT + 2, ((fade * 0x66 / 0xFF) << 24));

        // fill
        int fw = Math.round(BAR_WIDTH * shown);
        if (fw > 0) {
            int top = boosting ? 0xF0FFE0 : locked ? 0xFF8A4A : 0xBBFF44;
            int bottom = boosting ? 0x8FE07A : locked ? 0xA03C1E : 0x46A81F;
            g.fillGradient(x, y, x + fw, y + BAR_HEIGHT, a | top, a | bottom);
            g.fill(x, y, x + fw, y + 1, a | 0xFFFFFF & (boosting ? 0xFFFFFF : 0xDDFFAA)); // bright top highlight
            if (boosting) { // a pulse of white-hot light running through it while boosting
                int pulse = (int) (40 + 40 * Mth.sin(time * 0.9f));
                g.fill(x, y, x + fw, y + BAR_HEIGHT, (pulse << 24) | 0xFFFFFF);
            }
        }

        // orange bracket frame: a line along the top and a thicker one down the left side
        int orange = a | 0xEE8A2B;
        g.fill(x - 3, y - 3, x + Math.round(BAR_WIDTH * 0.9f), y - 2, orange);
        g.fill(x - 3, y - 3, x - 1, y + BAR_HEIGHT + 2, orange);

        // status icon at the end of the bar: ready, boosting, or locked until the meter recovers
        RenderSystem.enableBlend();
        int u = locked ? 18 : boosting ? 9 : 0;
        g.blit(ICONS, x + BAR_WIDTH + 5, y - 2, u, 0, 9, 9, 27, 9);
        RenderSystem.disableBlend();
    }
}
