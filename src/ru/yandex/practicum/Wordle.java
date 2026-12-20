package ru.yandex.practicum;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.PrintWriter;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;

public class Wordle {
    public static void main(String[] args) {
        try (PrintWriter log = new PrintWriter(Files.newBufferedWriter(Path.of("wordle.log"),
                StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND), true)) {
            run(args, log);
            if (log.checkError()) {
                System.out.println("Не удалось записать журнал игры.");
            }
        } catch (IOException | SecurityException e) {
            System.out.println("Не удалось открыть журнал игры.");
        }
    }

    static void run(String[] args, PrintWriter log) {
        try {
            log.println(LocalDateTime.now());
            boolean automatic = args.length > 0 && args[0].equals("--auto");
            int pathIndex = automatic ? 1 : 0;
            String fileName = args.length > pathIndex ? args[pathIndex] : "words_ru.txt";
            WordleDictionaryLoader loader = new WordleDictionaryLoader(log);
            WordleDictionary dictionary = loader.load(fileName);
            WordleGame game = new WordleGame(dictionary, log);

            Charset charset = System.console() == null ? StandardCharsets.UTF_8 : System.console().charset();
            BufferedReader input = new BufferedReader(new InputStreamReader(System.in, charset));
            play(game, automatic, input);
            log.printf("Конец игры. Ответ: %s, ходов: %d, победа: %b%n",
                    game.getAnswer(), game.getSteps(), game.isWon());
        } catch (Exception e) {
            e.printStackTrace(log);
            System.out.println("Не удалось продолжить игру. Подробности в wordle.log.");
        }
    }

    static void play(WordleGame game, boolean automatic, BufferedReader input) throws IOException {
        System.out.println("Пять букв · Шесть попыток");
        System.out.println("+ на месте, ^ на другой позиции, - совпадения нет.");
        if (!automatic) {
            System.out.println("Введите слово. Enter — ход компьютера, ? — подсказка без траты попытки.");
        }

        while (!game.isOver()) {
            String prompt = (game.getSteps() + 1) + "/" + WordleGame.MAX_STEPS + " > ";
            System.out.print(prompt);
            System.out.flush();
            String word = automatic ? "" : input.readLine();
            if (word == null) {
                System.out.println("Игра прервана.");
                break;
            }
            if (word.strip().equals("?")) {
                showHint(game);
                continue;
            }

            String indent = " ".repeat(prompt.length());
            boolean computerMove = word.isBlank();
            if (computerMove) {
                word = game.chooseComputerMove();
                System.out.println(automatic ? word : indent + word);
            }
            try {
                System.out.println(indent + game.guess(word));
            } catch (WordleGame.InvalidGuessException e) {
                if (computerMove) {
                    throw new IllegalStateException("Компьютер выбрал недопустимое слово", e);
                }
                System.out.println(e.getMessage());
            }
        }

        if (game.isWon()) {
            System.out.println("Слово угадано!");
        } else if (game.isOver()) {
            System.out.println("Попытки закончились.");
        }
        System.out.println("Загаданное слово: " + game.getAnswer());
    }

    private static void showHint(WordleGame game) {
        try {
            System.out.println("Подсказка: " + game.suggestWord());
        } catch (WordleGame.NoMoreHints e) {
            System.out.println(e.getMessage());
        }
    }
}
