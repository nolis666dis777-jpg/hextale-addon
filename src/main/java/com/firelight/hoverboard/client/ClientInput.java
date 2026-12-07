package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import com.firelight.hoverboard.ReloadPayload;
import com.firelight.hoverboard.ZapperItem;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Reads the keys: reload for the zapper, and rise / descend / sprint-boost while riding a hoverboard. */
@EventBusSubscriber(modid = FirelightHoverboard.MODID, value = Dist.CLIENT)
public class ClientInput {
    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }

        while (ClientSetup.RELOAD.consumeClick()) {
            if (mc.player.getMainHandItem().getItem() instanceof ZapperItem
                    || mc.player.getOffhandItem().getItem() instanceof ZapperItem) {
                PacketDistributor.sendToServer(new ReloadPayload());
            }
        }

        if (mc.player.getVehicle() instanceof HoverboardEntity board) {
            float v = 0.0f;
            if (mc.options.keyJump.isDown()) v += 1.0f;   // Space: rise
            if (ClientSetup.DESCEND.isDown()) v -= 1.0f;  // C (rebindable): descend
            board.verticalInput = v;
            board.boostInput = mc.options.keySprint.isDown(); // sprint (Ctrl by default): boost
        }
    }
}
