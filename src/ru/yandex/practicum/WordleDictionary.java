package ru.yandex.practicum;

import java.io.PrintWriter;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

public class WordleDictionary {
    private static final Pattern WORD = Pattern.compile("[а-я]{5}");
    private final List<String> words;
    private final Set<String> index;

    WordleDictionary(Collection<String> lines, PrintWriter log) {
        index = new LinkedHashSet<>();
        for (String line : lines) {
            String word = normalize(line);
            if (isValid(word)) {
                index.add(word);
            }
        }
        words = List.copyOf(index);
        log.printf("Прочитано строк: %d, уникальных слов: %d%n", lines.size(), words.size());
    }

    static String normalize(String word) {
        return word.strip().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    static boolean isValid(String normalized) {
        return WORD.matcher(normalized).matches();
    }

    public boolean contains(String word) {
        return index.contains(normalize(word));
    }

    public List<String> getWords() {
        return words;
    }

    public String randomWord() {
        if (words.isEmpty()) {
            throw new IllegalStateException("Нельзя выбрать слово из пустого словаря");
        }
        return words.get(ThreadLocalRandom.current().nextInt(words.size()));
    }
}
