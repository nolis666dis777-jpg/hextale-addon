package com.firelight.hoverboard.client;

import com.firelight.hoverboard.HoverboardEntity;
import com.firelight.hoverboard.ZapperBolt;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * Draws the bolt as a tracer: a bright line of light streaking out behind it, white-hot in the middle with a pink
 * glow, thick at the bolt and fading to nothing. Two planes at right angles so it reads from any direction.
 */
public class ZapperBoltRenderer extends EntityRenderer<ZapperBolt> {
    public ZapperBoltRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(ZapperBolt bolt, float entityYaw, float partialTick, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        Vec3 velocity = bolt.getDeltaMovement();
        double speed = velocity.length();
        if (speed < 0.05) {
            return;
        }
        Vec3 dir = velocity.scale(1.0 / speed);
        double length = Math.min(3.2, speed * 1.0); // the streak, in blocks
        Vec3 head = Vec3.ZERO;
        Vec3 tail = dir.scale(-length);

        Vec3 reference = Math.abs(dir.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 side = dir.cross(reference).normalize();
        Vec3 vert = dir.cross(side).normalize();

        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        for (Vec3 plane : new Vec3[]{side, vert}) {
            streak(vc, m, head, tail, plane, 0.09, 255, 70, 175, 110);   // soft pink glow
            streak(vc, m, head, tail, plane, 0.035, 255, 235, 250, 255); // white-hot core
        }
    }

    /** A tapered quad from {@code head} (full width, full alpha) to {@code tail} (a point, no alpha), drawn from both sides. */
    private static void streak(VertexConsumer vc, Matrix4f m, Vec3 head, Vec3 tail, Vec3 side,
                               double width, int r, int g, int b, int alpha) {
        float hx1 = (float) (head.x + side.x * width), hy1 = (float) (head.y + side.y * width), hz1 = (float) (head.z + side.z * width);
        float hx2 = (float) (head.x - side.x * width), hy2 = (float) (head.y - side.y * width), hz2 = (float) (head.z - side.z * width);
        float tx = (float) tail.x, ty = (float) tail.y, tz = (float) tail.z;
        int a = Mth.clamp(alpha, 0, 255);
        vc.addVertex(m, hx1, hy1, hz1).setColor(r, g, b, a);
        vc.addVertex(m, hx2, hy2, hz2).setColor(r, g, b, a);
        vc.addVertex(m, tx, ty, tz).setColor(r, g, b, 0);
        vc.addVertex(m, tx, ty, tz).setColor(r, g, b, 0);
        // reverse winding, so it shows from the other side too
        vc.addVertex(m, tx, ty, tz).setColor(r, g, b, 0);
        vc.addVertex(m, tx, ty, tz).setColor(r, g, b, 0);
        vc.addVertex(m, hx2, hy2, hz2).setColor(r, g, b, a);
        vc.addVertex(m, hx1, hy1, hz1).setColor(r, g, b, a);
    }

    @Override
    public ResourceLocation getTextureLocation(ZapperBolt bolt) {
        return HoverboardRenderer.TEXTURE; // unused: the tracer is untextured
    }
}
