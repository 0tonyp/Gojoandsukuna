package jjk.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Geometria customizada dos efeitos (quads, billboards, esferas UV, discos, cilindros, crescentes, feixes).
 * Tudo em QUADS no formato de vértice de entidade (pos, cor, uv, overlay, luz, normal), fullbright.
 */
public final class FxGeom {
    private FxGeom() {}

    /** Luz máxima (equivale a LightTexture.FULL_BRIGHT). */
    public static final int LIGHT = 0xF000F0;
    /** Equivale a OverlayTexture.NO_OVERLAY (u = 0, v = 10). */
    public static final int OVERLAY = 10 << 16;

    public static int argb(float a, float r, float g, float b) {
        int ia = (int) (clamp01(a) * 255f + 0.5f);
        int ir = (int) (clamp01(r) * 255f + 0.5f);
        int ig = (int) (clamp01(g) * 255f + 0.5f);
        int ib = (int) (clamp01(b) * 255f + 0.5f);
        return (ia << 24) | (ir << 16) | (ig << 8) | ib;
    }

    /** Multiplica o alfa de uma cor ARGB. */
    public static int fade(int argb, float k) {
        int a = (int) (((argb >>> 24) & 0xFF) * clamp01(k));
        return (a << 24) | (argb & 0xFFFFFF);
    }

    public static float clamp01(float v) {
        return v < 0f ? 0f : (v > 1f ? 1f : v);
    }

    public static float easeOut(float t) {
        t = clamp01(t);
        float i = 1f - t;
        return 1f - i * i * i;
    }

    /** Hash determinístico 0..1 (para direções/atrasos pseudoaleatórios estáveis por efeito). */
    public static float hash(int a, int b) {
        int n = a * 374761393 + b * 668265263;
        n = (n ^ (n >>> 13)) * 1274126177;
        n ^= n >>> 16;
        return (n & 0xFFFF) / 65535f;
    }

    public static void vertex(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float u, float v, int argb) {
        vc.addVertex(pose, x, y, z).setColor(argb).setUv(u, v).setOverlay(OVERLAY).setLight(LIGHT).setNormal(pose, 0f, 1f, 0f);
    }

    /** Quad horizontal (plano XZ) centrado na origem, textura inteira. */
    public static void flatQuad(PoseStack.Pose pose, VertexConsumer vc, float y, float half, int argb) {
        vertex(pose, vc, -half, y, -half, 0f, 0f, argb);
        vertex(pose, vc, -half, y, half, 0f, 1f, argb);
        vertex(pose, vc, half, y, half, 1f, 1f, argb);
        vertex(pose, vc, half, y, -half, 1f, 0f, argb);
    }

    /** Quad vertical no plano XY local (z constante), centrado em (cx, cy). */
    public static void planeXY(PoseStack.Pose pose, VertexConsumer vc, float cx, float cy, float z, float halfW, float halfH,
                               float u0, float v0, float u1, float v1, int argb) {
        vertex(pose, vc, cx - halfW, cy - halfH, z, u0, v1, argb);
        vertex(pose, vc, cx + halfW, cy - halfH, z, u1, v1, argb);
        vertex(pose, vc, cx + halfW, cy + halfH, z, u1, v0, argb);
        vertex(pose, vc, cx - halfW, cy + halfH, z, u0, v0, argb);
    }

    /** Quad virado para a câmera. {@code camRot} = orientação da câmera; {@code roll} em radianos. */
    public static void billboard(PoseStack.Pose pose, VertexConsumer vc, Quaternionf camRot, float cx, float cy, float cz,
                                 float half, float roll, float u0, float v0, float u1, float v1, int argb) {
        float c = (float) Math.cos(roll);
        float s = (float) Math.sin(roll);
        float[][] corners = {{-1f, -1f}, {1f, -1f}, {1f, 1f}, {-1f, 1f}};
        float[] us = {u0, u1, u1, u0};
        float[] vs = {v1, v1, v0, v0};
        Vector3f tmp = new Vector3f();
        for (int i = 0; i < 4; i++) {
            float lx = (corners[i][0] * c - corners[i][1] * s) * half;
            float ly = (corners[i][0] * s + corners[i][1] * c) * half;
            tmp.set(lx, ly, 0f);
            camRot.transform(tmp);
            vertex(pose, vc, cx + tmp.x, cy + tmp.y, cz + tmp.z, us[i], vs[i], argb);
        }
    }

    public static void billboard(PoseStack.Pose pose, VertexConsumer vc, Quaternionf camRot, float cx, float cy, float cz,
                                 float half, int argb) {
        billboard(pose, vc, camRot, cx, cy, cz, half, 0f, 0f, 0f, 1f, 1f, argb);
    }

