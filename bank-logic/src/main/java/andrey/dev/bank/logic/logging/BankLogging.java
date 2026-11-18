package andrey.dev.bank.logic.logging;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.logging.ConsoleHandler;
import java.util.logging.FileHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Настройка логирования: два логгера (бизнес-события и технические ошибки),
 * вывод в консоль и в файл с ротацией, собственный формат, shutdown hook и
 * глобальный обработчик необработанных исключений.
 */
public final class BankLogging {

    public static final String BUSINESS = "bank.business";
    public static final String TECHNICAL = "bank.technical";

    private static boolean initialized;

    private BankLogging() {
    }

    public static Logger business() {
        return Logger.getLogger(BUSINESS);
    }

    public static Logger technical() {
        return Logger.getLogger(TECHNICAL);
    }

    /**
     * Подключает обработчики к обоим логгерам.
     *
     * @param logDir каталог для файлов лога (создаётся при необходимости)
     */
    public static synchronized void init(Path logDir) throws IOException {
        if (initialized) {
            return;
        }
        Files.createDirectories(logDir);

        // В консоль — только INFO и выше, в файл — всё, включая FINE.
        ConsoleHandler console = new ConsoleHandler();
        console.setLevel(Level.INFO);
        console.setFormatter(new BankFormatter());

        // Ротация: файлы bank0.log, bank1.log, bank2.log по 50 КБ, дозапись включена.
        FileHandler file = new FileHandler(logDir.resolve("bank%g.log").toString(), 50_000, 3, true);
        file.setLevel(Level.FINE);
        file.setEncoding("UTF-8");
        file.setFormatter(new BankFormatter());

        for (Logger logger : new Logger[]{business(), technical()}) {
            logger.setUseParentHandlers(false);
            logger.setLevel(Level.FINE);
            logger.addHandler(console);
            logger.addHandler(file);
        }
        initialized = true;
    }

    /** При завершении программы пишет сообщение в лог и экспортирует лог в отдельный файл. */
    public static void registerShutdownHook(Path logFile, Path exportFile) {
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            technical().info("Программа завершена");
            for (Handler h : technical().getHandlers()) {
                h.flush();
            }
            try {
                exportLog(logFile, exportFile);
            } catch (IOException e) {
                technical().log(Level.SEVERE, "Не удалось экспортировать лог", e);
            }
        }, "bank-shutdown-hook"));
    }

    /** Копирует лог в файл экспорта (try-with-resources закрывает потоки автоматически). */
    public static void exportLog(Path logFile, Path exportFile) throws IOException {
        if (!Files.exists(logFile)) {
            return;
        }
        try (BufferedReader in = Files.newBufferedReader(logFile, StandardCharsets.UTF_8);
             BufferedWriter out = Files.newBufferedWriter(exportFile, StandardCharsets.UTF_8)) {
            out.write("# Экспорт лога банка, " + LocalDateTime.now());
            out.newLine();
            String line;
            while ((line = in.readLine()) != null) {
                out.write(line);
                out.newLine();
            }
        }
    }

    /** Все необработанные исключения потоков попадают в технический лог со стеком. */
    public static void installUncaughtExceptionHandler() {
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) ->
                technical().log(Level.SEVERE, "Необработанное исключение в потоке " + thread.getName(), throwable));
    }
}
