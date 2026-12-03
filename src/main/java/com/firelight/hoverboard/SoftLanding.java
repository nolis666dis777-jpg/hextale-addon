package com.firelight.hoverboard;

import com.firelight.hoverboard.hex.HexIntegration;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;

/** The Breath rune: softer landings while riding, and for a few seconds after stepping off. */
@EventBusSubscriber(modid = FirelightHoverboard.MODID)
public class SoftLanding {
    public static final String UNTIL = "firelight_soft_until";
    public static final String AMOUNT = "firelight_soft";

    @SubscribeEvent
    public static void onFall(LivingFallEvent event) {
        LivingEntity living = event.getEntity();
        float cushion = 0.0F;
        if (living.getVehicle() instanceof HoverboardEntity board) {
            cushion = HexIntegration.cushion(board.rune(HexIntegration.BREATH));
        } else if (living.getPersistentData().getLong(UNTIL) > living.level().getGameTime()) {
            cushion = living.getPersistentData().getFloat(AMOUNT);
        }
        if (cushion > 0.0F) {
            event.setDamageMultiplier(event.getDamageMultiplier() * (1.0F - cushion));
        }
    }
}
