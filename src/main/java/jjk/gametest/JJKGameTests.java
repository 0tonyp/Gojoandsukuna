package jjk.gametest;

import jjk.JJKIds;
import jjk.core.Combat;
import jjk.core.Domains;
import jjk.core.JJKData;
import jjk.item.JJKItems;
import jjk.logic.CharacterType;
import jjk.logic.DomainClash;
import jjk.logic.EnergyMath;
import jjk.logic.FingerProgression;
import jjk.logic.Specs;
import jjk.logic.TechniqueSpec;
import jjk.technique.TechniqueRegistry;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;

/**
 * GameTests do Fabric (entrypoint {@code fabric-gametest}). Rodar: {@code ./gradlew runGameTest -Pjjk_eula=true}.
 * Cada teste usa a estrutura vazia padrão do Fabric e mobs sem IA (os attachments valem para qualquer LivingEntity).
 * Falhas são sinalizadas com exceção (o framework marca o teste como falho e mostra a mensagem).
 */
public class JJKGameTests {
    private static final float EPS = 0.01f;

    private static void require(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("[JJK gametest] " + message);
    }

    private static void requireEq(float expected, float actual, String what) {
        require(Math.abs(expected - actual) <= EPS, what + ": esperado " + expected + ", veio " + actual);
    }

