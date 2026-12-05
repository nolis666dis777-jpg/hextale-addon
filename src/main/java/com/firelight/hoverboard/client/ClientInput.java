package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Reads the rise/descend and sprint (boost) keys while the local player is riding a hoverboard. */
@EventBusSubscriber(modid = FirelightHoverboard.MODID, value = Dist.CLIENT)
public class ClientInput {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof HoverboardEntity board) {
            float v = 0.0f;
            if (mc.options.keyJump.isDown()) v += 1.0f;   // Space: rise
            if (ClientSetup.DESCEND.isDown()) v -= 1.0f;  // C (rebindable): descend
            board.verticalInput = v;
            board.boostInput = mc.options.keySprint.isDown(); // sprint (Ctrl by default): boost

            // Boost meter on the action bar whenever it isn't full
            if (mc.player.tickCount % 4 == 0 && (board.boostEnergy < 99.5f || board.boosting)) {
                int filled = Math.max(0, Math.min(10, Math.round(board.boostEnergy / 10.0f)));
                mc.gui.setOverlayMessage(Component.literal("Boost " + "\u2588".repeat(filled) + "\u2591".repeat(10 - filled))
                        .withColor(board.boosting ? 0xFFFFFF : 0x8FE07A), false);
            }
        }
    }
}