    /**
     * Esfera UV (equirretangular). {@code reveal} 0..1 = fração revelada a partir do topo (1 = esfera inteira).
     * UV: u = uOff + uRep * lon, v = vOff + vRep * lat (texturas em mosaico podem rolar).
     */
    public static void sphere(PoseStack.Pose pose, VertexConsumer vc, float radius, int lat, int lon, float uOff, float vOff,
                              float uRep, float vRep, float reveal, int argb) {
        float maxTheta = (float) Math.PI * clamp01(reveal);
        if (maxTheta <= 0.0001f) return;
        for (int i = 0; i < lat; i++) {
            float t0 = (float) Math.PI * i / lat;
            float t1 = (float) Math.PI * (i + 1) / lat;
            if (t0 >= maxTheta) break;
            if (t1 > maxTheta) t1 = maxTheta;
            float y0 = (float) Math.cos(t0) * radius;
            float y1 = (float) Math.cos(t1) * radius;
            float r0 = (float) Math.sin(t0) * radius;
            float r1 = (float) Math.sin(t1) * radius;
            float v0 = vOff + vRep * (t0 / (float) Math.PI);
            float v1 = vOff + vRep * (t1 / (float) Math.PI);
            for (int j = 0; j < lon; j++) {
                float p0 = (float) (Math.PI * 2.0) * j / lon;
                float p1 = (float) (Math.PI * 2.0) * (j + 1) / lon;
                float c0 = (float) Math.cos(p0), s0 = (float) Math.sin(p0);
                float c1 = (float) Math.cos(p1), s1 = (float) Math.sin(p1);
                float u0 = uOff + uRep * j / lon;
                float u1 = uOff + uRep * (j + 1) / lon;
                vertex(pose, vc, r0 * c0, y0, r0 * s0, u0, v0, argb);
                vertex(pose, vc, r1 * c0, y1, r1 * s0, u0, v1, argb);
                vertex(pose, vc, r1 * c1, y1, r1 * s1, u1, v1, argb);
                vertex(pose, vc, r0 * c1, y0, r0 * s1, u1, v0, argb);
            }
        }
    }

