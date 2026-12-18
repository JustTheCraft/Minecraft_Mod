package com.justthecraft.hexcore.client;

import org.joml.Quaternionf;
import org.joml.Vector3f;

import com.justthecraft.hexcore.HexcoreVisuals;
import com.justthecraft.hexcore.farming.HexcoreActivity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import org.jspecify.annotations.Nullable;

/**
 * Floating d20-like Hexcore: regular icosahedron with a unique rune glyph on each face.
 * Shared by Farming and Storage. Procedural stand-in until art reference arrives.
 */
@OnlyIn(Dist.CLIENT)
public class HexcoreBlockEntityRenderer<T extends BlockEntity & HexcoreVisuals>
        implements BlockEntityRenderer<T, HexcoreRenderState> {
    private static final Identifier CORE_TEX = Identifier.withDefaultNamespace("textures/block/obsidian.png");
    private static final Identifier RUNE_TEX = Identifier.withDefaultNamespace("textures/misc/enchanted_glint_entity.png");
    private static final Identifier SHELL_TEX = Identifier.withDefaultNamespace("textures/block/amethyst_block.png");
    private static final Identifier GLOW_TEX = Identifier.withDefaultNamespace("textures/block/crying_obsidian.png");

    private static final RenderType CORE_TYPE = RenderTypes.entitySolid(CORE_TEX);
    private static final RenderType SHELL_TYPE = RenderTypes.entityTranslucent(SHELL_TEX);
    private static final RenderType RUNE_TYPE = RenderTypes.entityTranslucentEmissive(RUNE_TEX);
    private static final RenderType GLOW_TYPE = RenderTypes.entityTranslucentEmissive(GLOW_TEX);

    /** Golden-ratio icosahedron vertices (unit-ish, then scaled). */
    private static final float PHI = 1.6180339887f;
    private static final Vector3f[] ICO_VERTS = buildIcoVerts();
    private static final int[][] ICO_FACES = {
            {0, 11, 5}, {0, 5, 1}, {0, 1, 7}, {0, 7, 10}, {0, 10, 11},
            {1, 5, 9}, {5, 11, 4}, {11, 10, 2}, {10, 7, 6}, {7, 1, 8},
            {3, 9, 4}, {3, 4, 2}, {3, 2, 6}, {3, 6, 8}, {3, 8, 9},
            {4, 9, 5}, {2, 4, 11}, {6, 2, 10}, {8, 6, 7}, {9, 8, 1}
    };

    /** Per-face rune styles (0–7) so each of the 20 faces reads uniquely. */
    private static final int[] FACE_RUNES = {
            0, 1, 2, 3, 4, 5, 6, 7, 0, 2,
            1, 3, 5, 7, 4, 6, 2, 0, 5, 1
    };

    public HexcoreBlockEntityRenderer(BlockEntityRendererProvider.Context context) {}

    private static Vector3f[] buildIcoVerts() {
        Vector3f[] v = new Vector3f[] {
                new Vector3f(-1, PHI, 0), new Vector3f(1, PHI, 0), new Vector3f(-1, -PHI, 0), new Vector3f(1, -PHI, 0),
                new Vector3f(0, -1, PHI), new Vector3f(0, 1, PHI), new Vector3f(0, -1, -PHI), new Vector3f(0, 1, -PHI),
                new Vector3f(PHI, 0, -1), new Vector3f(PHI, 0, 1), new Vector3f(-PHI, 0, -1), new Vector3f(-PHI, 0, 1)
        };
        for (Vector3f p : v) {
            p.normalize();
        }
        return v;
    }

    @Override
    public HexcoreRenderState createRenderState() {
        return new HexcoreRenderState();
    }

    @Override
    public void extractRenderState(
            T blockEntity,
            HexcoreRenderState state,
            float partialTicks,
            Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress
    ) {
        BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, cameraPosition, breakProgress);
        long time = blockEntity.getLevel() != null ? blockEntity.getLevel().getGameTime() : 0L;
        state.animTime = time + partialTicks;
        HexcoreActivity activity = blockEntity.activity();
        state.animSpeed = switch (activity) {
            case IDLE -> 1.0f;
            case TILLING, WORKING -> 2.1f;
            case TRANSFERRING -> 2.6f;
        };
        state.tintR = blockEntity.tintR();
        state.tintG = blockEntity.tintG();
        state.tintB = blockEntity.tintB();
        state.glowing = blockEntity.glowing();
        state.transferring = activity == HexcoreActivity.TRANSFERRING;
    }

    @Override
    public void submit(HexcoreRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        float bob = Mth.sin(state.animTime * 0.07f * state.animSpeed) * 0.03f;
        float spin = state.animTime * 0.032f * state.animSpeed;
        float scale = 0.58f;
        float brightness = state.glowing ? 1.05f : 0.8f;
        if (state.transferring || state.animSpeed > 1.5f) {
            brightness = 1.18f;
        }

        poseStack.pushPose();
        poseStack.translate(0.5f, 0.58f + bob, 0.5f);
        poseStack.scale(scale, scale, scale);

        // Soft ambient halo when on
        if (state.glowing) {
            poseStack.pushPose();
            float pulse = 0.72f + 0.06f * Mth.sin(state.animTime * 0.11f);
            poseStack.scale(pulse, pulse, pulse);
            int gr = (int) Mth.clamp(state.tintR * 90, 20, 120);
            int gg = (int) Mth.clamp(state.tintG * 110, 30, 140);
            int gb = (int) Mth.clamp(state.tintB * 160, 80, 200);
            submitIcosahedron(collector, poseStack, GLOW_TYPE, 0.55f, gr, gg, gb, 45, state.lightCoords, false, state);
            poseStack.popPose();
        }

        poseStack.pushPose();
        poseStack.mulPose(new Quaternionf().rotationY(spin * 0.55f));
        poseStack.mulPose(new Quaternionf().rotationX(spin * 0.22f));
        poseStack.mulPose(new Quaternionf().rotationZ(spin * 0.08f));

        // Dark crystalline d20 body
        int cr = (int) (26 * brightness);
        int cg = (int) (12 * brightness);
        int cb = (int) (46 * brightness);
        submitIcosahedron(collector, poseStack, CORE_TYPE, 0.38f, cr, cg, cb, 255, state.lightCoords, false, state);

        // Translucent amethyst shell (slightly larger)
        int sr = (int) Mth.clamp(55 * brightness + state.tintR * 45, 0, 255);
        int sg = (int) Mth.clamp(30 * brightness + state.tintG * 40, 0, 255);
        int sb = (int) Mth.clamp(105 * brightness + state.tintB * 50, 0, 255);
        submitIcosahedron(collector, poseStack, SHELL_TYPE, 0.42f, sr, sg, sb, 90, state.lightCoords, false, state);

        // Unique runes per face (emissive)
        int rr = (int) Mth.clamp(state.tintR * 255 * brightness, 55, 255);
        int rg = (int) Mth.clamp(state.tintG * 255 * brightness, 55, 255);
        int rb = (int) Mth.clamp(state.tintB * 255 * brightness, 55, 255);
        float flash = Mth.sin(state.animTime * 0.5f * state.animSpeed);
        if (flash > 0.9f) {
            rr = Math.min(255, rr + 45);
            rg = Math.min(255, rg + 50);
        } else if (flash < -0.9f) {
            rr = Math.min(255, rr + 40);
            rb = Math.min(255, rb + 35);
        }
        submitIcosahedron(collector, poseStack, RUNE_TYPE, 0.435f, rr, rg, rb, 200, state.lightCoords, true, state);

        poseStack.popPose();
        poseStack.popPose();
    }

    private static void submitIcosahedron(
            SubmitNodeCollector collector,
            PoseStack poseStack,
            RenderType type,
            float radius,
            int r, int g, int b, int a,
            int light,
            boolean drawRunes,
            HexcoreRenderState state
    ) {
        collector.submitCustomGeometry(poseStack, type, (pose, buffer) -> {
            for (int fi = 0; fi < ICO_FACES.length; fi++) {
                int[] face = ICO_FACES[fi];
                Vector3f v0 = scaled(ICO_VERTS[face[0]], radius);
                Vector3f v1 = scaled(ICO_VERTS[face[1]], radius);
                Vector3f v2 = scaled(ICO_VERTS[face[2]], radius);

                // Face shading from normal
                Vector3f e1 = new Vector3f(v1).sub(v0);
                Vector3f e2 = new Vector3f(v2).sub(v0);
                Vector3f n = e1.cross(e2).normalize();
                float shade = 0.55f + 0.45f * Math.max(0f, n.dot(0.35f, 0.85f, 0.25f));
                int fr = (int) Mth.clamp(r * shade, 0, 255);
                int fg = (int) Mth.clamp(g * shade, 0, 255);
                int fb = (int) Mth.clamp(b * shade, 0, 255);

                tri(buffer, pose, v0, v1, v2, fr, fg, fb, a, light);

                if (drawRunes) {
                    drawFaceRune(buffer, pose, v0, v1, v2, n, FACE_RUNES[fi], r, g, b, a, light, state.animTime + fi);
                }
            }
        });
    }

    private static Vector3f scaled(Vector3f src, float radius) {
        return new Vector3f(src).mul(radius);
    }

    /**
     * Unique procedural glyph inset on each triangular face.
     * Styles: cross, chevron, triad dots, spiral arm, bar, diamond, fork, arc.
     */
    private static void drawFaceRune(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Vector3f a, Vector3f b, Vector3f c,
            Vector3f normal,
            int style,
            int r, int g, int bCol, int alpha,
            int light,
            float anim
    ) {
        Vector3f centroid = new Vector3f(a).add(b).add(c).mul(1f / 3f);
        // Lift slightly along normal so runes sit proud of the face
        Vector3f lift = new Vector3f(normal).mul(0.012f);
        centroid.add(lift);

        Vector3f ab = new Vector3f(b).sub(a);
        Vector3f ac = new Vector3f(c).sub(a);
        // Orthonormal basis on the face
        Vector3f u = new Vector3f(ab).normalize();
        Vector3f v = new Vector3f(normal).cross(u).normalize();
        float pulse = 0.85f + 0.15f * Mth.sin(anim * 0.2f);
        float s = 0.11f * pulse;
        int rr = Math.min(255, (int) (r * 1.15f));
        int rg = Math.min(255, (int) (g * 1.1f));
        int rb = Math.min(255, (int) (bCol * 1.15f));

        switch (style % 8) {
            case 0 -> { // Cross
                stroke(buffer, pose, centroid, u, v, -s, 0, s, 0, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, 0, -s, 0, s, lift, rr, rg, rb, alpha, light);
            }
            case 1 -> { // Chevron
                stroke(buffer, pose, centroid, u, v, -s, -s * 0.6f, 0, s, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, s, -s * 0.6f, 0, s, lift, rr, rg, rb, alpha, light);
            }
            case 2 -> { // Triad dots (tiny quads)
                for (int i = 0; i < 3; i++) {
                    float ang = i * (float) (Math.PI * 2 / 3) + anim * 0.02f;
                    float dx = Mth.cos(ang) * s * 0.7f;
                    float dy = Mth.sin(ang) * s * 0.7f;
                    dot(buffer, pose, centroid, u, v, dx, dy, 0.018f, lift, rr, rg, rb, alpha, light);
                }
            }
            case 3 -> { // Spiral arm (two offset bars)
                stroke(buffer, pose, centroid, u, v, -s, -s * 0.3f, s * 0.4f, s * 0.5f, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, -s * 0.2f, s * 0.5f, s, -s * 0.2f, lift, rr, rg, rb, alpha, light);
            }
            case 4 -> { // Horizontal bar + tick
                stroke(buffer, pose, centroid, u, v, -s, 0, s, 0, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, s * 0.4f, -s * 0.5f, s * 0.4f, s * 0.5f, lift, rr, rg, rb, alpha, light);
            }
            case 5 -> { // Diamond
                stroke(buffer, pose, centroid, u, v, 0, -s, s * 0.7f, 0, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, s * 0.7f, 0, 0, s, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, 0, s, -s * 0.7f, 0, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, -s * 0.7f, 0, 0, -s, lift, rr, rg, rb, alpha, light);
            }
            case 6 -> { // Fork / trident
                stroke(buffer, pose, centroid, u, v, 0, -s, 0, s, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, -s * 0.7f, s * 0.3f, 0, s, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, s * 0.7f, s * 0.3f, 0, s, lift, rr, rg, rb, alpha, light);
            }
            default -> { // Arc (three short strokes)
                stroke(buffer, pose, centroid, u, v, -s, s * 0.2f, -s * 0.3f, -s * 0.6f, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, -s * 0.3f, -s * 0.6f, s * 0.3f, -s * 0.6f, lift, rr, rg, rb, alpha, light);
                stroke(buffer, pose, centroid, u, v, s * 0.3f, -s * 0.6f, s, s * 0.2f, lift, rr, rg, rb, alpha, light);
            }
        }
    }

    private static void stroke(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Vector3f origin,
            Vector3f u, Vector3f v,
            float x0, float y0, float x1, float y1,
            Vector3f lift,
            int r, int g, int b, int a, int light
    ) {
        Vector3f p0 = point(origin, u, v, x0, y0, lift);
        Vector3f p1 = point(origin, u, v, x1, y1, lift);
        Vector3f dir = new Vector3f(p1).sub(p0);
        if (dir.lengthSquared() < 1.0E-8f) {
            return;
        }
        dir.normalize();
        Vector3f side = new Vector3f(dir).cross(lift.lengthSquared() > 0 ? new Vector3f(lift).normalize() : new Vector3f(0, 1, 0));
        if (side.lengthSquared() < 1.0E-8f) {
            side.set(u);
        } else {
            side.normalize();
        }
        side.mul(0.012f);
        Vector3f q0 = new Vector3f(p0).sub(side);
        Vector3f q1 = new Vector3f(p0).add(side);
        Vector3f q2 = new Vector3f(p1).add(side);
        Vector3f q3 = new Vector3f(p1).sub(side);
        quadV(buffer, pose, q0, q1, q2, q3, r, g, b, a, light);
    }

    private static void dot(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Vector3f origin,
            Vector3f u, Vector3f v,
            float x, float y, float rad,
            Vector3f lift,
            int r, int g, int b, int a, int light
    ) {
        Vector3f c = point(origin, u, v, x, y, lift);
        Vector3f p0 = new Vector3f(c).add(new Vector3f(u).mul(-rad)).add(new Vector3f(v).mul(-rad));
        Vector3f p1 = new Vector3f(c).add(new Vector3f(u).mul(rad)).add(new Vector3f(v).mul(-rad));
        Vector3f p2 = new Vector3f(c).add(new Vector3f(u).mul(rad)).add(new Vector3f(v).mul(rad));
        Vector3f p3 = new Vector3f(c).add(new Vector3f(u).mul(-rad)).add(new Vector3f(v).mul(rad));
        quadV(buffer, pose, p0, p1, p2, p3, r, g, b, a, light);
    }

    private static Vector3f point(Vector3f origin, Vector3f u, Vector3f v, float x, float y, Vector3f lift) {
        return new Vector3f(origin).add(new Vector3f(u).mul(x)).add(new Vector3f(v).mul(y)).add(lift);
    }

    private static void tri(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Vector3f a, Vector3f b, Vector3f c,
            int r, int g, int bCol, int alpha, int light
    ) {
        vert(buffer, pose, a.x, a.y, a.z, 0, 0, r, g, bCol, alpha, light);
        vert(buffer, pose, b.x, b.y, b.z, 1, 0, r, g, bCol, alpha, light);
        vert(buffer, pose, c.x, c.y, c.z, 0.5f, 1, r, g, bCol, alpha, light);
        // Degenerate fourth for quad API consumers — repeat c
        vert(buffer, pose, c.x, c.y, c.z, 0.5f, 1, r, g, bCol, alpha, light);
    }

    private static void quadV(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            Vector3f a, Vector3f b, Vector3f c, Vector3f d,
            int r, int g, int bCol, int alpha, int light
    ) {
        vert(buffer, pose, a.x, a.y, a.z, 0, 1, r, g, bCol, alpha, light);
        vert(buffer, pose, b.x, b.y, b.z, 1, 1, r, g, bCol, alpha, light);
        vert(buffer, pose, c.x, c.y, c.z, 1, 0, r, g, bCol, alpha, light);
        vert(buffer, pose, d.x, d.y, d.z, 0, 0, r, g, bCol, alpha, light);
    }

    private static void vert(
            VertexConsumer buffer,
            PoseStack.Pose pose,
            float x, float y, float z,
            float u, float v,
            int r, int g, int b, int a,
            int light
    ) {
        buffer.addVertex(pose, x, y, z)
                .setColor(r, g, b, a)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, 0, 1, 0);
    }

    @Override
    public boolean shouldRenderOffScreen() {
        return true;
    }

    @Override
    public AABB getRenderBoundingBox(T blockEntity) {
        var pos = blockEntity.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 1.4, pos.getZ() + 1);
    }
}
