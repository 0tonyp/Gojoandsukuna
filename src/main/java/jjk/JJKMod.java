package jjk;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Entrada comum (servidor + cliente). A ordem abaixo é contrato: ver CONTRATO.md. */
public final class JJKMod implements ModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("JJK");

    @Override
    public void onInitialize() {
        step("config", jjk.core.JJKConfig::load);
        step("attachments", jjk.core.JJKAttachments::init);
        step("sons", jjk.registry.JJKSounds::init);
        step("particulas", jjk.registry.JJKParticles::init);
        step("entidades", jjk.entity.JJKEntities::init);
        step("itens", jjk.item.JJKItems::init);
        step("rede", jjk.core.JJKNetwork::init);
        step("tecnicas gerais", jjk.technique.general.GeneralTechniques::register);
        step("tecnicas gojo", jjk.technique.gojo.GojoTechniques::register);
        step("tecnicas sukuna", jjk.technique.sukuna.SukunaTechniques::register);
        step("eventos", jjk.core.JJKEvents::init);
        step("comandos", jjk.command.JJKCommands::init);
        step("loot", jjk.loot.JJKLoot::init);
        jjk.technique.TechniqueRegistry.logMissing();
        LOGGER.info(JJKIds.LOG + "Jujutsu — O Mais Forte vs O Rei das Maldições carregado.");
    }

    private static void step(String name, Runnable r) {
        try {
            r.run();
        } catch (Throwable t) {
            LOGGER.error(JJKIds.LOG + "falha ao iniciar: " + name, t);
            throw new RuntimeException(JJKIds.LOG + "falha ao iniciar: " + name, t);
        }
    }
}