    /** Disco horizontal com UV planar (textura quadrada mapeada no círculo, repetida {@code uvRep} vezes, deslocada). */
    public static void disc(PoseStack.Pose pose, VertexConsumer vc, float y, float radius, int segs, float uvRep, float uOff,
                            float vOff, int argbCenter, int argbEdge) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0) * i / segs;
            float a1 = (float) (Math.PI * 2.0) * (i + 1) / segs;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0);
            float c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            float uc = 0.5f * uvRep + uOff, vcn = 0.5f * uvRep + vOff;
            vertex(pose, vc, 0f, y, 0f, uc, vcn, argbCenter);
            vertex(pose, vc, 0f, y, 0f, uc, vcn, argbCenter);
            vertex(pose, vc, c1 * radius, y, s1 * radius, (0.5f + 0.5f * c1) * uvRep + uOff, (0.5f + 0.5f * s1) * uvRep + vOff, argbEdge);
            vertex(pose, vc, c0 * radius, y, s0 * radius, (0.5f + 0.5f * c0) * uvRep + uOff, (0.5f + 0.5f * s0) * uvRep + vOff, argbEdge);
        }
    }

    /** Faixa cilíndrica vertical (sem tampas). {@code wobble} deforma o raio por ângulo/tempo (aura líquida). */
    public static void cylinder(PoseStack.Pose pose, VertexConsumer vc, float radius, float y0, float y1, int segs, float uRep,
                                float vOff, float vRep, float wobble, float wobblePhase, int argbBottom, int argbTop) {
        for (int i = 0; i < segs; i++) {
            float a0 = (float) (Math.PI * 2.0) * i / segs;
            float a1 = (float) (Math.PI * 2.0) * (i + 1) / segs;
            float ra = radius * (1f + wobble * (float) Math.sin(a0 * 3f + wobblePhase));
            float rb = radius * (1f + wobble * (float) Math.sin(a1 * 3f + wobblePhase));
            float rat = radius * (1f + wobble * (float) Math.sin(a0 * 5f - wobblePhase * 1.3f));
            float rbt = radius * (1f + wobble * (float) Math.sin(a1 * 5f - wobblePhase * 1.3f));
            float u0 = uRep * i / segs, u1 = uRep * (i + 1) / segs;
            vertex(pose, vc, (float) Math.cos(a0) * ra, y0, (float) Math.sin(a0) * ra, u0, vOff + vRep, argbBottom);
            vertex(pose, vc, (float) Math.cos(a1) * rb, y0, (float) Math.sin(a1) * rb, u1, vOff + vRep, argbBottom);
            vertex(pose, vc, (float) Math.cos(a1) * rbt, y1, (float) Math.sin(a1) * rbt, u1, vOff, argbTop);
            vertex(pose, vc, (float) Math.cos(a0) * rat, y1, (float) Math.sin(a0) * rat, u0, vOff, argbTop);
        }
    }

    /**
     * Crescente no plano XZ local, convexo para +Z (frente). u ao longo do arco, v da borda externa (0) à interna (1).
     * {@code arc} = meia abertura em radianos; {@code thick} = espessura máxima no centro.
     */
    public static void crescent(PoseStack.Pose pose, VertexConsumer vc, float radius, float thick, float arc, int segs, float y,
                                int argb) {
        for (int i = 0; i < segs; i++) {
            float k0 = (float) i / segs, k1 = (float) (i + 1) / segs;
            float a0 = -arc + 2f * arc * k0, a1 = -arc + 2f * arc * k1;
            float w0 = thick * (float) Math.sin(Math.PI * k0), w1 = thick * (float) Math.sin(Math.PI * k1);
            float back = radius * (float) Math.cos(arc);
            float ox0 = (float) Math.sin(a0) * radius, oz0 = (float) Math.cos(a0) * radius - back;
            float ox1 = (float) Math.sin(a1) * radius, oz1 = (float) Math.cos(a1) * radius - back;
            float ix0 = (float) Math.sin(a0) * (radius - w0), iz0 = (float) Math.cos(a0) * (radius - w0) - back;
            float ix1 = (float) Math.sin(a1) * (radius - w1), iz1 = (float) Math.cos(a1) * (radius - w1) - back;
            vertex(pose, vc, ox0, y, oz0, k0, 0f, argb);
            vertex(pose, vc, ox1, y, oz1, k1, 0f, argb);
            vertex(pose, vc, ix1, y, iz1, k1, 1f, argb);
            vertex(pose, vc, ix0, y, iz0, k0, 1f, argb);
        }
    }

    /** Feixe entre dois pontos: dois quads cruzados; u ao longo do comprimento (0..1), v através da largura. */
    public static void beam(PoseStack.Pose pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                            float width, float u0, float u1, int argb0, int argb1) {
        float dx = x1 - x0, dy = y1 - y0, dz = z1 - z0;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0e-5f) return;
        dx /= len; dy /= len; dz /= len;
        // perpendicular estável
        float ax = 0f, ay = 1f, az = 0f;
        if (Math.abs(dy) > 0.92f) { ax = 1f; ay = 0f; }
        float px = dy * az - dz * ay, py = dz * ax - dx * az, pz = dx * ay - dy * ax;
        float pl = (float) Math.sqrt(px * px + py * py + pz * pz);
        px /= pl; py /= pl; pz /= pl;
        float qx = dy * pz - dz * py, qy = dz * px - dx * pz, qz = dx * py - dy * px;
        float h = width * 0.5f;
        strip(pose, vc, x0, y0, z0, x1, y1, z1, px * h, py * h, pz * h, u0, u1, argb0, argb1);
        strip(pose, vc, x0, y0, z0, x1, y1, z1, qx * h, qy * h, qz * h, u0, u1, argb0, argb1);
    }

    private static void strip(PoseStack.Pose pose, VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1,
                              float ox, float oy, float oz, float u0, float u1, int c0, int c1) {
        vertex(pose, vc, x0 - ox, y0 - oy, z0 - oz, u0, 0f, c0);
        vertex(pose, vc, x1 - ox, y1 - oy, z1 - oz, u1, 0f, c1);
        vertex(pose, vc, x1 + ox, y1 + oy, z1 + oz, u1, 1f, c1);
        vertex(pose, vc, x0 + ox, y0 + oy, z0 + oz, u0, 1f, c0);
    }

    /** Raio irregular (zigue-zague) do ponto A na direção dada; re-semeado por {@code seed}. */
    public static void bolt(PoseStack.Pose pose, VertexConsumer vc, float x, float y, float z, float dx, float dy, float dz,
                            float length, int segments, float jitter, float width, int seed, int argb) {
        float px = x, py = y, pz = z;
        for (int i = 1; i <= segments; i++) {
            float k = (float) i / segments;
            float nx = x + dx * length * k + (hash(seed, i * 3) - 0.5f) * jitter;
            float ny = y + dy * length * k + (hash(seed, i * 3 + 1) - 0.5f) * jitter;
            float nz = z + dz * length * k + (hash(seed, i * 3 + 2) - 0.5f) * jitter;
            beam(pose, vc, px, py, pz, nx, ny, nz, width * (1.1f - 0.6f * k), 0.5f, 0.5f, argb, fade(argb, 1f - 0.5f * k));
            px = nx; py = ny; pz = nz;
        }
    }

    /** Direção pseudoaleatória uniforme na esfera (out[0..2]). */
    public static void dir(int seed, int index, float[] out) {
        float u = hash(seed, index * 2) * 2f - 1f;
        float a = hash(seed, index * 2 + 1) * (float) (Math.PI * 2.0);
        float r = (float) Math.sqrt(Math.max(0f, 1f - u * u));
        out[0] = r * (float) Math.cos(a);
        out[1] = u;
        out[2] = r * (float) Math.sin(a);
    }
}
