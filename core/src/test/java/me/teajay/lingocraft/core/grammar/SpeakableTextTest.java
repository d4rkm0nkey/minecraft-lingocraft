package me.teajay.lingocraft.core.grammar;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

class SpeakableTextTest {
    @ParameterizedTest
    @CsvSource(delimiter = '|', textBlock = """
            toma = imperativo de «tomar» (tú); también: coge | toma, imperativo de tomar tú, también, coge
            nimm = Imperativ von „nehmen“, Akkusativ: den/die/das | nimm, Imperativ von nehmen, Akkusativ, den, die, das
            toma <objeto>                                     | toma objeto
            Mette l'oggetto in mano (tasto centrale).          | Mette l'oggetto in mano tasto centrale.
            Guarda, c'è una porta di quercia.                  | Guarda, c'è una porta di quercia.
            """)
    void makesTextSpeakable(String text, String expected) {
        assertThat(SpeakableText.of(text)).isEqualTo(expected);
    }
}