    /** Mob vanilla sem IA: não queima no sol, não anda, tem bastante vida. */
    private static Mob golem(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.IRON_GOLEM, new BlockPos(x, 1, z));
    }

    private static Mob husk(GameTestHelper helper, int x, int z) {
        return helper.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(x, 1, z));
    }

    // ------------------------------------------------------------------ 1. registro completo
    @GameTest
    public void todasAsTecnicasRegistradas(GameTestHelper helper) {
        require(Specs.ALL.size() == 60, "Specs.ALL deveria ter 60 técnicas, tem " + Specs.ALL.size());
        StringBuilder missing = new StringBuilder();
        for (TechniqueSpec s : Specs.ALL) {
            if (!TechniqueRegistry.has(s.id())) missing.append(s.id()).append(' ');
        }
        require(missing.length() == 0, "técnicas sem implementação registrada: " + missing);
        helper.succeed();
    }

    // ------------------------------------------------------------------ 2. transformação
    @GameTest
    public void transformacaoViaJJKData(GameTestHelper helper) {
        LivingEntity e = golem(helper, 2, 2);
        require(JJKData.character(e) == CharacterType.NONE, "mob novo deveria ser NONE");
        require(!JJKData.isJJK(e), "mob novo não deveria ser JJK");

        JJKData.setCharacter(e, CharacterType.GOJO);
        require(JJKData.character(e) == CharacterType.GOJO, "não virou Gojo");
        require(JJKData.isJJK(e), "isJJK falso depois de virar Gojo");
        requireEq(EnergyMath.maxEnergy(CharacterType.GOJO, 0), JJKData.maxEnergy(e), "energia máxima do Gojo");
        requireEq(JJKData.maxEnergy(e), JJKData.energy(e), "Gojo deveria começar com energia cheia");
        String[] gojo = Specs.defaultLoadout(CharacterType.GOJO);
        for (int i = 0; i < gojo.length; i++) {
            String got = JJKData.slot(e, i / 4, i % 4);
            require(gojo[i].equals(got), "loadout padrão do Gojo, slot " + i + ": esperado " + gojo[i] + ", veio " + got);
        }
        require(JJKData.unlocked(e, Specs.BLUE), "Gojo deveria ter o Azul");
        require(!JJKData.unlocked(e, Specs.DISMANTLE), "Gojo não deveria ter Desmantelar");

        JJKData.setCharacter(e, CharacterType.SUKUNA);
        require(JJKData.character(e) == CharacterType.SUKUNA, "não virou Sukuna");
        require(Specs.DISMANTLE.equals(JJKData.slot(e, 0, 0)), "loadout padrão do Sukuna não aplicado");
        require(!JJKData.unlocked(e, Specs.BLUE), "Sukuna não deveria ter o Azul");

        JJKData.reset(e);
        require(JJKData.character(e) == CharacterType.NONE, "reset não voltou ao normal");
        require(!JJKData.isJJK(e), "isJJK verdadeiro depois do reset");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 3. energia / drain
    @GameTest
    public void energiaEDrain(GameTestHelper helper) {
        LivingEntity e = golem(helper, 2, 2);
        JJKData.setCharacter(e, CharacterType.GOJO);
        float max = JJKData.maxEnergy(e);
        requireEq(1000f, max, "energia máxima");

        require(JJKData.drain(e, 100f), "drain(100) com energia cheia deveria funcionar");
        requireEq(max - 100f, JJKData.energy(e), "energia depois de drenar 100");

        require(!JJKData.drain(e, max * 5f), "drain maior que a energia deveria falhar");
        requireEq(max - 100f, JJKData.energy(e), "drain que falhou não deveria gastar energia");

        JJKData.addEnergy(e, 1_000_000f);
        requireEq(max, JJKData.energy(e), "addEnergy deveria limitar no máximo");
        JJKData.addEnergy(e, -1_000_000f);
        requireEq(0f, JJKData.energy(e), "addEnergy negativo deveria limitar em 0");

        JJKData.setEnergy(e, 10f);
        require(JJKData.drain(e, 10f), "drain exato deveria funcionar");
        requireEq(0f, JJKData.energy(e), "energia depois de zerar");
        require(JJKData.flag(e, JJKIds.FLAG_EXHAUSTED), "zerar a energia deveria ligar FLAG_EXHAUSTED");

        // regenera com o tempo (exausto regenera mais devagar, mas regenera)
        helper.runAfterDelay(40, () -> {
            require(JJKData.energy(e) > 0f, "energia deveria regenerar em 2 s (veio " + JJKData.energy(e) + ")");
            helper.succeed();
        });
    }

    // ------------------------------------------------------------------ 4. dedos liberam técnicas
    @GameTest
    public void dedosLiberamTecnicas(GameTestHelper helper) {
        LivingEntity e = golem(helper, 2, 2);
        JJKData.setCharacter(e, CharacterType.SUKUNA);
        for (int fingers = 0; fingers <= 20; fingers++) {
            JJKData.setFingers(e, fingers);
            require(JJKData.fingers(e) == fingers, "setFingers(" + fingers + ") não aplicou");
            requireEq(EnergyMath.maxEnergy(CharacterType.SUKUNA, fingers), JJKData.maxEnergy(e),
                    "energia máxima com " + fingers + " dedos");
            for (TechniqueSpec s : Specs.ALL) {
                boolean expected = FingerProgression.unlocked(s, CharacterType.SUKUNA, fingers, false);
                require(JJKData.unlocked(e, s.id()) == expected,
                        s.id() + " com " + fingers + " dedos: esperado liberada=" + expected);
            }
        }
        JJKData.setFingers(e, 99);
        require(JJKData.fingers(e) == 20, "dedos deveriam limitar em 20");

        JJKData.setFingers(e, 0);
        require(!JJKData.unlocked(e, Specs.WORLD_SLASH), "Corte do Mundo liberado sem dedos");
        JJKData.setUnlockAll(e, true);
        require(JJKData.unlocked(e, Specs.WORLD_SLASH), "unlockAll deveria liberar o Corte do Mundo");
        require(!JJKData.unlocked(e, Specs.BLUE), "unlockAll não deveria liberar técnica do Gojo para o Sukuna");
        JJKData.setUnlockAll(e, false);
        helper.succeed();
    }

    /** Comer o item Dedo do Sukuna de verdade (jogador falso). Não obrigatório: depende de como o item consome. */
    @GameTest(required = false)
    public void comerDedoAumentaContagem(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ServerLevel level = helper.getLevel();
        JJKData.setCharacter(player, CharacterType.SUKUNA);
        JJKData.setFingers(player, 0);
        require(!JJKData.unlocked(player, Specs.DISMANTLE), "Desmantelar liberado com 0 dedos");

        ItemStack finger = new ItemStack(JJKItems.FINGER);
        finger.finishUsingItem(level, player);
        require(JJKData.fingers(player) == 1, "comer 1 dedo deveria dar 1 dedo (veio " + JJKData.fingers(player) + ")");
        require(JJKData.unlocked(player, Specs.DISMANTLE), "1 dedo deveria liberar Desmantelar");
        require(!JJKData.unlocked(player, Specs.CLEAVE), "Clivar exige 3 dedos");

        new ItemStack(JJKItems.FINGER).finishUsingItem(level, player);
        new ItemStack(JJKItems.FINGER).finishUsingItem(level, player);
        require(JJKData.fingers(player) == 3, "3 dedos comidos (veio " + JJKData.fingers(player) + ")");
        require(JJKData.unlocked(player, Specs.CLEAVE), "3 dedos deveriam liberar Clivar");
        player.discard();
        helper.succeed();
    }

    // ------------------------------------------------------------------ 5. Infinito bloqueia dano de mob
    @GameTest
    public void infinitoBloqueiaDanoDeMob(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LivingEntity gojo = golem(helper, 2, 2);
        Mob attacker = husk(helper, 4, 2);
        JJKData.setCharacter(gojo, CharacterType.GOJO);
        JJKData.setFlag(gojo, JJKIds.FLAG_INFINITY, true);
        require(JJKData.flag(gojo, JJKIds.FLAG_INFINITY), "FLAG_INFINITY não ligou");
        float full = gojo.getHealth();

        // dano vanilla de mob (ServerLivingEntityEvents.ALLOW_DAMAGE)
        DamageSource bite = level.damageSources().mobAttack(attacker);
        gojo.hurtServer(level, bite, 6f);
        requireEq(full, gojo.getHealth(), "Infinito deveria bloquear o ataque do mob");

        // dano pelo helper do mod
        require(!Combat.hurt(attacker, gojo, 6f, Combat.MELEE), "Combat.hurt deveria ser bloqueado pelo Infinito");
        requireEq(full, gojo.getHealth(), "vida mudou mesmo com Combat.hurt bloqueado");

        // Corte do Mundo ignora o Infinito
        require(Combat.hurt(attacker, gojo, 6f, Combat.TECHNIQUE | Combat.IGNORE_INFINITY),
                "IGNORE_INFINITY deveria atravessar o Infinito");
        require(gojo.getHealth() < full, "IGNORE_INFINITY não causou dano");

        // Amplificação de Domínio do atacante atravessa o Infinito
        float before = gojo.getHealth();
        gojo.invulnerableTime = 0;
        JJKData.setCharacter(attacker, CharacterType.SUKUNA);
        JJKData.setFlag(attacker, JJKIds.FLAG_AMPLIFICATION, true);
        require(Combat.hurt(attacker, gojo, 6f, Combat.MELEE), "Amplificação deveria atravessar o Infinito");
        require(gojo.getHealth() < before, "golpe com Amplificação não causou dano");

        // sem Infinito o dano de mob entra normalmente
        JJKData.setFlag(attacker, JJKIds.FLAG_AMPLIFICATION, false);
        JJKData.setFlag(gojo, JJKIds.FLAG_INFINITY, false);
        gojo.invulnerableTime = 0;
        float before2 = gojo.getHealth();
        gojo.hurtServer(level, bite, 6f);
        require(gojo.getHealth() < before2, "sem Infinito o ataque do mob deveria causar dano");
        helper.succeed();
    }

    // ------------------------------------------------------------------ 6. domínio + choque
    @GameTest(maxTicks = 260)
    public void dominioAbreEChoqueTemPerdedor(GameTestHelper helper) {
        ServerLevel level = helper.getLevel();
        LivingEntity gojo = golem(helper, 2, 2);
        LivingEntity sukuna = golem(helper, 5, 5);
        JJKData.setCharacter(gojo, CharacterType.GOJO);
        JJKData.setCharacter(sukuna, CharacterType.SUKUNA);
        JJKData.setFingers(sukuna, 20);
        JJKData.setEnergy(sukuna, JJKData.maxEnergy(sukuna));
        // Gojo fraco: o choque tem que dar Sukuna pela regra pura
        JJKData.setEnergy(gojo, 150f);
        int expected = DomainClash.resolve(
                new DomainClash.Side(150f, 1.0f),
                new DomainClash.Side(JJKData.maxEnergy(sukuna), 0.5f + 20 * 0.03f));
        require(expected == 1, "regra pura deveria dar vitória do Sukuna, deu " + expected);

        require(!Domains.hasDomain(gojo), "Gojo já tinha domínio antes de abrir");
        boolean opened = Domains.open(gojo, JJKIds.DOMAIN_VOID, 8f, 400, (d, t) -> { }, () -> { });
        require(opened, "Domains.open do Gojo falhou");
        require(Domains.hasDomain(gojo), "hasDomain(gojo) falso depois de abrir");
        require(JJKData.flag(gojo, JJKIds.FLAG_DOMAIN), "FLAG_DOMAIN não ligou");
        Domains.DomainInstance at = Domains.at(level, sukuna.position());
        require(at != null && at.owner == gojo, "o domínio do Gojo deveria cobrir o Sukuna");
        require(at.type == JJKIds.DOMAIN_VOID, "tipo do domínio errado");
        require(at.victims().contains(sukuna), "Sukuna deveria ser vítima do domínio do Gojo");

        float sukunaBefore = JJKData.energy(sukuna);
        boolean second = Domains.open(sukuna, JJKIds.DOMAIN_SHRINE, 8f, 400, (d, t) -> { }, () -> { });
        require(second, "Domains.open do Sukuna (choque) falhou");

        // choque dura 3 s; 5 s depois o perdedor tem que ter estilhaçado
        helper.runAfterDelay(100, () -> {
            require(!Domains.hasDomain(gojo), "o domínio do Gojo (perdedor) deveria ter estilhaçado");
            require(Domains.hasDomain(sukuna), "o domínio do Sukuna (vencedor) deveria continuar aberto");
            require(!JJKData.flag(gojo, JJKIds.FLAG_DOMAIN), "FLAG_DOMAIN do perdedor deveria desligar");
            require(JJKData.energy(sukuna) < sukunaBefore, "o choque deveria drenar energia do vencedor");
            Domains.close(sukuna, false);
            require(!Domains.hasDomain(sukuna), "Domains.close não fechou");
            helper.succeed();
        });
    }
}
