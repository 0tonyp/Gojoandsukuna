package jjk.client.fx;

import net.minecraft.client.renderer.entity.state.EntityRenderState;

/** Render state do {@code jjk:effect} (extraído uma vez por frame; o renderer só lê daqui). */
public class EffectRenderState extends EntityRenderState {
    public int kind;
    /** Tamanho (raio, para domínios/véu/círculos). */
    public float scale = 1f;
    /** Inclinação em graus (cortes). */
    public float roll;
    /** Idade em ticks, já com partialTick. */
    public float age;
    /** Vida total em ticks (>= 1). */
    public int maxLife = 20;
    public float yaw;
    public float pitch;
    /** Semente estável por entidade (variações pseudoaleatórias). */
    public int seed;
    /** Dono (para aura/efeitos que seguem alguém): deslocamento até os pés do dono e tamanho dele. */
    public boolean hasOwner;
    public float ownerDx, ownerDy, ownerDz;
    public float ownerHeight = 1.8f;
    public float ownerWidth = 0.6f;
}
