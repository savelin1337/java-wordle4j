package ru.yandex.practicum;

import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public class WordleGame {
    public static final int MAX_STEPS = 6;
    private static final String FIRST_MOVE = "спорт";

    private final WordleDictionary dictionary;
    private final String answer;
    private final PrintWriter log;
    private List<String> candidates;
    private final Set<String> hints = new HashSet<>();
    private final List<String> guesses = new ArrayList<>();

    public WordleGame(WordleDictionary dictionary, PrintWriter log) {
        this(dictionary, dictionary.randomWord(), log);
    }

    WordleGame(WordleDictionary dictionary, String answer, PrintWriter log) {
        if (!dictionary.contains(answer)) {
            throw new IllegalArgumentException("Загаданного слова нет в словаре");
        }
        this.dictionary = dictionary;
        this.answer = WordleDictionary.normalize(answer);
        this.log = log;
        candidates = dictionary.getWords();
        log.println("Начало игры. Вариантов: " + candidates.size());
    }

    public String guess(String input) throws InvalidWordFormat, WordNotFoundInDictionary {
        ensureActive();
        String word = WordleDictionary.normalize(input);
        if (!WordleDictionary.isValid(word)) {
            throw new InvalidWordFormat();
        }
        if (!word.equals(answer) && !dictionary.contains(word)) {
            throw new WordNotFoundInDictionary();
        }

        String marks = compare(word, answer);
        guesses.add(word);
        filterCandidates(word, marks);
        log.printf("Ход %d: %s %s, осталось попыток: %d, вариантов: %d%n",
                getSteps(), word, marks, MAX_STEPS - getSteps(), candidates.size());
        return marks;
    }

    private void filterCandidates(String word, String marks) {
        // каждый оставшийся ответ должен давать те же отметки, что и загаданное слово
        List<String> matching = new ArrayList<>();
        for (String candidate : candidates) {
            if (compare(word, candidate).equals(marks)) {
                matching.add(candidate);
            }
        }
        if (!matching.contains(answer)) {
            throw new IllegalStateException("После фильтрации потерян правильный ответ");
        }
        candidates = matching;
    }

    static String compare(String word, String target) {
        StringBuilder marks = new StringBuilder("-----");
        char[] remaining = target.toCharArray();
        // резервируем все точные совпадения, в том числе у повторяющихся букв
        for (int i = 0; i < word.length(); i++) {
            if (word.charAt(i) == remaining[i]) {
                marks.setCharAt(i, '+');
                remaining[i] = ' ';
            }
        }
        for (int i = 0; i < word.length(); i++) {
            if (marks.charAt(i) == '+') {
                continue;
            }
            for (int j = 0; j < remaining.length; j++) {
                if (word.charAt(i) == remaining[j]) {
                    marks.setCharAt(i, '^');
                    remaining[j] = ' ';
                    break;
                }
            }
        }
        return marks.toString();
    }

    public String suggestWord() throws NoMoreHints {
        ensureActive();
        List<String> unseen = new ArrayList<>();
        for (String word : candidates) {
            if (!hints.contains(word)) {
                unseen.add(word);
            }
        }
        if (unseen.isEmpty()) {
            throw new NoMoreHints();
        }
        String hint = unseen.get(ThreadLocalRandom.current().nextInt(unseen.size()));
        hints.add(hint);
        log.println("Подсказка: " + hint);
        return hint;
    }

    public String chooseComputerMove() {
        ensureActive();
        // начинаем с пяти разных букв, не перебирая все пары слов в словаре
        if (guesses.isEmpty()) {
            return dictionary.contains(FIRST_MOVE) ? FIRST_MOVE : candidates.get(0);
        }

        // чем больше разных подсказок даёт ход, тем лучше он различает ответы
        String bestWord = candidates.get(0);
        int bestCount = 0;
        for (String word : candidates) {
            Set<String> patterns = new HashSet<>();
            for (String target : candidates) {
                patterns.add(compare(word, target));
            }
            if (patterns.size() > bestCount) {
                bestWord = word;
                bestCount = patterns.size();
            }
            if (bestCount == candidates.size()) {
                break;
            }
        }
        return bestWord;
    }

    private void ensureActive() {
        if (isOver()) {
            throw new IllegalStateException("Игра завершена");
        }
    }

    public boolean isOver() {
        return isWon() || getSteps() >= MAX_STEPS;
    }

    public boolean isWon() {
        return !guesses.isEmpty() && guesses.getLast().equals(answer);
    }

    public int getSteps() {
        return guesses.size();
    }

    public String getAnswer() {
        return answer;
    }

    public static class InvalidGuessException extends Exception {
        private InvalidGuessException(String message) {
            super(message);
        }
    }

    public static class InvalidWordFormat extends InvalidGuessException {
        public InvalidWordFormat() {
            super("Введите слово из пяти русских букв.");
        }
    }

    public static class WordNotFoundInDictionary extends InvalidGuessException {
        public WordNotFoundInDictionary() {
            super("Такого слова нет в словаре.");
        }
    }

    public static class NoMoreHints extends Exception {
        public NoMoreHints() {
            super("Все подходящие слова уже показаны. Введите слово или нажмите Enter.");
        }
    }
}
