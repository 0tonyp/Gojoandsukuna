package jjk.technique;

/** Técnica liga/desliga: set ao alternar, tick a cada tick ligado. */
public interface ToggleAction {
    void set(TechniqueContext ctx, boolean on);

    default void tick(TechniqueContext ctx, int ticksOn) {}
}
