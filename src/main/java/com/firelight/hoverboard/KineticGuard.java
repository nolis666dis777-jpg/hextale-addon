package com.firelight.hoverboard;

import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Crashing into blocks never hurts a rider. "Kinetic energy" is the game's wall-impact damage; it is cancelled
 * while riding a hoverboard and for three seconds after getting off, so a crash that throws you off is safe too.
 */
@EventBusSubscriber(modid = FirelightHoverboard.MODID)
public class KineticGuard {
    public static final String SAFE_UNTIL = "firelight_safe_until";

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypes.FLY_INTO_WALL)) {
            return;
        }
        LivingEntity victim = event.getEntity();
        if (victim.getVehicle() instanceof HoverboardEntity
                || victim.getPersistentData().getLong(SAFE_UNTIL) > victim.level().getGameTime()) {
            event.setCanceled(true);
        }
    }
}
