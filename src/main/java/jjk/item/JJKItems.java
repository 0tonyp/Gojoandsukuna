package jjk.item;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import jjk.JJKIds;
import jjk.JJKMod;
import jjk.entity.JJKEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;

/** Itens do mod + aba criativa "Jujutsu". Campos preenchidos em {@link #init()} (chamado por JJKMod depois de JJKEntities). */
public final class JJKItems {
    private JJKItems() {}

    public static Item BLINDFOLD;
    public static Item FINGER;
    public static Item TALISMAN;
    public static Item GOJO_EGG;
    public static Item SUKUNA_EGG;
    public static Item DUMMY;
    public static CreativeModeTab TAB;

    private static boolean initialized;

    public static void init() {
        if (initialized) return;
        initialized = true;

        BLINDFOLD = register(JJKIds.ITEM_BLINDFOLD, p -> new BlindfoldItem(p.stacksTo(1).rarity(Rarity.EPIC)
                .component(DataComponents.LORE, lore("item.jjk.gojo_blindfold.tooltip", 3, ChatFormatting.AQUA))));
        FINGER = register(JJKIds.ITEM_FINGER, p -> new FingerItem(p.stacksTo(20).rarity(Rarity.RARE)
                .component(DataComponents.CONSUMABLE, Consumables.defaultFood().build()) // 1.6s = 32 ticks, sem FOOD → come sem fome
                .component(DataComponents.LORE, lore("item.jjk.sukuna_finger.tooltip", 3, ChatFormatting.RED))));
        TALISMAN = register(JJKIds.ITEM_TALISMAN, p -> new TalismanItem(p.stacksTo(16).rarity(Rarity.UNCOMMON)
                .component(DataComponents.LORE, lore("item.jjk.purification_talisman.tooltip", 2, ChatFormatting.YELLOW))));
        GOJO_EGG = register(JJKIds.ITEM_GOJO_EGG, p -> new SummonItem(p.stacksTo(64).rarity(Rarity.EPIC)
                .component(DataComponents.LORE, lore("item.jjk.gojo_spawn_egg.tooltip", 1, ChatFormatting.AQUA)),
                () -> JJKEntities.GOJO, false));
        SUKUNA_EGG = register(JJKIds.ITEM_SUKUNA_EGG, p -> new SummonItem(p.stacksTo(64).rarity(Rarity.EPIC)
                .component(DataComponents.LORE, lore("item.jjk.sukuna_spawn_egg.tooltip", 1, ChatFormatting.RED)),
                () -> JJKEntities.SUKUNA, false));
        DUMMY = register(JJKIds.ITEM_DUMMY, p -> new SummonItem(p.stacksTo(16)
                .component(DataComponents.LORE, lore("item.jjk.training_dummy.tooltip", 1, ChatFormatting.GRAY)),
                () -> JJKEntities.DUMMY, true));

        TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
                ResourceKey.create(Registries.CREATIVE_MODE_TAB, JJKIds.TAB_MAIN),
                CreativeModeTab.builder(CreativeModeTab.Row.TOP, 0)
                        .title(Component.translatable("itemGroup.jjk.main"))
                        .icon(() -> new ItemStack(FINGER))
                        .displayItems((params, output) -> {
                            output.accept(BLINDFOLD);
                            output.accept(FINGER);
                            output.accept(TALISMAN);
                            output.accept(DUMMY);
                            output.accept(GOJO_EGG);
                            output.accept(SUKUNA_EGG);
                        })
                        .build());

        JJKAdvancements.init();
        JJKMod.LOGGER.info(JJKIds.LOG + "itens registrados: " + JJKIds.ITEMS.length);
    }

    private static Item register(Identifier id, Function<Item.Properties, Item> factory) {
        ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, id);
        return Registry.register(BuiltInRegistries.ITEM, key, factory.apply(new Item.Properties().setId(key)));
    }

    /** Tooltip via componente LORE (linhas {@code <prefixo>1..n}); a última linha é a "lore" em itálico. */
    private static ItemLore lore(String keyPrefix, int lines, ChatFormatting color) {
        List<Component> out = new ArrayList<>();
        for (int i = 1; i <= lines; i++) {
            boolean flavor = lines > 1 && i == lines;
            Style style = Style.EMPTY.withItalic(flavor).withColor(flavor ? ChatFormatting.DARK_GRAY : color);
            out.add(Component.translatable(keyPrefix + i).setStyle(style));
        }
        return new ItemLore(out);
    }

    // ------------------------------------------------------------------ helpers do pacote
    /** Mensagem para o jogador (overlay = actionbar). */
    static void msg(ServerPlayer p, Component c, boolean overlay) {
        p.sendSystemMessage(c, overlay);
    }

    /** Título com argumentos só para o jogador (FX.title só aceita chaves sem argumentos). */
    static void title(ServerPlayer p, Component title, Component subtitle) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(8, 50, 16));
        if (subtitle != null) p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }
}
