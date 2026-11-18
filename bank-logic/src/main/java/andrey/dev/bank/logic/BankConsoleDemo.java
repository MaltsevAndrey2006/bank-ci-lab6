package andrey.dev.bank.logic;

import andrey.dev.bank.logic.exception.AccountNotFoundException;
import andrey.dev.bank.logic.exception.BankException;
import andrey.dev.bank.logic.exception.InsufficientFundsException;
import andrey.dev.bank.logic.exception.InvalidOperationException;
import andrey.dev.bank.logic.logging.BankLogging;
import andrey.dev.bank.logic.service.AccountRepository;
import andrey.dev.bank.logic.service.ConsoleNotificationSender;
import andrey.dev.bank.logic.service.OperationService;
import andrey.dev.bank.logic.service.XmlAccountRepository;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/** Консольная демонстрация исключений и логирования: java -cp ... andrey.dev.bank.logic.BankConsoleDemo */
public final class BankConsoleDemo {

    private BankConsoleDemo() {
    }

    public static void main(String[] args) throws Exception {
        Path logDir = Path.of("logs");
        BankLogging.init(logDir);
        BankLogging.installUncaughtExceptionHandler();
        BankLogging.registerShutdownHook(logDir.resolve("bank0.log"), logDir.resolve("bank-export.log"));

        Logger technical = BankLogging.technical();
        technical.info("Программа запущена");

        AccountRepository repository = new XmlAccountRepository();
        OperationService service = new OperationService(repository, new ConsoleNotificationSender());

        // 1. Успешные операции
        runSafely(() -> service.deposit("4521228001", 500));
        runSafely(() -> service.withdraw("4521228001", 200));
        runSafely(() -> service.transfer("7102228001", "3380228002", 1000));

        // 2. Исключения разных типов, разбор через multi-catch
        try {
            service.withdraw("4521228001", 1_000_000);
        } catch (InsufficientFundsException e) {
            technical.log(Level.WARNING, "Отказ в снятии: " + e.getMessage());
        } catch (AccountNotFoundException | InvalidOperationException e) {
            technical.log(Level.SEVERE, "Ошибка операции", e);
        }

        // 3. Общий предок BankException ловит любую ошибку банка одним catch
        runSafely(() -> service.deposit("0000000000", 100));
        runSafely(() -> service.deposit("4521228001", -5));
        runSafely(() -> service.transfer("4521228001", "4521228001", 10));

        // 4. Логирование исключения со стеком вызовов
        try {
            service.withdraw("0000000000", 1);
        } catch (BankException e) {
            technical.log(Level.SEVERE, "Ошибка с трассировкой", e);
        }

        // 5. try-with-resources: отчёт по счетам в файл
        exportReport(repository.findAll(), logDir.resolve("bank-report.txt"));

        // 6. Необработанное исключение в отдельном потоке попадёт в лог через глобальный обработчик
        Thread bad = new Thread(() -> {
            throw new IllegalStateException("Демонстрация необработанного исключения");
        }, "demo-thread");
        bad.start();
        bad.join();
    }

    private interface Action {
        void run() throws BankException;
    }

    private static void runSafely(Action action) {
        try {
            action.run();
        } catch (BankException e) {
            BankLogging.technical().warning("Операция отклонена: " + e.getMessage());
        }
    }

    private static void exportReport(List<Account> accounts, Path file) throws IOException {
        try (BufferedWriter out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
            out.write("Отчёт по счетам");
            out.newLine();
            for (Account a : accounts) {
                out.write(a.getNumber() + ";" + a.getOwner().getFullName() + ";" + a.getType() + ";" + a.getBalance());
                out.newLine();
            }
        }
        BankLogging.business().info("Отчёт сохранён: " + file);
    }
}
