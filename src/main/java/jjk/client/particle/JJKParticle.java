package jjk.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.util.Mth;

/**
 * Partícula única do mod com comportamento por {@code kind} (um por nome de JJKIds.PARTICLES).
 * Sprites animados pelo SpriteSet (quadros gerados por tools/gen_particles.py).
 */
public class JJKParticle extends SingleQuadParticle {
    public static final int BLUE = 0, RED = 1, PURPLE = 2, VOID_STAR = 3, SHRINE_SLASH = 4, SHRINE_BLOOD = 5,
            FUGA_FLAME = 6, BLACK_FLASH = 7, ENERGY = 8, HEAL = 9, INFINITY = 10, SLASH = 11, SIMPLE_DOMAIN = 12,
            AMPLIFICATION = 13, VEIL = 14, SENSE = 15, IMPACT = 16, AWAKEN = 17, PURPLE_TRAIL = 100;

    private static final String[] NAMES = {"blue", "red", "purple", "void_star", "shrine_slash", "shrine_blood",
            "fuga_flame", "black_flash", "energy", "heal", "infinity", "slash", "simple_domain", "amplification",
            "veil", "sense", "impact", "awaken"};

    public static int kindOf(String name) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(name)) return i;
        }
        return ENERGY;
    }

    private static final int FULL_BRIGHT = 0xF000F0;

    private final SpriteSet sprites;
    private final int kind;
    private final float baseSize;
    private boolean emissive = true;
    private boolean animated = true;
    private float baseAlpha = 1.0F;
    private float spin;
    // blue: órbita em espiral ao redor de um centro
    private double cx, cy, cz;
    private double ux, uy, uz, vx, vy, vz;
    private double radius0;
    private float angle;
    private float angleSpeed;
    private float phase;

    public JJKParticle(ClientLevel level, double x, double y, double z, double xd, double yd, double zd,
                       SpriteSet sprites, int kind) {
        super(level, x, y, z, sprites.get(0, 1));
        this.sprites = sprites;
        this.kind = kind;
        this.xd = xd;
        this.yd = yd;
        this.zd = zd;
        this.hasPhysics = false;
        this.gravity = 0.0F;
        this.friction = 0.98F;
        this.phase = this.random.nextFloat() * Mth.TWO_PI;
        float size = 0.2F;
        switch (kind) {
            case BLUE: {
                this.lifetime = 14 + this.random.nextInt(10);
                size = 0.16F + this.random.nextFloat() * 0.12F;
                this.cx = x;
                this.cy = y;
                this.cz = z;
                this.radius0 = 0.7D + this.random.nextDouble() * 0.9D;
                this.angle = this.phase;
                this.angleSpeed = 0.38F + this.random.nextFloat() * 0.22F;
                // plano aleatório da órbita: n aleatório, u = n x eixo, v = n x u
                double nx = this.random.nextGaussian(), ny = this.random.nextGaussian(), nz = this.random.nextGaussian();
                double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
                if (nl < 1.0E-4D) { nx = 0; ny = 1; nz = 0; nl = 1; }
                nx /= nl; ny /= nl; nz /= nl;
                double ax = Math.abs(ny) > 0.9D ? 1 : 0, ay = Math.abs(ny) > 0.9D ? 0 : 1, az = 0;
                this.ux = ny * az - nz * ay; this.uy = nz * ax - nx * az; this.uz = nx * ay - ny * ax;
                double ul = Math.sqrt(this.ux * this.ux + this.uy * this.uy + this.uz * this.uz);
                this.ux /= ul; this.uy /= ul; this.uz /= ul;
                this.vx = ny * this.uz - nz * this.uy; this.vy = nz * this.ux - nx * this.uz; this.vz = nx * this.uy - ny * this.ux;
                this.placeOnSpiral(0.0F);
                this.xo = this.x; this.yo = this.y; this.zo = this.z;
                break;
            }
            case RED: {
                this.lifetime = 8 + this.random.nextInt(8);
                size = 0.12F + this.random.nextFloat() * 0.12F;
                double sp = 0.28D + this.random.nextDouble() * 0.3D;
                this.addRandomVelocity(sp);
                this.friction = 0.84F;
                break;
            }
            case PURPLE: {
                this.lifetime = 16 + this.random.nextInt(10);
                size = 0.42F + this.random.nextFloat() * 0.25F;
                this.friction = 0.94F;
                break;
            }
            case PURPLE_TRAIL: {
                this.lifetime = 8 + this.random.nextInt(4);
                size = 0.3F;
                this.xd = 0; this.yd = 0; this.zd = 0;
                this.baseAlpha = 0.6F;
                break;
            }
            case VOID_STAR: {
                this.lifetime = 30 + this.random.nextInt(40);
                size = 0.08F + this.random.nextFloat() * 0.16F;
                this.xd = 0; this.yd = 0; this.zd = 0;
                this.roll = this.random.nextFloat() * Mth.HALF_PI;
                this.oRoll = this.roll;
                break;
            }
            case SHRINE_SLASH: {
                this.lifetime = 4 + this.random.nextInt(4);
                size = 0.5F + this.random.nextFloat() * 0.9F;
                this.xd = 0; this.yd = 0; this.zd = 0;
                this.roll = this.random.nextFloat() * Mth.TWO_PI;
                this.oRoll = this.roll;
                break;
            }
            case SHRINE_BLOOD: {
                this.lifetime = 24 + this.random.nextInt(20);
                size = 0.07F + this.random.nextFloat() * 0.06F;
                this.gravity = 1.0F;
                this.hasPhysics = true;
                this.emissive = false;
                this.animated = false;
                this.xd *= 0.6D; this.zd *= 0.6D;
                this.addRandomVelocity(0.04D);
                break;
            }
            case FUGA_FLAME: {
                this.lifetime = 18 + this.random.nextInt(14);
                size = 0.22F + this.random.nextFloat() * 0.2F;
                this.addRandomVelocity(0.03D);
                this.yd += 0.03D + this.random.nextDouble() * 0.04D;
                this.friction = 0.93F;
                this.roll = (this.random.nextFloat() - 0.5F) * 0.6F;
                this.oRoll = this.roll;
                break;
            }
            case BLACK_FLASH: {
                this.lifetime = 6 + this.random.nextInt(7);
                size = 0.22F + this.random.nextFloat() * 0.3F;
                this.addRandomVelocity(0.25D);
                this.roll = this.random.nextFloat() * Mth.TWO_PI;
                this.oRoll = this.roll;
                break;
            }
            case ENERGY: {
                this.lifetime = 20 + this.random.nextInt(16);
                size = 0.14F + this.random.nextFloat() * 0.14F;
                this.yd += 0.035D + this.random.nextDouble() * 0.035D;
                this.xd *= 0.4D; this.zd *= 0.4D;
                break;
            }
            case HEAL: {
                this.lifetime = 18 + this.random.nextInt(14);
                size = 0.08F + this.random.nextFloat() * 0.07F;
                this.yd += 0.045D + this.random.nextDouble() * 0.03D;
                this.xd *= 0.3D; this.zd *= 0.3D;
                break;
            }
            case INFINITY: {
                this.lifetime = 16 + this.random.nextInt(12);
                size = 0.18F + this.random.nextFloat() * 0.14F;
                this.xd *= 0.05D; this.yd *= 0.05D; this.zd *= 0.05D;
                this.roll = this.random.nextInt(6) * (Mth.PI / 3.0F);
                this.oRoll = this.roll;
                break;
            }
            case SLASH: {
                this.lifetime = 4 + this.random.nextInt(3);
                size = 0.3F + this.random.nextFloat() * 0.25F;
                double h = Math.sqrt(xd * xd + zd * zd);
                // direcional: inclina o risco conforme o movimento (ou aleatório se parado)
                this.roll = (h + Math.abs(yd)) < 1.0E-4D ? this.random.nextFloat() * Mth.TWO_PI : (float) Math.atan2(yd, h) + (this.random.nextFloat() - 0.5F) * 0.3F;
                this.oRoll = this.roll;
                this.friction = 0.9F;
                break;
            }
            case SIMPLE_DOMAIN: {
                this.lifetime = 22 + this.random.nextInt(14);
                size = 0.05F + this.random.nextFloat() * 0.04F;
                this.yd = 0.0D;
                this.xd *= 0.5D; this.zd *= 0.5D;
                this.addHorizontalVelocity(0.02D);
                this.cy = y;
                this.animated = false;
                this.setSprite(sprites.get(this.random));
                break;
            }
            case AMPLIFICATION: {
                this.lifetime = 14 + this.random.nextInt(12);
                size = 0.1F + this.random.nextFloat() * 0.12F;
                this.addRandomVelocity(0.015D);
                this.yd += 0.015D;
                this.baseAlpha = 0.85F;
                break;
            }
            case VEIL: {
                this.lifetime = 26 + this.random.nextInt(20);
                size = 0.1F + this.random.nextFloat() * 0.08F;
                this.xd *= 0.1D; this.zd *= 0.1D;
                this.yd = -0.06D - this.random.nextDouble() * 0.05D;
                this.emissive = false;
                this.animated = false;
                this.setSprite(sprites.get(this.random));
                this.baseAlpha = 0.92F;
                break;
            }
            case SENSE: {
                this.lifetime = 24 + this.random.nextInt(12);
                size = 0.07F + this.random.nextFloat() * 0.05F;
                this.xd = 0; this.yd = 0; this.zd = 0;
                break;
            }
            case IMPACT: {
                this.lifetime = 16 + this.random.nextInt(16);
                size = 0.07F + this.random.nextFloat() * 0.09F;
                this.addRandomVelocity(0.16D);
                this.yd += 0.14D + this.random.nextDouble() * 0.16D;
                this.gravity = 1.0F;
                this.hasPhysics = true;
                this.emissive = false;
                this.animated = false;
                this.setSprite(sprites.get(this.random));
                this.spin = (this.random.nextFloat() - 0.5F) * 0.9F;
                break;
            }
            case AWAKEN:
            default: {
                this.lifetime = 14 + this.random.nextInt(12);
                size = 0.09F + this.random.nextFloat() * 0.09F;
                this.xd *= 0.4D; this.zd *= 0.4D;
                this.addRandomVelocity(0.02D);
                this.yd += 0.08D + this.random.nextDouble() * 0.06D;
                break;
            }
        }
        this.baseSize = size;
        this.quadSize = size;
        this.alpha = this.baseAlpha;
        if (this.animated) this.setSpriteFromAge(sprites);
        this.applyVisual(0.0F);
    }

    private void addRandomVelocity(double speed) {
        double dx = this.random.nextGaussian(), dy = this.random.nextGaussian(), dz = this.random.nextGaussian();
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1.0E-4D) return;
        this.xd += dx / len * speed;
        this.yd += dy / len * speed;
        this.zd += dz / len * speed;
    }

    private void addHorizontalVelocity(double speed) {
        float a = this.random.nextFloat() * Mth.TWO_PI;
        this.xd += Mth.cos(a) * speed;
        this.zd += Mth.sin(a) * speed;
    }

    private void placeOnSpiral(float p) {
        double r = this.radius0 * Math.pow(1.0D - p, 1.6D);
        double c = Math.cos(this.angle), s = Math.sin(this.angle);
        this.setPos(this.cx + r * (c * this.ux + s * this.vx), this.cy + r * (c * this.uy + s * this.vy),
                this.cz + r * (c * this.uz + s * this.vz));
    }

    /** tamanho/alpha/cor em função do progresso 0..1 */
    private void applyVisual(float p) {
        float t = this.age + this.phase;
        switch (this.kind) {
            case BLUE:
                this.quadSize = this.baseSize * (1.0F - 0.8F * p);
                this.alpha = Math.min(1.0F, p * 6.0F);
                break;
            case RED:
                this.quadSize = this.baseSize * (1.0F - 0.6F * p) * (0.8F + 0.4F * this.random.nextFloat());
                this.alpha = (this.random.nextFloat() < 0.15F ? 0.35F : 1.0F) * (1.0F - p * p);
                break;
            case PURPLE:
                this.quadSize = this.baseSize * (1.0F + 0.18F * Mth.sin(t * 1.3F)) * (1.0F - 0.35F * p);
                this.alpha = 1.0F - p * p * p;
                break;
            case PURPLE_TRAIL:
                this.quadSize = this.baseSize * (1.0F - p);
                this.alpha = this.baseAlpha * (1.0F - p);
                break;
            case VOID_STAR: {
                float tw = 0.55F + 0.45F * Mth.sin(t * 0.9F);
                float fade = Math.min(1.0F, Math.min(p * 8.0F, (1.0F - p) * 4.0F));
                this.quadSize = this.baseSize * (0.6F + 0.4F * tw);
                this.alpha = Mth.clamp(tw * fade, 0.0F, 1.0F);
                break;
            }
            case SHRINE_SLASH:
                this.quadSize = this.baseSize * Math.min(1.0F, 0.45F + p * 2.5F);
                this.alpha = p < 0.4F ? 1.0F : Math.max(0.0F, 1.0F - (p - 0.4F) / 0.6F);
                break;
            case FUGA_FLAME:
                this.quadSize = this.baseSize * (0.7F + 1.1F * p);
                this.alpha = p < 0.7F ? 1.0F : Math.max(0.0F, (1.0F - p) / 0.3F) * 0.8F;
                this.emissive = p < 0.7F;
                break;
            case BLACK_FLASH:
                this.quadSize = this.baseSize * (0.7F + 0.6F * this.random.nextFloat());
                this.alpha = 1.0F - p * p;
                break;
            case ENERGY:
                this.quadSize = this.baseSize * (1.0F + 0.5F * p);
                this.alpha = Math.min(1.0F, Math.min(p * 5.0F, (1.0F - p) * 2.0F)) * 0.85F;
                break;
            case HEAL:
                this.quadSize = this.baseSize * (0.8F + 0.3F * Mth.sin(t * 0.8F));
                this.alpha = Math.min(1.0F, (1.0F - p) * 2.5F);
                break;
            case INFINITY: {
                float pulse = 0.5F + 0.5F * Mth.sin(t * 0.6F);
                this.quadSize = this.baseSize * (0.85F + 0.3F * pulse);
                this.alpha = Math.min(1.0F, Math.min(p * 6.0F, (1.0F - p) * 3.0F)) * (0.55F + 0.45F * pulse);
                break;
            }
            case SLASH:
                this.quadSize = this.baseSize * (1.0F + 0.5F * p);
                this.alpha = 1.0F - p;
                break;
            case SIMPLE_DOMAIN:
                this.alpha = Math.min(1.0F, Math.min(p * 5.0F, (1.0F - p) * 3.0F));
                break;
            case AMPLIFICATION:
                this.quadSize = this.baseSize * (1.0F + 0.2F * Mth.sin(t * 1.1F)) * (p > 0.85F ? 1.5F : 1.0F);
                this.alpha = this.baseAlpha * (p > 0.85F ? (1.0F - p) / 0.15F : 1.0F);
                break;
            case VEIL:
                this.alpha = this.baseAlpha * Math.min(1.0F, (1.0F - p) * 3.0F);
                break;
            case SENSE: {
                float pulse = 0.5F + 0.5F * Mth.sin(p * Mth.TWO_PI * 3.0F - Mth.HALF_PI);
                this.quadSize = this.baseSize * (0.6F + 0.9F * pulse);
                this.alpha = (0.4F + 0.6F * pulse) * Math.min(1.0F, (1.0F - p) * 3.0F);
                break;
            }
            case IMPACT:
                this.alpha = Math.min(1.0F, (1.0F - p) * 3.0F);
                break;
            case AWAKEN:
                this.quadSize = this.baseSize * (0.7F + 0.5F * Mth.sin(t * 1.4F) * Mth.sin(t * 1.4F));
                this.alpha = 1.0F - p * p;
                break;
            default:
                break;
        }
    }

    @Override
    public void tick() {
        this.xo = this.x;
        this.yo = this.y;
        this.zo = this.z;
        this.oRoll = this.roll;
        if (this.age++ >= this.lifetime) {
            this.remove();
            return;
        }
        float p = Mth.clamp((float) this.age / (float) this.lifetime, 0.0F, 1.0F);
        switch (this.kind) {
            case BLUE:
                // espirala para dentro do ponto de origem (que pode derivar com a velocidade recebida)
                this.cx += this.xd; this.cy += this.yd; this.cz += this.zd;
                this.angle += this.angleSpeed * (1.0F + 2.0F * p);
                this.placeOnSpiral(p);
                break;
            case PURPLE:
                this.move(this.xd, this.yd, this.zd);
                this.xd *= this.friction; this.yd *= this.friction; this.zd *= this.friction;
                if ((this.age & 1) == 0) this.spawnTrail();
                break;
            case BLACK_FLASH:
                // zig-zag: a cada 2 ticks troca bruscamente de direção
                if ((this.age & 1) == 0) {
                    double sp = Math.sqrt(this.xd * this.xd + this.yd * this.yd + this.zd * this.zd);
                    if (sp < 0.12D) sp = 0.12D;
                    this.xd = 0; this.yd = 0; this.zd = 0;
                    this.addRandomVelocity(sp * 1.1D);
                    this.roll = this.random.nextFloat() * Mth.TWO_PI;
                    this.oRoll = this.roll;
                }
                this.move(this.xd, this.yd, this.zd);
                break;
            case ENERGY:
                this.move(this.xd + Math.sin((this.age + this.phase) * 0.45D) * 0.012D, this.yd,
                        this.zd + Math.cos((this.age + this.phase) * 0.45D) * 0.012D);
                this.yd *= 0.97D;
                break;
            case HEAL:
                this.move(this.xd + Math.sin((this.age + this.phase) * 0.3D) * 0.006D, this.yd, this.zd);
                this.yd *= 0.96D;
                break;
            case FUGA_FLAME:
                this.yd += 0.004D;
                this.move(this.xd, this.yd, this.zd);
                this.xd *= this.friction; this.yd *= this.friction; this.zd *= this.friction;
                break;
            case SIMPLE_DOMAIN:
                this.move(this.xd, 0.0D, this.zd);
                this.setPos(this.x, this.cy + 0.02D + Math.sin((this.age + this.phase) * 0.5D) * 0.015D, this.z);
                break;
            case VEIL:
                this.yd -= 0.003D;
                this.move(this.xd, this.yd, this.zd);
                break;
            case AWAKEN:
                this.yd += 0.006D;
                this.move(this.xd, this.yd, this.zd);
                this.xd *= 0.9D; this.zd *= 0.9D;
                break;
            case SHRINE_BLOOD:
            case IMPACT:
                this.yd -= 0.04D * this.gravity;
                this.move(this.xd, this.yd, this.zd);
                this.xd *= 0.98D; this.yd *= 0.98D; this.zd *= 0.98D;
                if (this.onGround) {
                    this.xd *= 0.6D; this.zd *= 0.6D;
                    this.spin = 0.0F;
                    if (this.kind == SHRINE_BLOOD && this.age < this.lifetime - 6) this.age = this.lifetime - 6;
                } else {
                    this.roll += this.spin;
                }
                break;
            case VOID_STAR:
            case SHRINE_SLASH:
            case SENSE:
            case PURPLE_TRAIL:
                break; // parados
            default:
                this.move(this.xd, this.yd, this.zd);
                this.xd *= this.friction; this.yd *= this.friction; this.zd *= this.friction;
                break;
        }
        this.applyVisual(p);
        if (this.animated) this.setSpriteFromAge(this.sprites);
    }

    private void spawnTrail() {
        try {
            JJKParticle trail = new JJKParticle(this.level, this.x, this.y, this.z, 0, 0, 0, this.sprites, PURPLE_TRAIL);
            Minecraft.getInstance().particleEngine.add(trail);
        } catch (Throwable ignored) {
            // rastro é só enfeite: nunca derruba o tick de partículas
        }
    }

    @Override
    public SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }

    // Emissivo: os dois nomes possíveis do hook de luz (1.21.x getLightColor / 26.x getLightCoords) — sem @Override de propósito.
    public int getLightColor(float partialTick) {
        return this.emissive ? FULL_BRIGHT : this.worldLight();
    }

    public int getLightCoords(float partialTick) {
        return this.emissive ? FULL_BRIGHT : this.worldLight();
    }

    private int worldLight() {
        try {
            net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(this.x, this.y, this.z);
            int block = this.level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos);
            int sky = this.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos);
            return (sky << 20) | (block << 4);
        } catch (Throwable t) {
            return FULL_BRIGHT;
        }
    }
}
