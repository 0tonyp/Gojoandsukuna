package jjk.technique;

/** Técnica contínua: tick todo tick enquanto segura; false = parar. */
public interface ChannelAction {
    boolean tick(TechniqueContext ctx, int tick);

    default void end(TechniqueContext ctx, int ticks) {}
}
