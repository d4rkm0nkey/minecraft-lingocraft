package me.teajay.lingocraft.core.grammar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class SentenceTemplatesTest {
    private static final Map<String, SentenceTemplates.Template> TEMPLATES = Map.of(
            "take", SentenceTemplates.TAKE, "look", SentenceTemplates.LOOK, "see", SentenceTemplates.SEE, "give", SentenceTemplates.GIVE);

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            look | de_de | f  | Eichenholztür            | Sieh, dort ist eine Eichenholztür.
            see  | de_de | f  | Blaue Wolle              | Ich sehe eine blaue Wolle.
            give | de_de | m  | Smaragd                  | Gib mir einen Smaragd.
            look | de_de | m  | Polierter Diorit         | Sieh, dort ist ein polierter Diorit.
            see  | de_de | m  | Polierter Diorit         | Ich sehe einen polierten Diorit.
            see  | de_de | n  | Blaues Glas              | Ich sehe ein blaues Glas.
            look | de_de | p  | Eichenholzbretter        | Sieh, dort sind Eichenholzbretter.
            see  | de_de | m  | Roter Sand               | Ich sehe roten Sand.
            look | de_de | m  | Roter Sand               | Sieh, dort ist roter Sand.
            give | de_de | f  | Seelenerde               | Gib mir Seelenerde.
            take | de_de | m  | Polierter Diorit         | nimm den polierten Diorit
            look | it_it | f  | Porta di quercia         | Guarda, c'è una porta di quercia.
            see  | it_it | f  | Lana blu                 | Vedo una lana blu.
            give | it_it | m  | Smeraldo                 | Dammi uno smeraldo.
            give | it_it | f  | Ascia di ferro           | Dammi un'ascia di ferro.
            give | it_it | m  | Arco                     | Dammi un arco.
            see  | it_it | mp | Mattoni di pietra        | Vedo dei mattoni di pietra.
            look | it_it | mp | Mattoni di pietra        | Guarda, ci sono dei mattoni di pietra.
            see  | it_it | mp | Stivali di cuoio         | Vedo degli stivali di cuoio.
            see  | it_it | fp | Scale di quercia         | Vedo delle scale di quercia.
            look | it_it | f  | Sabbia rossa             | Guarda, c'è della sabbia rossa.
            give | it_it | f  | Acqua                    | Dammi dell'acqua.
            look | fr_fr | f  | Porte en chêne           | Regarde, il y a une porte en chêne.
            see  | fr_fr | f  | Laine bleue              | Je vois une laine bleue.
            give | fr_fr | f  | Émeraude                 | Donne-moi une émeraude.
            see  | fr_fr | p  | Planches de chêne        | Je vois des planches de chêne.
            give | fr_fr | m  | Sable rouge              | Donne-moi du sable rouge.
            give | fr_fr | f  | Terre                    | Donne-moi de la terre.
            look | fr_fr | f  | Eau                      | Regarde, il y a de l'eau.
            look | es_es | f  | Puerta de roble          | Mira, hay una puerta de roble.
            see  | es_es | f  | Lana azul                | Veo una lana azul.
            give | es_es | f  | Esmeralda                | Dame una esmeralda.
            give | es_es | f  | Hacha de hierro          | Dame un hacha de hierro.
            see  | es_es | mp | Tablones de roble        | Veo unos tablones de roble.
            give | es_es | f  | Arena roja               | Dame arena roja.
            look | en_us | m  | Oak Door                 | Look, there is an oak door.
            see  | en_us | m  | Blue Wool                | I see a blue wool.
            give | en_us | m  | Emerald                  | Give me an emerald.
            look | en_us | m  | Oak Planks               | Look, there are some oak planks.
            give | en_us | m  | Red Sand                 | Give me red sand.
            see  | en_us | m  | TNT                      | I see a TNT.
            take | en_us | m  | Oak Log                  | take the oak log
            """)
    void buildsTheSentence(String template, String language, String gender, String name, String expected) {
        assertThat(SentenceTemplates.sentence(TEMPLATES.get(template), language, gender, name)).hasValue(expected);
    }

    @Test
    void withoutGenderTheNameStandsAlone() {
        assertThat(SentenceTemplates.sentence(SentenceTemplates.SEE, "es_es", null, "Generar aldeano")).hasValue("Veo Generar aldeano.");
    }

    @Test
    void decidesMassNounsByTheHead() {
        assertThat(Countability.isMass("de_de", "Seelensand")).isTrue();
        assertThat(Countability.isMass("de_de", "Sandstein")).isFalse();
        assertThat(Countability.isMass("fr_fr", "Bloc de neige")).isFalse();
        assertThat(Countability.isMass("fr_fr", "Neige")).isTrue();
        assertThat(Countability.isMass("en_us", "Snow Block")).isFalse();
        assertThat(Countability.isMass("en_us", "Red Sand")).isTrue();
    }
}
