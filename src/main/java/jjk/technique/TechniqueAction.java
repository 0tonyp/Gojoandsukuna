package jjk.technique;

/** Ação de técnica INSTANT/CHARGE. true = gastou (custo + cooldown aplicados pelo registro). */
@FunctionalInterface
public interface TechniqueAction {
    boolean run(TechniqueContext ctx);
}
