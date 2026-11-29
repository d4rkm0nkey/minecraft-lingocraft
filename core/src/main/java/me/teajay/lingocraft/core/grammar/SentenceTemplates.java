package me.teajay.lingocraft.core.grammar;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Sentences to practise with an item, in every language: "Sieh, dort ist eine Eichentür.", "Vedo una lana blu.",
 * "Gib mir einen Smaragd.". The command book shows them with explanations; {@link #TAKE} is also the voice command.
 */
public final class SentenceTemplates {
    /** How the item appears in the sentence. */
    public enum Form {
        /** "den Eichenstamm", "il tronco di quercia" */
        DEFINITE_ACCUSATIVE,
        /** "ein Eichenstamm", "un tronco di quercia" */
        INDEFINITE_NOMINATIVE,
        /** "einen Eichenstamm" */
        INDEFINITE_ACCUSATIVE
    }

    /**
     * @param id       name for translation keys: {@code lingocraft.command.<id>.template} and so on
     * @param form     article and case of the item
     * @param singular per language, {@code {}} stands for the item
     * @param plural   per language, used for plural names ("Eichenholzbretter"); missing languages use {@code singular}
     */
    public record Template(String id, Form form, Map<String, String> singular, Map<String, String> plural) {
    }

    public static final Template TAKE = new Template("take", Form.DEFINITE_ACCUSATIVE, Map.of(
            "en_us", "take {}", "de_de", "nimm {}", "fr_fr", "prends {}", "es_es", "toma {}", "it_it", "prendi {}"), Map.of());

    public static final Template LOOK = new Template("look", Form.INDEFINITE_NOMINATIVE, Map.of(
            "en_us", "Look, there is {}.", "de_de", "Sieh, dort ist {}.", "fr_fr", "Regarde, il y a {}.", "es_es", "Mira, hay {}.",
            "it_it", "Guarda, c'è {}."), Map.of(
            "en_us", "Look, there are {}.", "de_de", "Sieh, dort sind {}.", "it_it", "Guarda, ci sono {}."));

    public static final Template SEE = new Template("see", Form.INDEFINITE_ACCUSATIVE, Map.of(
            "en_us", "I see {}.", "de_de", "Ich sehe {}.", "fr_fr", "Je vois {}.", "es_es", "Veo {}.", "it_it", "Vedo {}."), Map.of());

    public static final Template GIVE = new Template("give", Form.INDEFINITE_ACCUSATIVE, Map.of(
            "en_us", "Give me {}.", "de_de", "Gib mir {}.", "fr_fr", "Donne-moi {}.", "es_es", "Dame {}.", "it_it", "Dammi {}."), Map.of());

    public static final List<Template> ALL = List.of(TAKE, LOOK, SEE, GIVE);

    private SentenceTemplates() {
    }

    /**
     * The sentence for an item.
     *
     * @param gender gender code of the name, null if unknown (then without article)
     * @param name   the item name in that language as the game shows it
     */
    public static Optional<String> sentence(Template template, String language, String gender, String name) {
        String pattern = template.singular().get(language);
        if (pattern == null) {
            return Optional.empty();
        }
        boolean mass = Countability.isMass(language, name);
        String effectiveGender = language.equals("en_us") ? "m" : gender;
        Optional<String> object = effectiveGender == null ? Optional.empty() : switch (template.form()) {
            case DEFINITE_ACCUSATIVE -> Articles.withArticle(language, effectiveGender, name, Articles.Case.ACCUSATIVE)
                    .map(text -> language.equals("en_us") ? text.toLowerCase(java.util.Locale.ROOT) : text);
            case INDEFINITE_NOMINATIVE -> Articles.withIndefiniteArticle(language, effectiveGender, name, Articles.Case.NOMINATIVE, mass);
            case INDEFINITE_ACCUSATIVE -> Articles.withIndefiniteArticle(language, effectiveGender, name, Articles.Case.ACCUSATIVE, mass);
        };
        boolean plural = effectiveGender != null && (effectiveGender.equals("p") || effectiveGender.equals("mp") || effectiveGender.equals("fp")
                || language.equals("en_us") && object.map(text -> text.startsWith("some ")).orElse(false));
        if (plural) {
            pattern = template.plural().getOrDefault(language, pattern);
        }
        return Optional.of(pattern.replace("{}", object.orElse(name)));
    }
}
