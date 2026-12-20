package ru.yandex.practicum;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WordleTest {
    private final PrintWriter log = new PrintWriter(System.out, true);
    private final PrintStream originalOut = System.out;
    private final ByteArrayOutputStream screen = new ByteArrayOutputStream();
    private WordleGame game;

    @BeforeEach
    void startGame() {
        System.setOut(new PrintStream(screen, true, StandardCharsets.UTF_8));
        WordleDictionary dictionary = new WordleDictionary(List.of("герой", "гонец"), log);
        game = new WordleGame(dictionary, "герой", log);
    }

    @AfterEach
    void restoreConsole() {
        System.setOut(originalOut);
    }

    private void play(String input) throws IOException {
        Wordle.play(game, false, new BufferedReader(new StringReader(input)));
    }

    private String screenText() {
        return screen.toString(StandardCharsets.UTF_8);
    }

    @Test
    void retriesInvalidInputAndStopsAfterWin() throws IOException {
        play("кот\napple\nабвгд\n ГОНЕЦ \nГеРоЙ\nгонец\n");
        String text = screenText();
        assertTrue(text.contains("пяти русских букв"));
        assertTrue(text.contains("нет в словаре"));
        assertTrue(text.contains("+^-^-"));
        assertTrue(text.contains("+++++"));
        assertTrue(text.contains("Слово угадано!"));
        assertTrue(text.contains("Загаданное слово: герой"));
        assertEquals(2, game.getSteps());
        assertTrue(game.isWon());
    }

    @Test
    void hintIsFreeAndEnterPlaysOneMove() throws IOException {
        play("гонец\n ? \n?\n\n");
        String text = screenText();
        assertTrue(text.contains("Подсказка: герой"));
        assertTrue(text.contains("Все подходящие слова уже показаны"));
        assertTrue(game.isWon());
        assertEquals(2, game.getSteps());
    }

    @Test
    void stopsAfterSixMissesEvenWithCorrectSeventhLine() throws IOException {
        play("гонец\n".repeat(6) + "герой\n");
        assertEquals(6, game.getSteps());
        assertFalse(game.isWon());
        assertTrue(screenText().contains("Попытки закончились."));
        assertTrue(screenText().contains("Загаданное слово: герой"));
    }

    @Test
    void endOfInputInterruptsAnUnfinishedGame() throws IOException {
        play("гонец\n");
        assertEquals(1, game.getSteps());
        assertFalse(game.isOver());
        assertTrue(screenText().contains("Игра прервана."));
        assertFalse(screenText().contains("Попытки закончились."));
    }

    @Test
    void autoModeLoadsSpecifiedFileAndNeedsNoInput(@TempDir Path directory) throws IOException {
        Path file = directory.resolve("words.txt");
        Files.writeString(file, "ТЁРКА\n");
        Wordle.run(new String[]{"--auto", file.toString()}, log);
        assertTrue(screenText().contains("Слово угадано!"));
        assertTrue(screenText().contains("Загаданное слово: терка"));
    }

    @Test
    void missingDictionaryDoesNotExposeStackTraceToPlayer(@TempDir Path directory) {
        Path missing = directory.resolve("missing.txt");
        Wordle.run(new String[]{missing.toString()}, log);
        assertEquals("Не удалось продолжить игру. Подробности в wordle.log.", screenText().strip());
    }
}
