package com.firelight.hoverboard;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class HoverboardItem extends Item {
    public HoverboardItem(Properties props) {
        super(props);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!level.isClientSide) {
            Vec3 pos = Vec3.atBottomCenterOf(ctx.getClickedPos().relative(ctx.getClickedFace()));
            HoverboardEntity board = FirelightHoverboard.HOVERBOARD.get().create(level);
            if (board != null) {
                board.moveTo(pos.x, pos.y, pos.z, ctx.getRotation(), 0.0f);
                level.addFreshEntity(board);
                if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) {
                    ctx.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
