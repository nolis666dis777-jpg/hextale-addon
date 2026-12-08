package com.firelight.hoverboard.mixin;

import com.firelight.hoverboard.HoverboardEntity;
import com.firelight.hoverboard.ZapperItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Poses riders in a surf stance after vanilla has posed the model. The arms are adjusted on top of
 * vanilla's pose instead of replacing it, so weapon swings, held items, bows and shields still animate.
 */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void firelight$surfPose(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                    float ageInTicks, float netHeadYaw, float headPitch,
                                    CallbackInfo ci) {
        if (!(entity.getVehicle() instanceof HoverboardEntity board)) {
            firelight$aimZapper(entity, (HumanoidModel<?>) (Object) this);
            return;
        }

        HumanoidModel<?> m = (HumanoidModel<?>) (Object) this;
        float speed = (float) Math.min(1.0, board.visualSpeed);

        // --- Legs and body: wide crouch. The model has no knees, so the legs spread outward and the
        // body drops to keep the feet on the board. The stance widens a little with speed.
        float spread = 0.65f + speed * 0.12f;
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

        // --- Arms: layered on top of vanilla, so swings and item poses still show.
        float swing = m.attackTime > 0.0f ? Mth.sin(m.attackTime * Mth.PI) : 0.0f;
        float k = 1.0f - 0.6f * swing;                    // ease the stance off mid-swing
        float sway = Mth.sin(ageInTicks * 0.12f) * 0.05f; // gentle balance sway so it isn't rigid
        firelight$applyArm(m.rightArm, m.rightArmPose, -0.25f, 0.8f + sway, k);
        firelight$applyArm(m.leftArm, m.leftArmPose, -0.10f, -0.55f - sway, k);
    }

    /** Holding a zapper: that arm points straight out where the head looks, like holding up a pistol. */
    private static void firelight$aimZapper(LivingEntity entity, HumanoidModel<?> m) {
        boolean mainIsRight = entity.getMainArm() == HumanoidArm.RIGHT;
        ItemStack main = entity.getMainHandItem();
        ModelPart arm = null;
        boolean right = false;
        if (main.getItem() instanceof ZapperItem) {
            right = mainIsRight;
        } else if (entity.getOffhandItem().getItem() instanceof ZapperItem) {
            right = !mainIsRight;
        } else {
            return;
        }
        arm = right ? m.rightArm : m.leftArm;
        float kick = m.attackTime > 0.0f ? Mth.sin(m.attackTime * Mth.PI) * 0.45f : 0.0f; // the arm jumps on each shot
        arm.xRot = -1.5707964f + m.head.xRot - kick;
        arm.yRot = (right ? -0.1f : 0.1f) + m.head.yRot;
        arm.zRot = 0.0f;
    }

    private static void firelight$applyArm(ModelPart arm, HumanoidModel.ArmPose pose, float x, float z, float k) {
        // Bows, shields, spyglasses etc. keep vanilla's pose untouched.
        if (pose != HumanoidModel.ArmPose.EMPTY && pose != HumanoidModel.ArmPose.ITEM) return;
        float strength = (pose == HumanoidModel.ArmPose.ITEM ? 0.6f : 1.0f) * k;
        arm.xRot += x * strength;
        arm.zRot += z * strength;
    }
}
