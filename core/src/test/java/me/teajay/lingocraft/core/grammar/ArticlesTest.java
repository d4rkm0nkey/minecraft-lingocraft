package me.teajay.lingocraft.core.grammar;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static me.teajay.lingocraft.core.grammar.Articles.Case.ACCUSATIVE;
import static me.teajay.lingocraft.core.grammar.Articles.Case.NOMINATIVE;
import static org.assertj.core.api.Assertions.assertThat;

class ArticlesTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            m | Eichenstamm                       | der Eichenstamm                   | den Eichenstamm
            f | Werkbank                          | die Werkbank                      | die Werkbank
            n | Glas                              | das Glas                          | das Glas
            p | Eichenholzbretter                 | die Eichenholzbretter             | die Eichenholzbretter
            m | Polierter Diorit                  | der polierte Diorit               | den polierten Diorit
            n | Braunes Glas                      | das braune Glas                   | das braune Glas
            n | Rohes Schweinefleisch             | das rohe Schweinefleisch          | das rohe Schweinefleisch
            f | Gewachste oxidierte Kupferfalltür | die gewachste oxidierte Kupferfalltür | die gewachste oxidierte Kupferfalltür
            m | Goldener Löwenzahn                | der goldene Löwenzahn             | den goldenen Löwenzahn
            n | Herz des Meeres                   | das Herz des Meeres               | das Herz des Meeres
            n | TNT                               | das TNT                           | das TNT
            """)
    void german(String gender, String name, String nominative, String accusative) {
        assertThat(Articles.withArticle("de_de", gender, name, NOMINATIVE)).hasValue(nominative);
        assertThat(Articles.withArticle("de_de", gender, name, ACCUSATIVE)).hasValue(accusative);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            fr_fr | f  | Bûche de chêne       | la bûche de chêne
            fr_fr | m  | Escalier en béton    | l'escalier en béton
            fr_fr | f  | Andésite             | l'andésite
            fr_fr | f  | Herbe                | l'herbe
            fr_fr | f  | Hache en fer         | la hache en fer
            fr_fr | m  | Harnais jaune        | le harnais jaune
            fr_fr | p  | Planches de chêne    | les planches de chêne
            fr_fr | f  | Grande foliogoutte   | la grande foliogoutte
            es_es | m  | Tronco de roble      | el tronco de roble
            es_es | f  | Mesa de trabajo      | la mesa de trabajo
            es_es | f  | Hacha de hierro      | el hacha de hierro
            es_es | f  | Agua                 | el agua
            es_es | mp | Tablones de roble    | los tablones de roble
            es_es | fp | Escaleras de piedra  | las escaleras de piedra
            it_it | m  | Tronco di quercia    | il tronco di quercia
            it_it | m  | Scudo                | lo scudo
            it_it | m  | Zucchero             | lo zucchero
            it_it | m  | Arco                 | l'arco
            it_it | f  | Ascia di ferro       | l'ascia di ferro
            it_it | f  | Pietra               | la pietra
            it_it | mp | Mattoni di pietra    | i mattoni di pietra
            it_it | mp | Stivali di cuoio     | gli stivali di cuoio
            it_it | fp | Scale di quercia     | le scale di quercia
            en_us | m  | Oak Log              | the Oak Log
            """)
    void romanceLanguages(String language, String gender, String name, String expected) {
        assertThat(Articles.withArticle(language, gender, name, NOMINATIVE)).hasValue(expected);
        assertThat(Articles.withArticle(language, gender, name, ACCUSATIVE)).hasValue(expected);
    }

    @Test
    void unknownGenderOrLanguageGivesNothing() {
        assertThat(Articles.withArticle("de_de", "x", "Stein", NOMINATIVE)).isEmpty();
        assertThat(Articles.withArticle("ja_jp", "m", "Stein", NOMINATIVE)).isEmpty();
        assertThat(Articles.withArticle("de_de", "m", "", NOMINATIVE)).isEmpty();
    }
}
