package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.mojang.brigadier.arguments.FloatArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterClientCommandsEvent;

import java.util.List;

/**
 * /zapperpose set first ry 95        sets one number
 * /zapperpose add third z -2         nudges one number
 * /zapperpose show                   prints all the numbers (send these to bake them in)
 * /zapperpose reset                  back to the defaults
 * views: first, third      fields: rx ry rz (degrees), x y z (sixteenths of a block), s (scale)
 */
@EventBusSubscriber(modid = FirelightHoverboard.MODID, value = Dist.CLIENT)
public class ZapperPoseCommand {
    @SubscribeEvent
    public static void register(RegisterClientCommandsEvent event) {
        var views = List.of("first", "third");
        var fields = List.of(ZapperPose.FIELDS);
        event.getDispatcher().register(Commands.literal("zapperpose")
                .then(Commands.literal("show").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(ZapperPose.describe("first", ZapperPose.FIRST)), false);
                    ctx.getSource().sendSuccess(() -> Component.literal(ZapperPose.describe("third", ZapperPose.THIRD)), false);
                    return 1;
                }))
                .then(Commands.literal("reset").executes(ctx -> {
                    ZapperPose.reset();
                    ctx.getSource().sendSuccess(() -> Component.literal("Zapper pose reset"), false);
                    return 1;
                }))
                .then(Commands.literal("set").then(Commands.argument("view", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(views, b))
                        .then(Commands.argument("field", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(fields, b))
                                .then(Commands.argument("value", FloatArgumentType.floatArg()).executes(ctx -> change(ctx, false))))))
                .then(Commands.literal("add").then(Commands.argument("view", com.mojang.brigadier.arguments.StringArgumentType.word())
                        .suggests((c, b) -> SharedSuggestionProvider.suggest(views, b))
                        .then(Commands.argument("field", com.mojang.brigadier.arguments.StringArgumentType.word())
                                .suggests((c, b) -> SharedSuggestionProvider.suggest(fields, b))
                                .then(Commands.argument("value", FloatArgumentType.floatArg()).executes(ctx -> change(ctx, true)))))));
    }

    private static int change(com.mojang.brigadier.context.CommandContext<net.minecraft.commands.CommandSourceStack> ctx, boolean add) {
        String view = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "view");
        String field = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "field");
        float value = FloatArgumentType.getFloat(ctx, "value");
        float[] pose = view.equals("first") ? ZapperPose.FIRST : view.equals("third") ? ZapperPose.THIRD : null;
        int index = List.of(ZapperPose.FIELDS).indexOf(field);
        if (pose == null || index < 0) {
            ctx.getSource().sendFailure(Component.literal("view is first or third; field is rx ry rz x y z s"));
            return 0;
        }
        pose[index] = add ? pose[index] + value : value;
        ctx.getSource().sendSuccess(() -> Component.literal(ZapperPose.describe(view, pose)), false);
        return 1;
    }
}
