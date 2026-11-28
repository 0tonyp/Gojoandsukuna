package jjk.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import jjk.JJKIds;
import jjk.JJKMod;
import jjk.entity.EffectEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * Renderer único do {@code jjk:effect}: despacha por {@link EffectRenderState#kind} (todos os JJKIds.FX_*).
 * Geometria customizada fullbright (ver {@link FxGeom}); as lambdas de geometria só capturam valores finais
 * (o desenho é adiado pelo SubmitNodeCollector).
 */
public class EffectEntityRenderer extends EntityRenderer<EffectEntity, EffectRenderState> {
    private static final Identifier T_WHITE = JJKIds.fxTex("white");
    private static final Identifier T_GLOW = JJKIds.fxTex("glow");
    private static final Identifier T_BLUE = JJKIds.fxTex("blue_orb");
    private static final Identifier T_RED = JJKIds.fxTex("red_orb");
    private static final Identifier T_PURPLE = JJKIds.fxTex("purple_orb");
    private static final Identifier T_SLASH = JJKIds.fxTex("slash");
    private static final Identifier T_WSLASH = JJKIds.fxTex("world_slash");
    private static final Identifier T_FUGA = JJKIds.fxTex("fuga_arrow");
    private static final Identifier T_FIRE = JJKIds.fxTex("fire");
    private static final Identifier T_WEB = JJKIds.fxTex("web_crack");
    private static final Identifier T_SIMPLE = JJKIds.fxTex("simple_domain");
    private static final Identifier T_VEIL = JJKIds.fxTex("veil");
    private static final Identifier T_VSKY = JJKIds.fxTex("void_sky");
    private static final Identifier T_VSTARS = JJKIds.fxTex("void_stars");
    private static final Identifier T_VNEB = JJKIds.fxTex("void_nebula");
    private static final Identifier T_VEYE = JJKIds.fxTex("void_eye");
    private static final Identifier T_POOL = JJKIds.fxTex("shrine_pool");
    private static final Identifier T_SSKY = JJKIds.fxTex("shrine_sky");
    private static final Identifier T_SHOCK = JJKIds.fxTex("shockwave");
    private static final Identifier T_BFLASH = JJKIds.fxTex("black_flash");
    private static final Identifier T_SHATTER = JJKIds.fxTex("shatter");
    private static final Identifier T_BARRIER = JJKIds.fxTex("barrier");
    private static final Identifier T_MARK = JJKIds.fxTex("return_mark");

    private static boolean loggedError;
    private final ShrineModel shrine;

    public EffectEntityRenderer(EntityRendererProvider.Context context) {
        super(context);
        ShrineModel m;
        try {
            m = new ShrineModel(context.bakeLayer(ShrineModel.LAYER));
        } catch (Throwable t) {
            JJKMod.LOGGER.error(JJKIds.LOG + "layer do santuario nao registrada; assando direto", t);
            m = new ShrineModel(ShrineModel.createLayer().bakeRoot());
        }
        this.shrine = m;
    }

    @Override
    public EffectRenderState createRenderState() {
        return new EffectRenderState();
    }

    @Override
    public void extractRenderState(EffectEntity entity, EffectRenderState s, float partialTick) {
        super.extractRenderState(entity, s, partialTick);
        s.kind = entity.kind();
        s.scale = entity.scale();
        s.roll = entity.roll();
        s.maxLife = Math.max(1, entity.maxLife());
        s.age = entity.tickCount + partialTick;
        s.yaw = Mth.rotLerp(partialTick, entity.yRotO, entity.getYRot());
        s.pitch = Mth.lerp(partialTick, entity.xRotO, entity.getXRot());
        s.seed = entity.getId() * 31 + 7;
        LivingEntity owner = entity.owner();
        s.hasOwner = owner != null;
        if (owner != null) {
            Vec3 op = owner.getPosition(partialTick);
            Vec3 ep = entity.getPosition(partialTick);
            s.ownerDx = (float) (op.x - ep.x);
            s.ownerDy = (float) (op.y - ep.y);
            s.ownerDz = (float) (op.z - ep.z);
            s.ownerHeight = owner.getBbHeight();
            s.ownerWidth = owner.getBbWidth();
        } else {
            s.ownerDx = s.ownerDy = s.ownerDz = 0f;
            s.ownerHeight = 1.8f;
            s.ownerWidth = 0.6f;
        }
    }

    /** Efeitos grandes (domínios, véu, corte do mundo) nunca podem ser cortados pelo frustum. */
    @Override
    public boolean shouldRender(EffectEntity entity, Frustum frustum, double camX, double camY, double camZ) {
        return true;
    }

    @Override
    protected boolean affectedByCulling(EffectEntity entity) {
        return false;
    }

    @Override
    public void submit(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, CameraRenderState camera) {
        ps.pushPose();
        try {
            Quaternionf rot = FxRenderTypes.cameraRotation(camera);
            switch (s.kind) {
                case JJKIds.FX_BLUE_ORB -> blueOrb(s, ps, c, rot);
                case JJKIds.FX_RED_ORB -> redOrb(s, ps, c, rot);
                case JJKIds.FX_PURPLE_ORB -> purpleOrb(s, ps, c, rot);
                case JJKIds.FX_FUGA_ARROW -> fugaArrow(s, ps, c, rot);
                case JJKIds.FX_SLASH -> slash(s, ps, c);
                case JJKIds.FX_CLEAVE -> cleave(s, ps, c, rot);
                case JJKIds.FX_WORLD_SLASH -> worldSlash(s, ps, c, rot);
                case JJKIds.FX_SLASH_GRID -> slashGrid(s, ps, c);
                case JJKIds.FX_WEB_CRACK -> webCrack(s, ps, c);
                case JJKIds.FX_SIMPLE_DOMAIN -> simpleDomain(s, ps, c);
                case JJKIds.FX_VEIL -> veil(s, ps, c);
                case JJKIds.FX_VOID_DOMAIN -> voidDomain(s, ps, c, rot, camera);
                case JJKIds.FX_SHRINE_DOMAIN -> shrineDomain(s, ps, c, rot, camera);
                case JJKIds.FX_BLACK_FLASH -> blackFlash(s, ps, c, rot);
                case JJKIds.FX_SHOCKWAVE -> shockwave(s, ps, c);
                case JJKIds.FX_FIRE_PILLAR -> firePillar(s, ps, c, rot);
                case JJKIds.FX_RETURN_MARK -> returnMark(s, ps, c);
                case JJKIds.FX_DOMAIN_SHATTER -> domainShatter(s, ps, c, rot);
                case JJKIds.FX_INFINITY_BARRIER -> infinityBarrier(s, ps, c, rot);
                case JJKIds.FX_AMPLIFICATION -> amplification(s, ps, c, rot);
                default -> fallback(s, ps, c, rot);
            }
        } catch (Throwable t) {
            if (!loggedError) {
                loggedError = true;
                JJKMod.LOGGER.error(JJKIds.LOG + "erro ao renderizar efeito kind=" + s.kind, t);
            }
        }
        ps.popPose();
    }

    // ------------------------------------------------------------------ helpers
    /** Envelope de fade: sobe em {@code in} ticks, desce nos últimos {@code out} ticks. */
    private static float env(EffectRenderState s, float in, float out) {
        float a = in <= 0f ? 1f : FxGeom.clamp01(s.age / in);
        float b = out <= 0f ? 1f : FxGeom.clamp01((s.maxLife - s.age) / out);
        return Math.min(a, b);
    }

    private static float life01(EffectRenderState s) {
        return FxGeom.clamp01(s.age / s.maxLife);
    }

    /** Cor para os tipos aditivos: RGB pré-multiplicado pelo alfa (funciona com blend ONE/ONE e com translúcido). */
    private static int addCol(float a, float r, float g, float b) {
        a = FxGeom.clamp01(a);
        return FxGeom.argb(a, r * a, g * a, b * a);
    }

    private static boolean cameraInside(EffectRenderState s, CameraRenderState camera, float radius) {
        Vec3 cp = FxRenderTypes.cameraPos(camera);
        double dx = cp.x - s.x, dy = cp.y - s.y, dz = cp.z - s.z;
        return dx * dx + dy * dy + dz * dz < (double) radius * radius;
    }

    private static void orient(PoseStack ps, EffectRenderState s, boolean withRoll) {
        ps.mulPose(Axis.YP.rotationDegrees(-s.yaw));
        ps.mulPose(Axis.XP.rotationDegrees(s.pitch));
        if (withRoll) ps.mulPose(Axis.ZP.rotationDegrees(s.roll));
    }

    private void fallback(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float sc = Math.max(0.1f, s.scale), e = env(s, 2f, 4f);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc, addCol(0.8f * e, 1f, 1f, 1f)));
    }

    // ------------------------------------------------------------------ esferas do Ilimitado
    private void blueOrb(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.1f, s.scale), e = env(s, 3f, 4f);
        final float pulse = 1f + 0.06f * Mth.sin(t * 0.9f);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 1.9f * pulse, addCol(0.55f * e, 0.2f, 0.7f, 1f)));
        // anéis de distorção implodindo (atração)
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.add(T_SHOCK), (p, vc) -> {
            for (int k = 0; k < 3; k++) {
                float ph = (t / 14f + k / 3f) % 1f;
                float r = sc * (2.5f - 2.0f * ph);
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, r, t * 0.05f + k * 2.1f, 0f, 0f, 1f, 1f,
                        addCol(ph * 0.65f * e, 0.45f, 0.85f, 1f));
            }
        });
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_BLUE), (p, vc) -> {
            FxGeom.sphere(p, vc, sc * 0.5f * pulse, 10, 16, t * 0.02f, 0f, 2f, 1f, 1f, FxGeom.argb(0.96f * e, 1f, 1f, 1f));
            FxGeom.sphere(p, vc, sc * 0.66f, 10, 16, -t * 0.035f, t * 0.004f, 2f, 1f, 1f, FxGeom.argb(0.32f * e, 0.55f, 0.9f, 1f));
        });
        FxRenderTypes.submit(c, 3, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 0.4f, addCol(0.95f * e, 1f, 1f, 1f)));
    }

    private void redOrb(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.1f, s.scale), e = env(s, 2f, 4f);
        final int seed = s.seed;
        final float pulse = 1f + 0.1f * Mth.sin(t * 1.4f);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 1.8f * pulse, addCol(0.55f * e, 1f, 0.15f, 0.1f)));
        // pulsos expandindo (repulsão)
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.add(T_SHOCK), (p, vc) -> {
            for (int k = 0; k < 3; k++) {
                float ph = (t / 10f + k / 3f) % 1f;
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * (0.5f + 2.3f * ph), k * 1.3f, 0f, 0f, 1f, 1f,
                        addCol((1f - ph) * 0.7f * e, 1f, 0.3f, 0.2f));
            }
        });
        // raios divergentes
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_GLOW), (p, vc) -> {
            float[] d = new float[3];
            for (int i = 0; i < 14; i++) {
                FxGeom.dir(seed, i, d);
                float ph = (t / 8f + FxGeom.hash(seed, i + 50)) % 1f;
                float r0 = sc * (0.55f + 1.3f * ph), r1 = r0 + sc * 0.6f;
                FxGeom.beam(p, vc, d[0] * r0, d[1] * r0, d[2] * r0, d[0] * r1, d[1] * r1, d[2] * r1, sc * 0.09f, 0.5f, 0.5f,
                        FxGeom.argb((1f - ph) * e, 1f, 0.45f, 0.3f), FxGeom.argb(0f, 1f, 0.2f, 0.1f));
            }
        });
        FxRenderTypes.submit(c, 3, ps, FxRenderTypes.glow(T_RED), (p, vc) ->
                FxGeom.sphere(p, vc, sc * 0.5f * pulse, 10, 16, -t * 0.03f, 0f, 2f, 1f, 1f, FxGeom.argb(0.96f * e, 1f, 1f, 1f)));
        FxRenderTypes.submit(c, 4, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 0.32f, addCol(0.9f * e, 1f, 0.85f, 0.75f)));
    }

    private void purpleOrb(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.1f, s.scale), e = env(s, 2f, 3f);
        final int boltSeed = s.seed + ((int) (t / 2f)) * 131;
        final float yr = s.yaw * Mth.DEG_TO_RAD, pr = s.pitch * Mth.DEG_TO_RAD;
        final float lx = -Mth.sin(yr) * Mth.cos(pr), ly = -Mth.sin(pr), lz = Mth.cos(yr) * Mth.cos(pr);
        final float pulse = 1f + 0.05f * Mth.sin(t * 1.7f);
        // halo + rastro
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) -> {
            FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 2.3f * pulse, addCol(0.5f * e, 0.6f, 0.25f, 1f));
            for (int k = 1; k <= 7; k++) {
                float d = k * 0.45f * sc;
                FxGeom.billboard(p, vc, rot, -lx * d, -ly * d, -lz * d, sc * (0.95f - 0.1f * k),
                        addCol(0.42f * (1f - k / 8f) * e, 0.7f, 0.35f, 1f));
            }
        });
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_PURPLE), (p, vc) -> {
            FxGeom.sphere(p, vc, sc * 0.5f * pulse, 12, 18, t * 0.04f, 0f, 2f, 1f, 1f, FxGeom.argb(0.97f * e, 1f, 1f, 1f));
            FxGeom.sphere(p, vc, sc * 0.62f, 10, 16, -t * 0.06f, 0f, 2f, 1f, 1f, FxGeom.argb(0.3f * e, 0.85f, 0.6f, 1f));
        });
        // relâmpagos
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_WHITE), (p, vc) -> {
            float[] d = new float[3];
            for (int i = 0; i < 7; i++) {
                FxGeom.dir(boltSeed, i, d);
                FxGeom.bolt(p, vc, d[0] * sc * 0.45f, d[1] * sc * 0.45f, d[2] * sc * 0.45f, d[0], d[1], d[2], sc * (0.7f + 0.6f * FxGeom.hash(boltSeed, i + 9)),
                        5, sc * 0.4f, sc * 0.06f, boltSeed + i * 17, FxGeom.argb(0.9f * e, 0.9f, 0.7f, 1f));
            }
        });
        FxRenderTypes.submit(c, 3, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 0.46f, addCol(e, 1f, 0.97f, 1f)));
    }

    // ------------------------------------------------------------------ fogo
    private void fugaArrow(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.1f, s.scale), e = env(s, 1f, 2f);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 1.5f, addCol(0.6f * e, 1f, 0.5f, 0.1f)));
        ps.pushPose();
        orient(ps, s, false);
        // rastro de chamas
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_FIRE), (p, vc) -> {
            FxGeom.beam(p, vc, 0f, 0f, -1.0f * sc, 0f, 0f, -5.5f * sc, sc * 0.75f, t * 0.12f, t * 0.12f + 1.5f,
                    FxGeom.argb(0.85f * e, 1f, 0.8f, 0.5f), FxGeom.argb(0f, 1f, 0.3f, 0.1f));
            FxGeom.beam(p, vc, 0f, 0f, 0.6f * sc, 0f, 0f, -2.2f * sc, sc * 1.05f, -t * 0.17f, -t * 0.17f + 1f,
                    FxGeom.argb(0.5f * e, 1f, 0.6f, 0.2f), FxGeom.argb(0f, 1f, 0.3f, 0.1f));
        });
        // haste incandescente + cabeça em chama
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_FUGA), (p, vc) -> {
            int col = FxGeom.argb(e, 1f, 1f, 1f);
            FxGeom.beam(p, vc, 0f, 0f, -1.7f * sc, 0f, 0f, 1.1f * sc, sc * 0.62f, 0f, 1f, col, col);
        });
        ps.popPose();
    }

    private void firePillar(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 2f, 6f);
        final float h = Math.max(4f, sc * 4f) * FxGeom.easeOut(t / 5f);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_SHOCK), (p, vc) ->
                FxGeom.disc(p, vc, 0.04f, sc * 1.6f, 24, 1f, 0f, 0f, FxGeom.argb(0.8f * e, 1f, 0.5f, 0.1f), FxGeom.argb(0.8f * e, 1f, 0.5f, 0.1f)));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_FIRE), (p, vc) -> {
            FxGeom.cylinder(p, vc, sc, 0f, h, 20, 3f, t * 0.045f, 2f, 0.1f, t * 0.35f,
                    FxGeom.argb(0.75f * e, 1f, 0.45f, 0.1f), FxGeom.argb(0f, 1f, 0.2f, 0f));
            FxGeom.cylinder(p, vc, sc * 0.68f, 0f, h * 0.92f, 16, 2f, t * 0.07f, 2f, 0.12f, -t * 0.5f,
                    FxGeom.argb(0.85f * e, 1f, 0.75f, 0.25f), FxGeom.argb(0f, 1f, 0.5f, 0.1f));
            FxGeom.cylinder(p, vc, sc * 0.36f, 0f, h * 0.8f, 12, 1f, t * 0.1f, 2f, 0.14f, t * 0.8f,
                    FxGeom.argb(0.95f * e, 1f, 1f, 0.8f), FxGeom.argb(0f, 1f, 0.9f, 0.5f));
        });
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, h * 0.4f, 0f, Math.max(sc * 2.2f, h * 0.6f), addCol(0.45f * e, 1f, 0.5f, 0.15f)));
    }

    // ------------------------------------------------------------------ cortes
    private void slash(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float sc = Math.max(0.1f, s.scale), e = env(s, 1f, 3f);
        ps.pushPose();
        orient(ps, s, true);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_SLASH), (p, vc) -> {
            int col = FxGeom.argb(e, 1f, 1f, 1f);
            float radius = sc * 1.7f, arc = 1.0f;
            FxGeom.crescent(p, vc, radius, sc * 0.34f, arc, 16, 0f, col);
            FxGeom.crescent(p, vc, radius, sc * 0.34f, arc, 16, 0.02f * sc, col);
            // "corte no ar": linhas que ficam para trás das pontas e do centro
            float tipX = Mth.sin(arc) * radius, front = radius - radius * Mth.cos(arc);
            int a0 = FxGeom.argb(0.8f * e, 1f, 1f, 1f), a1 = FxGeom.argb(0f, 1f, 1f, 1f);
            FxGeom.beam(p, vc, -tipX, 0f, 0f, -tipX, 0f, -3.2f * sc, sc * 0.1f, 0.5f, 0.5f, a0, a1);
            FxGeom.beam(p, vc, tipX, 0f, 0f, tipX, 0f, -3.2f * sc, sc * 0.1f, 0.5f, 0.5f, a0, a1);
            FxGeom.beam(p, vc, 0f, 0f, front, 0f, 0f, front - 2.4f * sc, sc * 0.07f, 0.5f, 0.5f, a0, a1);
        });
        ps.popPose();
    }

    private void cleave(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 0f, 4f);
        final int seed = s.seed;
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 1.3f, addCol(0.3f * e * FxGeom.clamp01(1f - t / 6f), 1f, 0.2f, 0.15f)));
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-s.yaw));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_SLASH), (p, vc) -> {
            for (int i = 0; i < 8; i++) {
                float appear = FxGeom.clamp01((t - i * 0.6f) / 1.5f);
                if (appear <= 0f) continue;
                float ang = FxGeom.hash(seed, i) * (float) Math.PI + i * 0.9f;
                float ox = (FxGeom.hash(seed, i + 20) - 0.5f) * 0.9f * sc;
                float oy = (FxGeom.hash(seed, i + 40) - 0.5f) * 0.9f * sc;
                float oz = (FxGeom.hash(seed, i + 60) - 0.5f) * 0.6f * sc;
                float len = sc * (1.0f + 0.7f * FxGeom.hash(seed, i + 80));
                float dx = Mth.cos(ang) * len, dy = Mth.sin(ang) * len;
                int col = FxGeom.argb(e, 1f, 1f, 1f);
                FxGeom.beam(p, vc, ox - dx, oy - dy, oz, ox - dx + 2f * dx * appear, oy - dy + 2f * dy * appear, oz,
                        sc * 0.26f, 0f, appear, col, col);
            }
        });
        ps.popPose();
    }

    private void slashGrid(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 0f, 4f);
        ps.pushPose();
        orient(ps, s, true);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_SLASH), (p, vc) -> {
            int n = 6;
            int col = FxGeom.argb(e, 1f, 1f, 1f);
            for (int i = 0; i < n; i++) {
                float k = -1f + 2f * (i + 0.5f) / n;
                float ap = FxGeom.clamp01((t - i * 0.5f) / 2f);
                if (ap <= 0f) continue;
                float ext = sc * 1.15f;
                // linhas "verticais" e "horizontais" (a grade cruzada), levemente inclinadas
                FxGeom.beam(p, vc, k * sc + 0.12f * sc, -ext, 0f, k * sc - 0.12f * sc, -ext + 2f * ext * ap, 0f, sc * 0.16f, 0f, ap, col, col);
                FxGeom.beam(p, vc, -ext, k * sc - 0.12f * sc, 0.02f, -ext + 2f * ext * ap, k * sc + 0.12f * sc, 0.02f, sc * 0.16f, 0f, ap, col, col);
            }
        });
        ps.popPose();
    }

    private void worldSlash(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 1f, 5f);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 3.4f, addCol(0.4f * e, 0.8f, 0.9f, 1f)));
        ps.pushPose();
        orient(ps, s, true);
        final float span = sc * 3.4f;
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_WSLASH), (p, vc) -> {
            // "folha" do corte que fica no ar atrás da lâmina (plano da lâmina), tremendo = distorção
            int front = FxGeom.argb(0.75f * e, 1f, 1f, 1f), back = FxGeom.argb(0f, 1f, 1f, 1f);
            float len = sc * 9f;
            for (int k = 0; k < 3; k++) {
                float y = (k - 1) * 0.05f * sc * Mth.sin(t * 1.3f + k);
                FxGeom.vertex(p, vc, -span, y, 0f, 0f, 0.5f, front);
                FxGeom.vertex(p, vc, span, y, 0f, 1f, 0.5f, front);
                FxGeom.vertex(p, vc, span * 0.92f, y, -len, 1f, 0.42f, back);
                FxGeom.vertex(p, vc, -span * 0.92f, y, -len, 0f, 0.42f, back);
            }
            // lâmina: faixa branca com bordas pretas (dois quads cruzados) + cópias deslocadas tremendo
            int col = FxGeom.argb(e, 1f, 1f, 1f);
            FxGeom.beam(p, vc, -span, 0f, 0f, span, 0f, 0f, sc * 0.9f, 0f, 1f, col, col);
            float wob = 0.14f * sc * Mth.sin(t * 2.1f);
            int ghost = FxGeom.argb(0.4f * e, 1f, 1f, 1f);
            FxGeom.beam(p, vc, -span, wob, -0.3f * sc, span, -wob, -0.3f * sc, sc * 0.7f, 0f, 1f, ghost, ghost);
            FxGeom.beam(p, vc, -span, -wob, 0.3f * sc, span, wob, 0.3f * sc, sc * 0.7f, 0f, 1f, ghost, ghost);
        });
        ps.popPose();
    }

    // ------------------------------------------------------------------ chão
    private void webCrack(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 0f, 10f);
        final float r = sc * FxGeom.easeOut(t / 4f);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees((s.seed % 360)));
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_WEB), (p, vc) -> {
            int col = FxGeom.argb(e, 1f, 1f, 1f);
            FxGeom.disc(p, vc, 0.035f, r, 24, 1f, 0f, 0f, col, col);
        });
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.add(T_SHOCK), (p, vc) -> {
            int col = addCol(0.5f * e * FxGeom.clamp01(1f - t / 8f), 1f, 0.9f, 0.8f);
            FxGeom.disc(p, vc, 0.05f, r * 1.1f, 24, 1f, 0f, 0f, col, col);
        });
        ps.popPose();
    }

    private void simpleDomain(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 5f, 6f);
        final float r = sc * FxGeom.easeOut(t / 6f);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(t * 2.2f));
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_SIMPLE), (p, vc) -> {
            int col = FxGeom.argb(e, 1f, 1f, 1f);
            FxGeom.disc(p, vc, 0.04f, r, 32, 1f, 0f, 0f, col, col);
        });
        ps.popPose();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-t * 3.5f));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_SIMPLE), (p, vc) -> {
            int col = FxGeom.argb(0.45f * e, 0.8f, 1f, 1f);
            FxGeom.disc(p, vc, 0.06f, r * 0.62f, 24, 1f, 0f, 0f, col, col);
        });
        ps.popPose();
        // borda luminosa
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_WHITE), (p, vc) ->
                FxGeom.cylinder(p, vc, r * 0.94f, 0.02f, 0.75f + 0.1f * Mth.sin(t * 0.3f), 32, 1f, 0f, 1f, 0f, 0f,
                        FxGeom.argb(0.5f * e, 0.6f, 0.95f, 1f), FxGeom.argb(0f, 0.6f, 0.95f, 1f)));
    }

    private void returnMark(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 5f, 8f);
        final float pulse = 0.75f + 0.25f * Mth.sin(t * 0.2f);
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(t * 1.5f));
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_MARK), (p, vc) -> {
            int col = FxGeom.argb(e * pulse, 1f, 1f, 1f);
            FxGeom.disc(p, vc, 0.04f, sc, 24, 1f, 0f, 0f, col, col);
        });
        ps.popPose();
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_WHITE), (p, vc) ->
                FxGeom.cylinder(p, vc, sc * 0.14f, 0.02f, 2.6f, 10, 1f, 0f, 1f, 0f, 0f,
                        FxGeom.argb(0.45f * e * pulse, 0.6f, 0.9f, 1f), FxGeom.argb(0f, 0.6f, 0.9f, 1f)));
    }

    private void shockwave(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float sc = Math.max(0.3f, s.scale), k = life01(s);
        final float r = sc * FxGeom.easeOut(k), a = (1f - k) * (1f - k);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_SHOCK), (p, vc) -> {
            int col = FxGeom.argb(a, 1f, 1f, 1f);
            FxGeom.disc(p, vc, 0.05f, r, 32, 1f, 0f, 0f, col, col);
        });
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_WHITE), (p, vc) ->
                FxGeom.cylinder(p, vc, r * 0.86f, 0.02f, 0.2f + sc * 0.22f * (1f - k), 32, 1f, 0f, 1f, 0f, 0f,
                        FxGeom.argb(0.55f * a, 1f, 1f, 1f), FxGeom.argb(0f, 1f, 1f, 1f)));
    }

    // ------------------------------------------------------------------ barreiras / auras
    private void veil(EffectRenderState s, PoseStack ps, SubmitNodeCollector c) {
        final float t = s.age, sc = Math.max(1f, s.scale);
        final float reveal = FxGeom.clamp01(t / 30f), out = FxGeom.clamp01((s.maxLife - t) / 12f);
        // "escorre" de cima para baixo: revela a esfera a partir do topo + textura rolando para baixo
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_VEIL), (p, vc) -> {
            FxGeom.sphere(p, vc, sc, 18, 28, 0f, -t * 0.004f, 6f, 3f, reveal, FxGeom.argb(0.92f * out, 1f, 1f, 1f));
            FxGeom.sphere(p, vc, sc * 0.985f, 18, 28, 0.37f, -t * 0.007f, 4f, 2f, reveal * 0.96f, FxGeom.argb(0.5f * out, 0.7f, 0.6f, 1f));
        });
    }

    private void infinityBarrier(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float sc = Math.max(0.3f, s.scale), k = life01(s);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_BARRIER), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * (0.6f + 0.8f * FxGeom.easeOut(k)), FxGeom.argb((1f - k), 1f, 1f, 1f)));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.add(T_SHOCK), (p, vc) -> {
            FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * (0.2f + 1.5f * k), addCol((1f - k) * 0.8f, 0.6f, 0.9f, 1f));
            float k2 = FxGeom.clamp01(k * 1.6f - 0.3f);
            FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * (0.2f + 1.1f * k2), addCol((1f - k2) * 0.5f, 0.8f, 0.95f, 1f));
        });
    }

    private void amplification(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, e = env(s, 4f, 6f);
        final float h = Math.max(0.5f, s.ownerHeight) * 1.1f, w = Math.max(0.3f, s.ownerWidth) * Math.max(0.5f, s.scale);
        ps.pushPose();
        ps.translate(s.ownerDx, s.ownerDy, s.ownerDz);
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, h * 0.5f, 0f, h * 0.85f, addCol(0.25f * e, 0.3f, 0.5f, 1f)));
        // aura líquida: cascas onduladas com textura escorrendo
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_BLUE), (p, vc) -> {
            FxGeom.cylinder(p, vc, w * 1.15f, 0f, h, 16, 2f, t * 0.03f, 1f, 0.14f, t * 0.3f,
                    FxGeom.argb(0.42f * e, 0.35f, 0.55f, 1f), FxGeom.argb(0.05f * e, 0.35f, 0.55f, 1f));
            FxGeom.cylinder(p, vc, w * 0.9f, 0f, h * 1.04f, 14, 2f, -t * 0.045f, 1f, 0.18f, -t * 0.42f,
                    FxGeom.argb(0.3f * e, 0.7f, 0.85f, 1f), FxGeom.argb(0.12f * e, 0.7f, 0.85f, 1f));
        });
        ps.popPose();
    }

    // ------------------------------------------------------------------ impacto
    private void blackFlash(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(0.3f, s.scale), e = env(s, 0f, 3f);
        final int sd = s.seed + ((int) t) * 131;
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 1.8f, addCol(0.6f * e, 1f, 0.08f, 0.05f)));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_WHITE), (p, vc) -> {
            float[] d = new float[3];
            for (int i = 0; i < 12; i++) {
                FxGeom.dir(sd, i, d);
                boolean red = (i & 1) == 1;
                int col = red ? FxGeom.argb(e, 1f, 0.1f, 0.08f) : FxGeom.argb(e, 0f, 0f, 0f);
                FxGeom.bolt(p, vc, 0f, 0f, 0f, d[0], d[1], d[2], sc * (0.9f + 0.9f * FxGeom.hash(sd, i + 31)), 5, sc * 0.55f,
                        sc * (red ? 0.07f : 0.11f), sd + i * 17, col);
            }
        });
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_BFLASH), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, sc * 1.25f, FxGeom.hash(sd, 3) * 6.28f, 0f, 0f, 1f, 1f, FxGeom.argb(e, 1f, 1f, 1f)));
    }

    private void domainShatter(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot) {
        final float t = s.age, sc = Math.max(1f, s.scale), k = life01(s);
        final int seed = s.seed;
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, 0f, sc * 0.3f, 0f, sc * 1.6f, addCol(0.7f * FxGeom.clamp01(1f - k * 4f), 1f, 1f, 1f)));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_SHATTER), (p, vc) -> {
            float[] d = new float[3];
            float a = 1f - k * k;
            for (int i = 0; i < 56; i++) {
                FxGeom.dir(seed, i, d);
                float speed = 0.5f + FxGeom.hash(seed, i + 200);
                float dist = sc * (0.9f + 1.1f * FxGeom.easeOut(k) * speed);
                float x = d[0] * dist, y = Math.abs(d[1]) * dist - 0.012f * t * t * speed, z = d[2] * dist;
                int cell = i & 3;
                float u0 = (cell & 1) * 0.5f, v0 = (cell >> 1) * 0.5f;
                float size = sc * (0.07f + 0.1f * FxGeom.hash(seed, i + 400));
                float roll = FxGeom.hash(seed, i + 600) * 6.28f + t * 0.25f * (FxGeom.hash(seed, i + 800) - 0.5f) * 4f;
                FxGeom.billboard(p, vc, rot, x, y, z, size, roll, u0, v0, u0 + 0.5f, v0 + 0.5f, FxGeom.argb(a, 1f, 1f, 1f));
            }
        });
    }

    // ------------------------------------------------------------------ VAZIO INFINITO
    private void voidDomain(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot, CameraRenderState camera) {
        final float t = s.age;
        final float open = FxGeom.easeOut(t / 15f), out = FxGeom.clamp01((s.maxLife - t) / 10f);
        final float R = Math.max(1f, s.scale) * Math.max(0.02f, open);
        final boolean inside = cameraInside(s, camera, R);
        final float flash = 1f - FxGeom.clamp01(t / 15f);
        if (!inside) {
            // por fora: brilho na borda + casca escura
            FxRenderTypes.submit(c, 0, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                    FxGeom.billboard(p, vc, rot, 0f, 0f, 0f, R * 1.5f, addCol(0.55f * out, 0.45f, 0.7f, 1f)));
            FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_VSKY), (p, vc) ->
                    FxGeom.sphere(p, vc, R, 20, 32, t * 0.0006f, 0f, 6f, 3f, 1f, FxGeom.argb(0.97f * out, 0.3f, 0.3f, 0.45f)));
            FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_VNEB), (p, vc) ->
                    FxGeom.sphere(p, vc, R * 1.012f, 16, 24, -t * 0.0011f, 0f, 2f, 1f, 1f, FxGeom.argb(0.3f * out, 0.6f, 0.8f, 1f)));
        } else {
            // por dentro (faces invertidas, sem culling): fundo → nebulosa → estrelas em parallax → olho → piso
            FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_VSKY), (p, vc) ->
                    FxGeom.sphere(p, vc, R, 20, 32, t * 0.0006f, 0f, 6f, 3f, 1f, FxGeom.argb(out, 1f, 1f, 1f)));
            FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_VNEB), (p, vc) ->
                    FxGeom.sphere(p, vc, R * 0.97f, 16, 24, -t * 0.0011f, 0.02f * Mth.sin(t * 0.01f), 2f, 1f, 1f, FxGeom.argb(0.8f * out, 1f, 1f, 1f)));
            FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_VSTARS), (p, vc) -> {
                FxGeom.sphere(p, vc, R * 0.93f, 16, 24, t * 0.002f, 0f, 5f, 2.5f, 1f, FxGeom.argb(out, 1f, 1f, 1f));
                FxGeom.sphere(p, vc, R * 0.86f, 16, 24, -t * 0.0035f, 0.3f, 3f, 1.5f, 1f, FxGeom.argb(0.9f * out, 0.7f, 0.9f, 1f));
            });
            // o "olho"/buraco negro no alto, com disco de acreção girando
            ps.pushPose();
            ps.mulPose(Axis.YP.rotationDegrees(-s.yaw));
            ps.mulPose(Axis.XP.rotationDegrees(-52f));
            ps.translate(0f, 0f, R * 0.8f);
            FxRenderTypes.submit(c, 3, ps, FxRenderTypes.glow(T_GLOW), (p, vc) ->
                    FxGeom.planeXY(p, vc, 0f, 0f, 0.02f, R * 0.62f, R * 0.62f, 0f, 0f, 1f, 1f, FxGeom.argb(0.5f * out, 0.55f, 0.8f, 1f)));
            ps.mulPose(Axis.ZP.rotationDegrees(t * 0.6f));
            FxRenderTypes.submit(c, 4, ps, FxRenderTypes.glow(T_VEYE), (p, vc) -> {
                FxGeom.planeXY(p, vc, 0f, 0f, 0f, R * 0.4f, R * 0.4f, 0f, 0f, 1f, 1f, FxGeom.argb(out, 1f, 1f, 1f));
            });
            ps.mulPose(Axis.ZP.rotationDegrees(-t * 1.5f));
            FxRenderTypes.submit(c, 5, ps, FxRenderTypes.glow(T_VEYE), (p, vc) ->
                    FxGeom.planeXY(p, vc, 0f, 0f, -0.03f, R * 0.3f, R * 0.3f, 0f, 0f, 1f, 1f, FxGeom.argb(0.6f * out, 0.8f, 0.9f, 1f)));
            ps.popPose();
            // piso de reflexo escuro
            FxRenderTypes.submit(c, 6, ps, FxRenderTypes.glow(T_VSKY), (p, vc) ->
                    FxGeom.disc(p, vc, 0.06f, R * 0.985f, 40, 3f, t * 0.001f, 0f, FxGeom.argb(0.93f * out, 0.3f, 0.36f, 0.6f), FxGeom.argb(0.93f * out, 0.06f, 0.06f, 0.18f)));
            FxRenderTypes.submit(c, 7, ps, FxRenderTypes.glow(T_VNEB), (p, vc) ->
                    FxGeom.disc(p, vc, 0.08f, R * 0.98f, 40, 1f, -t * 0.0015f, t * 0.0008f, FxGeom.argb(0.4f * out, 0.8f, 0.9f, 1f), FxGeom.argb(0.1f * out, 0.5f, 0.6f, 1f)));
            FxRenderTypes.submit(c, 8, ps, FxRenderTypes.glow(T_GLOW), (p, vc) ->
                    FxGeom.disc(p, vc, 0.1f, R * 0.55f, 32, 1f, 0f, 0f, FxGeom.argb(0.3f * out, 0.75f, 0.9f, 1f), FxGeom.argb(0.3f * out, 0.75f, 0.9f, 1f)));
        }
        if (flash > 0f) {
            final float fr = Math.max(1f, s.scale);
            FxRenderTypes.submit(c, 9, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                    FxGeom.billboard(p, vc, rot, 0f, 0.5f, 0f, fr * (0.4f + 1.4f * (1f - flash)), addCol(flash, 0.85f, 0.95f, 1f)));
        }
    }

    // ------------------------------------------------------------------ SANTUÁRIO MALEVOLENTE
    private void shrineDomain(EffectRenderState s, PoseStack ps, SubmitNodeCollector c, Quaternionf rot, CameraRenderState camera) {
        final float t = s.age;
        final float open = FxGeom.easeOut(t / 20f), out = FxGeom.clamp01((s.maxLife - t) / 15f);
        final float full = Math.max(2f, s.scale);
        final float R = full * Math.max(0.02f, open);
        final boolean inside = cameraInside(s, camera, R);
        // céu avermelhado: cúpula translúcida (sem barreira sólida)
        FxRenderTypes.submit(c, 0, ps, FxRenderTypes.glow(T_SSKY), (p, vc) ->
                FxGeom.sphere(p, vc, R, 16, 24, t * 0.0008f, 0f, 4f, 2f, 1f, FxGeom.argb((inside ? 0.62f : 0.2f) * out, 1f, 1f, 1f)));
        // poça escura com reflexo animado
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(t * 0.25f));
        FxRenderTypes.submit(c, 1, ps, FxRenderTypes.glow(T_POOL), (p, vc) -> {
            int col = FxGeom.argb(0.96f * out, 1f, 1f, 1f);
            FxGeom.disc(p, vc, 0.05f, R, 40, 1f, 0f, 0f, col, col);
        });
        ps.popPose();
        ps.pushPose();
        ps.mulPose(Axis.YP.rotationDegrees(-t * 0.6f));
        FxRenderTypes.submit(c, 2, ps, FxRenderTypes.glow(T_POOL), (p, vc) ->
                FxGeom.disc(p, vc, 0.07f, R * 0.92f, 40, 2f, 0.1f * Mth.sin(t * 0.02f), t * 0.002f,
                        FxGeom.argb(0.4f * out, 1f, 0.5f, 0.4f), FxGeom.argb(0.15f * out, 1f, 0.3f, 0.25f)));
        ps.popPose();
        // o santuário, atrás do dono (lado oposto ao olhar), de frente para o centro; emerge do chão
        final float yr = s.yaw * Mth.DEG_TO_RAD;
        final float lookX = -Mth.sin(yr), lookZ = Mth.cos(yr);
        final float height = Math.min(10f, Math.max(4f, full * 0.85f));
        final float dist = full * 0.5f;
        final float rise = FxGeom.easeOut(t / 25f) * out;
        final float poseScale = height * 16f / ShrineParts.HEIGHT_UNITS;
        final float bx = -lookX * dist, bz = -lookZ * dist;
        FxRenderTypes.submit(c, 3, ps, FxRenderTypes.add(T_GLOW), (p, vc) ->
                FxGeom.billboard(p, vc, rot, bx, height * 0.55f * rise, bz, height * 1.1f, addCol(0.35f * rise, 1f, 0.1f, 0.08f)));
        ps.pushPose();
        ps.translate(bx, -(1f - rise) * height, bz);
        ps.mulPose(Axis.YP.rotationDegrees(180f - s.yaw));
        ps.scale(-poseScale, -poseScale, poseScale);
        c.order(4).submitModel(this.shrine, s, ps, FxRenderTypes.solid(ShrineModel.TEXTURE), FxGeom.LIGHT, FxGeom.OVERLAY,
                0xFFFFFFFF, null, 0, null);
        ps.popPose();
    }
}
