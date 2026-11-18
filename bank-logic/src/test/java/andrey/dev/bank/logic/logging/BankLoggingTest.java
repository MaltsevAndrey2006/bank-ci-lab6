package andrey.dev.bank.logic.logging;

import andrey.dev.bank.logic.Account;
import andrey.dev.bank.logic.AccountType;
import andrey.dev.bank.logic.Customer;
import andrey.dev.bank.logic.exception.AccountNotFoundException;
import andrey.dev.bank.logic.service.AccountRepository;
import andrey.dev.bank.logic.service.NotificationSender;
import andrey.dev.bank.logic.service.OperationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.logging.FileHandler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Тесты формата и содержимого логов (временные файлы создаёт JUnit через @TempDir). */
class BankLoggingTest {

    @Test
    void formatterWritesDateLevelAndMessage() {
        LogRecord record = new LogRecord(Level.WARNING, "Счёт не найден: 999");
        String line = new BankFormatter().format(record);

        assertTrue(line.matches("(?s)\\[\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}:\\d{2}\\] WARNING: Счёт не найден: 999\\R"),
                "Неверный формат записи: " + line);
    }

    @Test
    void formatterAppendsStackTraceForThrowable() {
        LogRecord record = new LogRecord(Level.SEVERE, "Ошибка");
        record.setThrown(new IllegalStateException("boom"));
        String text = new BankFormatter().format(record);

        assertTrue(text.contains("SEVERE: Ошибка"));
        assertTrue(text.contains("java.lang.IllegalStateException: boom"));
        assertTrue(text.contains("\tat "));
    }

    @Test
    void failedOperationIsWrittenToLogFileAsWarning(@TempDir Path dir) throws Exception {
        Path logFile = dir.resolve("test.log");
        FileHandler handler = new FileHandler(logFile.toString());
        handler.setEncoding("UTF-8");
        handler.setFormatter(new BankFormatter());
        Logger business = BankLogging.business();
        business.addHandler(handler);
        business.setLevel(Level.ALL);
        try {
            AccountRepository repository = mock(AccountRepository.class);
            when(repository.findByNumber("999")).thenReturn(Optional.empty());
            OperationService service = new OperationService(repository, mock(NotificationSender.class));

            assertThrows(AccountNotFoundException.class, () -> service.deposit("999", 10));
            handler.flush();
        } finally {
            business.removeHandler(handler);
            handler.close();
        }

        String content = Files.readString(logFile, StandardCharsets.UTF_8);
        assertTrue(content.contains("WARNING: Счёт не найден: 999"), content);
    }

    @Test
    void successfulOperationIsWrittenAsInfo(@TempDir Path dir) throws Exception {
        Path logFile = dir.resolve("info.log");
        FileHandler handler = new FileHandler(logFile.toString());
        handler.setEncoding("UTF-8");
        handler.setFormatter(new BankFormatter());
        Logger business = BankLogging.business();
        business.addHandler(handler);
        try {
            Customer c = new Customer(1, "Иван", "Петров", 34, "+375291112233", "ivan@mail.by");
            Account account = new Account(1, "111", AccountType.DEBIT, 100, 0, c);
            AccountRepository repository = mock(AccountRepository.class);
            when(repository.findByNumber("111")).thenReturn(Optional.of(account));

            new OperationService(repository, mock(NotificationSender.class)).deposit("111", 50);
            handler.flush();
        } finally {
            business.removeHandler(handler);
            handler.close();
        }

        List<String> lines = Files.readAllLines(logFile, StandardCharsets.UTF_8);
        assertTrue(lines.stream().anyMatch(l -> l.contains("INFO: Пополнение счёта 111 на 50")), lines.toString());
    }

    @Test
    void exportLogCopiesContentWithHeader(@TempDir Path dir) throws IOException {
        Path source = dir.resolve("source.log");
        Path target = dir.resolve("export.log");
        Files.write(source, List.of("строка 1", "строка 2"), StandardCharsets.UTF_8);

        BankLogging.exportLog(source, target);

        List<String> lines = Files.readAllLines(target, StandardCharsets.UTF_8);
        assertEquals(3, lines.size());
        assertTrue(lines.get(0).startsWith("# Экспорт лога банка"));
        assertEquals("строка 2", lines.get(2));
    }
}
