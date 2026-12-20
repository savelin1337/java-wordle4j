package ru.yandex.practicum;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.PrintWriter;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WordleDictionaryTest {
    private static final PrintWriter LOG = new PrintWriter(System.out, true);
    private static WordleDictionary dictionary;

    @BeforeAll
    static void prepareDictionary() {
        dictionary = new WordleDictionary(List.of(
                " ТЁРКА ", "терка", "кот", "кошка", "а-б-в", "apple", "домик!", "", "герой"), LOG);
    }

    @Test
    void keepsOnlyUniqueNormalizedRussianWords() {
        assertEquals(List.of("терка", "кошка", "герой"), dictionary.getWords());
    }

    @ParameterizedTest
    @ValueSource(strings = {"ТЁРКА", "  Терка ", "тёрка", "\tТеРкА\n"})
    void lookupNormalizesInput(String input) {
        assertEquals("терка", WordleDictionary.normalize(input));
        assertTrue(dictionary.contains(input));
    }

    @Test
    void rejectsUnknownWordsAndMixedAlphabets() {
        assertFalse(dictionary.contains("слово"));
        assertFalse(dictionary.contains("кoшка")); // англ. o
    }

    @Test
    void wordListCannotBeChangedFromOutside() {
        assertThrows(UnsupportedOperationException.class, () -> dictionary.getWords().clear());
        assertTrue(dictionary.contains("кошка"));
    }

    @Test
    void randomAnswerBelongsToDictionary() {
        assertTrue(dictionary.getWords().contains(dictionary.randomWord()));
    }

    @Test
    void cannotChooseAnAnswerWhenAllLinesWereFiltered() {
        WordleDictionary empty = new WordleDictionary(List.of("кот", "12345"), LOG);
        assertThrows(IllegalStateException.class, empty::randomWord);
    }
}
