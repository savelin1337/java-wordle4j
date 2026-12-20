package ru.yandex.practicum;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class WordleDictionaryLoaderTest {
    @TempDir
    Path directory;
    private Path file;
    private WordleDictionaryLoader loader;

    @BeforeEach
    void prepareLoader() {
        loader = new WordleDictionaryLoader(new PrintWriter(System.out, true));
        file = directory.resolve("words.txt");
    }

    @Test
    void readsUtf8ThroughLastLineWithoutTrailingNewline() throws IOException {
        Files.writeString(file, "ТЁРКА\r\nтерка\nстол\nа-б-в\napple\nкошка", StandardCharsets.UTF_8);
        WordleDictionary loaded = loader.load(file.toString());
        assertEquals(List.of("терка", "кошка"), loaded.getWords());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", " \n\n", "кот\n12345\napple\n"})
    void rejectsFilesWithoutPlayableWords(String content) throws IOException {
        Files.writeString(file, content);
        assertThrows(IOException.class, () -> loader.load(file.toString()));
    }

    @Test
    void reportsMissingFile() {
        assertThrows(NoSuchFileException.class, () -> loader.load(file.toString()));
    }

    @Test
    void reportsInvalidUtf8() throws IOException {
        Files.write(file, new byte[]{(byte) 0xD0});
        assertThrows(java.nio.charset.MalformedInputException.class, () -> loader.load(file.toString()));
    }

    @Test
    void repeatedLoadDoesNotRetainOldWords() throws IOException {
        Files.writeString(file, "гонец");
        WordleDictionary first = loader.load(file.toString());
        Files.writeString(file, "герой");
        WordleDictionary second = loader.load(file.toString());
        assertEquals(List.of("гонец"), first.getWords());
        assertEquals(List.of("герой"), second.getWords());
    }
}
