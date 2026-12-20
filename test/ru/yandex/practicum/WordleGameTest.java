package ru.yandex.practicum;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.PrintWriter;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class WordleGameTest {
    private static final PrintWriter LOG = new PrintWriter(System.out, true);
    private static WordleDictionary dictionary;
    private WordleGame game;

    @BeforeAll
    static void prepareDictionary() {
        dictionary = new WordleDictionary(List.of("герой", "гонец", "касса", "маска", "тёрка"), LOG);
    }

    @BeforeEach
    void startGame() {
        game = new WordleGame(dictionary, "герой", LOG);
    }

    @Test
    void startsWithRandomDictionaryWordAndSixAttempts() {
        WordleGame randomGame = new WordleGame(dictionary, LOG);
        assertTrue(dictionary.contains(randomGame.getAnswer()));
        assertEquals(6, WordleGame.MAX_STEPS);
        assertEquals(0, randomGame.getSteps());
        assertFalse(randomGame.isOver());
        assertFalse(randomGame.isWon());
    }

    @Test
    void rejectsAnswerOutsideDictionary() {
        assertThrows(IllegalArgumentException.class, () -> new WordleGame(dictionary, "слово", LOG));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "  ", "кот", "барабан", "apple", "кoшка", "сл0во", "ко-ка", "ко ка"})
    void malformedInputDoesNotSpendAnAttempt(String input) {
        assertThrows(WordleGame.InvalidWordFormat.class, () -> game.guess(input));
        assertEquals(0, game.getSteps());
        assertFalse(game.isOver());
    }

    @Test
    void unknownWordDoesNotChangeProgress() throws Exception {
        assertEquals("+^-^-", game.guess("ГОНЕЦ"));
        assertThrows(WordleGame.WordNotFoundInDictionary.class, () -> game.guess("абвгд"));
        assertEquals("герой", game.suggestWord());
        assertEquals(1, game.getSteps());
    }

    @Test
    void equivalentSpellingsCountAsAWin() throws Exception {
        WordleGame round = new WordleGame(dictionary, "ТЁРКА", LOG);
        assertEquals("терка", round.getAnswer());
        assertEquals("+++++", round.guess("  ТеРкА "));
        assertTrue(round.isWon());
        assertTrue(round.isOver());
        assertThrows(IllegalStateException.class, () -> round.guess("терка"));
        assertThrows(IllegalStateException.class, round::chooseComputerMove);
        assertThrows(IllegalStateException.class, round::suggestWord);
    }

    @ParameterizedTest
    @CsvSource({
            "гонец, герой, +^-^-",
            "герой, герой, +++++",
            "касса, герой, -----",
            "касса, маска, ^++-+",
            "масса, чайка, -+--+",
            "осень, песня, -^^+-",
            "банка, кабан, ^+^^^"
    })
    void marksExactPositionsBeforeConsumingMisplacedLetters(String guess, String target, String expected) {
        assertEquals(expected, WordleGame.compare(guess, target));
    }

    @Test
    void hintsRespectAllPreviousGuesses() throws Exception {
        WordleDictionary words = new WordleDictionary(List.of("маска", "ложка", "кошка", "мошка"), LOG);
        WordleGame round = new WordleGame(words, "кошка", LOG);
        assertEquals("---++", round.guess("маска"));
        assertEquals("-+-++", round.guess("ложка"));
        assertEquals("кошка", round.suggestWord());
        assertEquals(2, round.getSteps());
    }

    @Test
    void repeatedLetterWithOneMissDoesNotEliminateTheAnswer() throws Exception {
        WordleGame round = new WordleGame(dictionary, "маска", LOG);
        assertEquals("^++-+", round.guess("касса"));
        assertEquals("маска", round.suggestWord());
        assertEquals("маска", round.chooseComputerMove());
    }

    @Test
    void hintsDoNotRepeatOrRemoveTheSolution() throws Exception {
        Set<String> hints = new HashSet<>();
        for (int i = 0; i < dictionary.getWords().size(); i++) {
            assertTrue(hints.add(game.suggestWord()));
        }
        assertEquals(Set.copyOf(dictionary.getWords()), hints);
        assertThrows(WordleGame.NoMoreHints.class, game::suggestWord);
        assertEquals(0, game.getSteps());
        assertEquals("+++++", game.guess("герой"));
    }

    @Test
    void computerMovesAgreeWithEveryPreviousMark() throws Exception {
        WordleDictionary words = new WordleDictionary(List.of(
                "касса", "масса", "маска", "каска", "краса", "кошка", "мошка", "ложка"), LOG);
        for (String answer : words.getWords()) {
            WordleGame round = new WordleGame(words, answer, LOG);
            Set<String> guesses = new HashSet<>();
            while (!round.isOver()) {
                String next = round.chooseComputerMove();
                for (String previous : guesses) {
                    assertEquals(WordleGame.compare(previous, answer), WordleGame.compare(previous, next));
                }
                assertTrue(guesses.add(next));
                round.guess(next);
            }
            assertTrue(round.isWon(), answer);
        }
    }

    @Test
    void openingMoveIsAvailableEvenWithoutDefaultWord() {
        assertTrue(dictionary.contains(game.chooseComputerMove()));
        assertEquals(0, game.getSteps());
    }

    @Test
    void computerPrefersMoveThatDistinguishesTheRemainingAnswers() throws Exception {
        WordleDictionary words = new WordleDictionary(
                List.of("венец", "ложка", "кошка", "мошка", "маска"), LOG);
        WordleGame round = new WordleGame(words, "мошка", LOG);
        assertEquals("-----", round.guess("венец"));

        // "ложка" даёт одинаковые отметки для "кошка" и "мошка"
        String move = round.chooseComputerMove();
        Set<String> patterns = new HashSet<>();
        for (String target : List.of("ложка", "кошка", "мошка", "маска")) {
            patterns.add(WordleGame.compare(move, target));
        }
        assertEquals(4, patterns.size());
        assertEquals(1, round.getSteps());
    }

    @Test
    void openingMoveOnFullDictionaryDoesNotDependOnSecretAnswer() throws IOException {
        WordleDictionary words = new WordleDictionaryLoader(LOG).load("words_ru.txt");
        WordleGame first = new WordleGame(words, "герой", LOG);
        WordleGame second = new WordleGame(words, "гонец", LOG);
        String opening = first.chooseComputerMove();
        assertTrue(words.contains(opening));
        assertEquals(opening, second.chooseComputerMove());
        assertEquals(0, first.getSteps());
    }

    @Test
    void sixthAttemptCanWin() throws Exception {
        for (int i = 0; i < 5; i++) {
            game.guess("гонец");
        }
        assertEquals("+++++", game.guess("герой"));
        assertEquals(6, game.getSteps());
        assertTrue(game.isWon());
        assertTrue(game.isOver());
    }

    @Test
    void stopAfterSixAttempts() throws Exception {
        for (int i = 0; i < 6; i++) {
            assertFalse(game.isOver());
            game.guess("гонец");
        }
        assertTrue(game.isOver());
        assertFalse(game.isWon());
        assertThrows(IllegalStateException.class, () -> game.guess("герой"));
        assertEquals(6, game.getSteps());
    }
}
