package com.firelight.hoverboard.client;

import com.firelight.hoverboard.FirelightHoverboard;
import com.firelight.hoverboard.HoverboardEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;

public class HoverboardRenderer extends EntityRenderer<HoverboardEntity> {
    public static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            FirelightHoverboard.MODID, "textures/entity/hoverboard.png");

    private final HoverboardModel model;

    public HoverboardRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.model = new HoverboardModel(ctx.bakeLayer(HoverboardModel.LAYER));
        this.shadowRadius = 0.5f;
    }

    @Override
    public void render(HoverboardEntity entity, float entityYaw, float partialTick,
                       PoseStack pose, MultiBufferSource buffers, int light) {
        renderTrail(entity, partialTick, pose, buffers);

        pose.pushPose();
        pose.translate(0.0, 0.25, 0.0); // model origin = top of the deck
        pose.mulPose(Axis.YP.rotationDegrees(180.0f - entityYaw));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partialTick, entity.bankPrev, entity.bank)));
        pose.mulPose(Axis.XP.rotationDegrees(Mth.lerp(partialTick, entity.pitchPrev, entity.pitch)));
        pose.scale(-1.0f, -1.0f, 1.0f);
        model.setupAnim(entity, 0f, 0f, entity.tickCount + partialTick, 0f, 0f);
        VertexConsumer vc = buffers.getBuffer(model.renderType(TEXTURE));
        model.renderToBuffer(pose, vc, light, OverlayTexture.NO_OVERLAY, -1);
        pose.popPose();
        super.render(entity, entityYaw, partialTick, pose, buffers, light);
    }

    /**
     * The light trail: a glowing ribbon from the tail of the board back along where it has been, thick at the board
     * and fading to nothing. Two ribbons (one flat, one upright) so it reads from any angle, each with a wide soft
     * green glow and a thin bright core.
     */
    private void renderTrail(HoverboardEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers) {
        if (entity.trail.isEmpty()) {
            return;
        }
        Vec3 origin = entity.getPosition(partialTick);
        float yaw = Mth.lerp(partialTick, entity.yRotO, entity.getYRot()) * Mth.DEG_TO_RAD;
        Vec3 head = origin.add(Mth.sin(yaw) * 1.2, 0.2, -Mth.cos(yaw) * 1.2); // the tail of the board

        List<Vec3> points = new ArrayList<>(entity.trail.size() + 1);
        points.add(head);
        points.addAll(entity.trail);

        double speedScale = 0.7 + Math.min(1.4, entity.visualSpeed);
        VertexConsumer vc = buffers.getBuffer(RenderType.lightning());
        Matrix4f m = pose.last().pose();
        int n = points.size();
        for (int i = 0; i < n - 1; i++) {
            Vec3 a = points.get(i).subtract(origin);
            Vec3 b = points.get(i + 1).subtract(origin);
            float fa = 1.0f - i / (float) n;       // 1 at the board, 0 at the far end
            float fb = 1.0f - (i + 1) / (float) n;

            Vec3 dir = b.subtract(a);
            double flat = Math.hypot(dir.x, dir.z);
            Vec3 side = flat > 1.0E-4 ? new Vec3(-dir.z / flat, 0, dir.x / flat) : new Vec3(1, 0, 0);
            Vec3 up = new Vec3(0, 1, 0);

            for (Vec3 plane : new Vec3[]{side, up}) {
                ribbon(vc, m, a, b, plane, 0.20 * speedScale * fa, 0.20 * speedScale * fb, 60, 255, 90, 70 * fa, 70 * fb);   // soft glow
                ribbon(vc, m, a, b, plane, 0.06 * speedScale * fa, 0.06 * speedScale * fb, 225, 255, 225, 235 * fa, 235 * fb); // bright core
            }
        }
    }

    /** One quad from a to b, {@code wa} / {@code wb} wide either side of the line, drawn from both sides. */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 a, Vec3 b, Vec3 side,
                               double wa, double wb, int r, int g, int bl, double alphaA, double alphaB) {
        float ax1 = (float) (a.x + side.x * wa), ay1 = (float) (a.y + side.y * wa), az1 = (float) (a.z + side.z * wa);
        float ax2 = (float) (a.x - side.x * wa), ay2 = (float) (a.y - side.y * wa), az2 = (float) (a.z - side.z * wa);
        float bx1 = (float) (b.x + side.x * wb), by1 = (float) (b.y + side.y * wb), bz1 = (float) (b.z + side.z * wb);
        float bx2 = (float) (b.x - side.x * wb), by2 = (float) (b.y - side.y * wb), bz2 = (float) (b.z - side.z * wb);
        int aa = Mth.clamp((int) alphaA, 0, 255), ab = Mth.clamp((int) alphaB, 0, 255);

        // front
        vc.addVertex(m, ax1, ay1, az1).setColor(r, g, bl, aa);
        vc.addVertex(m, ax2, ay2, az2).setColor(r, g, bl, aa);
        vc.addVertex(m, bx2, by2, bz2).setColor(r, g, bl, ab);
        vc.addVertex(m, bx1, by1, bz1).setColor(r, g, bl, ab);
        // back (reverse winding, so it shows from the other side)
        vc.addVertex(m, bx1, by1, bz1).setColor(r, g, bl, ab);
        vc.addVertex(m, bx2, by2, bz2).setColor(r, g, bl, ab);
        vc.addVertex(m, ax2, ay2, az2).setColor(r, g, bl, aa);
        vc.addVertex(m, ax1, ay1, az1).setColor(r, g, bl, aa);
    }

    @Override
    public ResourceLocation getTextureLocation(HoverboardEntity entity) {
        return TEXTURE;
    }
}
