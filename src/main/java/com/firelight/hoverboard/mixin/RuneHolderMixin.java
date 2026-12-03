package com.firelight.hoverboard.mixin;

import com.firelight.hoverboard.HoverboardItem;
import com.pockyl.hextale.runework.RuneHolder;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HexTale decides what takes runes in one place, {@code RuneHolder.of(stack)}. The hoverboard answers it the same
 * way the Hextech Skypack does, so the Hextech Altar burns the Skypack's runes into it (3 slots).
 */
@Mixin(RuneHolder.class)
public abstract class RuneHolderMixin {
    @Inject(method = "of(Lnet/minecraft/world/item/ItemStack;)Lcom/pockyl/hextale/runework/RuneHolder;",
            at = @At("HEAD"), cancellable = true)
    private static void firelight$boardTakesRunes(ItemStack stack, CallbackInfoReturnable<RuneHolder> cir) {
        if (stack.getItem() instanceof HoverboardItem) {
            cir.setReturnValue(RuneHolder.SKYPACK);
        }
    }
}
