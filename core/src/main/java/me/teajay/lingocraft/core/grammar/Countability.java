package me.teajay.lingocraft.core.grammar;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Whether an item name is a material without a countable form ("Sand", "Wasser", "sabbia"): those take no indefinite
 * article ("Ich sehe roten Sand", "vedo della sabbia") instead of "einen Sand".
 * <p>
 * Decided by the head noun: in German the end of the compound ("Seelensand" is sand, "Sandstein" is a stone), in
 * English the last word, in French, Spanish and Italian the first word ("Bloc de neige" is a block).
 */
public final class Countability {
    private static final Map<String, Set<String>> MASS = Map.of(
            "de_de", Set.of("sand", "kies", "erde", "wasser", "lava", "schnee", "schlamm", "ton", "staub", "pulver", "mehl", "zucker",
                    "gras", "moos", "laub", "eis", "beton"),
            "en_us", Set.of("sand", "gravel", "dirt", "water", "lava", "snow", "mud", "clay", "dust", "powder", "gunpowder", "sugar",
                    "grass", "moss", "ice", "concrete"),
            "fr_fr", Set.of("sable", "gravier", "terre", "eau", "lave", "neige", "boue", "argile", "poudre", "sucre", "herbe", "mousse",
                    "glace", "poussière", "béton"),
            "es_es", Set.of("arena", "grava", "tierra", "agua", "lava", "nieve", "barro", "arcilla", "polvo", "pólvora", "azúcar", "hierba",
                    "musgo", "hielo", "cemento", "hormigón"),
            "it_it", Set.of("sabbia", "ghiaia", "terra", "acqua", "lava", "neve", "fango", "argilla", "polvere", "zucchero", "erba",
                    "muschio", "ghiaccio", "calcestruzzo", "cemento"));

    private Countability() {
    }

    public static boolean isMass(String language, String name) {
        Set<String> mass = MASS.get(language);
        if (mass == null || name.isBlank()) {
            return false;
        }
        List<String> words = Arrays.asList(name.toLowerCase(Locale.ROOT).split("[ \\-]+"));
        return switch (language) {
            case "de_de" -> {
                String head = words.get(Articles.germanHead(words));
                yield mass.stream().anyMatch(head::endsWith);
            }
            case "en_us" -> mass.contains(words.getLast());
            default -> mass.contains(words.getFirst().replaceAll("^[a-z]+'", ""));
        };
    }
}
