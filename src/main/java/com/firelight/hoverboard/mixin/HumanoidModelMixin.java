package com.firelight.hoverboard.mixin;

import com.firelight.hoverboard.HoverboardEntity;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Poses riders in a surf stance after vanilla has posed the model. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void firelight$surfPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                    float ageInTicks, float netHeadYaw, float headPitch,
                                    CallbackInfo ci) {
        if (!(entity.getVehicle() instanceof HoverboardEntity)) return;

        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        // Wide crouched surf stance. The model has no knees, so the legs spread outward
        // and the whole body drops to keep the feet on the board.
        float spread = 0.65f;
        float drop = 12.0f * (1.0f - Mth.cos(spread));
        m.head.y += drop;
        m.body.y += drop;
        m.rightArm.y += drop;
        m.leftArm.y += drop;
        m.rightLeg.y += drop;
        m.leftLeg.y += drop;
        m.hat.copyFrom(m.head); // vanilla already copied the head before we moved it

        // If a limb swings the wrong way, flip its sign.
        m.rightLeg.xRot = -0.2f; m.rightLeg.zRot = spread;
        m.leftLeg.xRot  =  0.2f; m.leftLeg.zRot  = -spread;
        m.rightArm.xRot = -0.25f; m.rightArm.zRot = 0.8f;
        m.leftArm.xRot  = -0.10f; m.leftArm.zRot  = -0.55f;
    }
}
