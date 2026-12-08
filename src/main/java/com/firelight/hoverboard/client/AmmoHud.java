package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.ZapperItem;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * The bullet counter: a bullet icon, the shots loaded in big numbers, the capacity after it, and the spare cells in
 * your inventory in small numbers below. Shows in the bottom right while you hold a zapper.
 */
public class AmmoHud implements LayeredDraw.Layer {
    public static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath(FirelightHoverboard.MODID, "ammo_counter");
    private static final ResourceLocation ICON = ResourceLocation.fromNamespaceAndPath(
            FirelightHoverboard.MODID, "textures/gui/zapper_bullet.png");

    private static final int MARGIN_RIGHT = 16;   // pixels from the right edge
    private static final int MARGIN_BOTTOM = 46;  // pixels from the bottom edge

    @Override
    public void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) {
            return;
        }
        ItemStack gun = mc.player.getMainHandItem();
        if (!(gun.getItem() instanceof ZapperItem)) {
            gun = mc.player.getOffhandItem();
            if (!(gun.getItem() instanceof ZapperItem)) {
                return;
            }
        }
        int loaded = ZapperItem.ammo(gun);
        int reserve = 0;
        for (ItemStack s : mc.player.getInventory().items) {
            if (s.is(FirelightHoverboard.ZAPPER_CELL.get())) reserve += s.getCount();
        }
        for (ItemStack s : mc.player.getInventory().offhand) {
            if (s.is(FirelightHoverboard.ZAPPER_CELL.get())) reserve += s.getCount();
        }

        Font font = mc.font;
        String big = String.valueOf(loaded);
        String cap = "/" + ZapperItem.CAPACITY;
        String spare = String.valueOf(reserve);
        int bigWidth = font.width(big) * 2;
        int totalWidth = 13 + bigWidth + 1 + font.width(cap);
        int x = g.guiWidth() - totalWidth - MARGIN_RIGHT;
        int y = g.guiHeight() - MARGIN_BOTTOM;

        RenderSystem.enableBlend();
        g.blit(ICON, x, y + 4, 0, 0, 9, 9, 9, 9);
        RenderSystem.disableBlend();

        int tx = x + 13;
        g.pose().pushPose();
        g.pose().translate(tx, y, 0);
        g.pose().scale(2.0f, 2.0f, 1.0f);
        g.drawString(font, big, 0, 0, loaded == 0 ? 0xFFFF5555 : 0xFFFFFFFF, true);
        g.pose().popPose();
        g.drawString(font, cap, tx + bigWidth + 1, y + 7, 0xFFDDDDDD, true);
        g.drawString(font, spare, tx + bigWidth + 1 + font.width(cap) - font.width(spare), y + 17,
                reserve == 0 ? 0xFFFF7777 : 0xFFA0A8B0, true);
    }
}
