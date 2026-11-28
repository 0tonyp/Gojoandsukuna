package jjk.datagen;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.CompletableFuture;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import jjk.JJKIds;
import jjk.JJKMod;
import net.fabricmc.fabric.api.datagen.v1.DataGeneratorEntrypoint;
import net.fabricmc.fabric.api.datagen.v1.FabricDataGenerator;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;

/**
 * Datagen do mod: receitas, loot, tags, advancements e lang (pt_br/en_us), registrados no pack do Fabric.
 * Gera exatamente o conteúdo dos JSONs escritos à mão em src/main/resources/data/jjk/** (ver {@link JJKDatagenData})
 * e o mesmo merge de {@code tools/merge_lang.py} para o lang. Ver decisoes/F2.md (por que providers de JSON direto).
 */
public final class JJKDatagen implements DataGeneratorEntrypoint {
    @Override
    public void onInitializeDataGenerator(FabricDataGenerator generator) {
        FabricDataGenerator.Pack pack = generator.createPack();
        pack.addProvider(out -> new JsonFiles(out, "JJK receitas", "jjk/recipe/"));
        pack.addProvider(out -> new JsonFiles(out, "JJK loot tables", "jjk/loot_table/"));
        pack.addProvider(out -> new JsonFiles(out, "JJK tags", "jjk/tags/"));
        pack.addProvider(out -> new JsonFiles(out, "JJK advancements", "jjk/advancement/"));
        pack.addProvider(out -> new Lang(out, "pt_br", "en_us"));
        pack.addProvider(out -> new Lang(out, "en_us", "pt_br"));
    }

    /** Escreve os JSONs de {@link JJKDatagenData#FILES} cujo caminho começa com o prefixo. */
    static final class JsonFiles implements DataProvider {
        private final PackOutput output;
        private final String name;
        private final String prefix;

        JsonFiles(PackOutput output, String name, String prefix) {
            this.output = output;
            this.name = name;
            this.prefix = prefix;
        }

        @Override
        public CompletableFuture<?> run(CachedOutput cache) {
            Path root = output.getOutputFolder(PackOutput.Target.DATA_PACK);
            List<CompletableFuture<?>> futures = new ArrayList<>();
            for (Map.Entry<String, String> e : JJKDatagenData.FILES.entrySet()) {
                if (!e.getKey().startsWith(prefix)) continue;
                JsonElement json = JsonParser.parseString(e.getValue());
                futures.add(DataProvider.saveStable(cache, json, root.resolve(e.getKey())));
            }
            return CompletableFuture.allOf(futures.toArray(new CompletableFuture<?>[0]));
        }

        @Override
        public String getName() {
            return name;
        }
    }

    /**
     * Lang: carrega todos os fragmentos {@code lang_src/<locale>/*.json} (os mesmos do merge_lang.py), ordena por chave e
     * completa as chaves que só existem na outra língua.
     */
    static final class Lang implements DataProvider {
        private final PackOutput output;
        private final String locale;
        private final String fallback;

        Lang(PackOutput output, String locale, String fallback) {
            this.output = output;
            this.locale = locale;
            this.fallback = fallback;
        }

        @Override
        public CompletableFuture<?> run(CachedOutput cache) {
            Path src = findLangSrc();
            if (src == null) {
                JJKMod.LOGGER.error(JJKIds.LOG + "datagen: pasta lang_src não encontrada; lang " + locale + " não gerado");
                return CompletableFuture.completedFuture(null);
            }
            TreeMap<String, String> merged = load(src.resolve(fallback));
            merged.putAll(load(src.resolve(locale))); // a própria língua vence; o fallback só preenche buracos
            JsonObject json = new JsonObject();
            for (Map.Entry<String, String> e : merged.entrySet()) json.addProperty(e.getKey(), e.getValue());
            Path target = output.getOutputFolder(PackOutput.Target.RESOURCE_PACK)
                    .resolve(JJKIds.MOD_ID).resolve("lang").resolve(locale + ".json");
            return DataProvider.saveStable(cache, json, target);
        }

        private static TreeMap<String, String> load(Path dir) {
            TreeMap<String, String> out = new TreeMap<>();
            if (!Files.isDirectory(dir)) return out;
            List<Path> files = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
                for (Path p : stream) files.add(p);
            } catch (IOException e) {
                JJKMod.LOGGER.error(JJKIds.LOG + "datagen: erro ao listar " + dir, e);
            }
            files.sort((a, b) -> a.getFileName().toString().compareTo(b.getFileName().toString()));
            for (Path file : files) {
                try {
                    JsonObject obj = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
                    for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
                        if (e.getValue().isJsonPrimitive()) out.put(e.getKey(), e.getValue().getAsString());
                    }
                } catch (Exception e) {
                    JJKMod.LOGGER.error(JJKIds.LOG + "datagen: fragmento de lang inválido: " + file, e);
                }
            }
            return out;
        }

        /** Sobe a partir do diretório de trabalho (ex.: build/datagen) até achar a pasta lang_src do projeto. */
        private static Path findLangSrc() {
            String override = System.getProperty("jjk.langSrc");
            if (override != null && Files.isDirectory(Path.of(override))) return Path.of(override);
            Path dir = Path.of("").toAbsolutePath();
            for (int i = 0; i < 8 && dir != null; i++, dir = dir.getParent()) {
                Path candidate = dir.resolve("lang_src");
                if (Files.isDirectory(candidate)) return candidate;
            }
            return null;
        }

        @Override
        public String getName() {
            return "JJK lang " + locale;
        }
    }
}
