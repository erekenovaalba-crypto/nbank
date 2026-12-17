package common.extension;

import org.junit.jupiter.api.extension.AfterEachCallback;
import org.junit.jupiter.api.extension.BeforeEachCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.junit.jupiter.api.extension.TestWatcher;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

// Замеряет время каждого теста (вместе с подготовкой пользователей и входом) и печатает итог прогона.
// Подключается сама через META-INF/services (см. junit-platform.properties).
//
// Результаты:
//  - в консоль: строка на каждый тест и итоговая таблица в конце прогона;
//  - в файлы: <timing.dir>/timings-<label>.csv и <timing.dir>/timing-summary-<label>.properties.
// Параметры запуска: -Dtiming.label=имя (по умолчанию run), -Dtiming.dir=папка (по умолчанию target/surefire-reports).
public class TimingExtension implements BeforeEachCallback, AfterEachCallback, TestWatcher {
    private static final ExtensionContext.Namespace NAMESPACE = ExtensionContext.Namespace.create(TimingExtension.class);
    private static final String START_KEY = "start";
    private static final double NANOS_IN_SECOND = 1_000_000_000.0;
    private static final int SLOWEST_TESTS_COUNT = 10;
    private static final String LABEL = System.getProperty("timing.label", "run");
    private static final String OUTPUT_DIR = System.getProperty("timing.dir", "target/surefire-reports");
    private static final String PARALLEL_ENABLED_PARAM = "junit.jupiter.execution.parallel.enabled";
    private static final String PARALLELISM_PARAM = "junit.jupiter.execution.parallel.config.fixed.parallelism";

    @Override
    public void beforeEach(ExtensionContext context) {
        summary(context); // первый тест запускает отсчёт времени всего прогона
        context.getStore(NAMESPACE).put(START_KEY, System.nanoTime());
    }

    @Override
    public void afterEach(ExtensionContext context) {
        long start = context.getStore(NAMESPACE).get(START_KEY, Long.class);
        Row row = summary(context).row(context);
        row.durationNanos = System.nanoTime() - start;
        row.thread = Thread.currentThread().getName();
    }

    @Override
    public void testSuccessful(ExtensionContext context) {
        finish(context, "PASSED");
    }

    @Override
    public void testFailed(ExtensionContext context, Throwable cause) {
        finish(context, "FAILED");
    }

    @Override
    public void testAborted(ExtensionContext context, Throwable cause) {
        finish(context, "ABORTED");
    }

    @Override
    public void testDisabled(ExtensionContext context, Optional<String> reason) {
        finish(context, "SKIPPED");
    }

    private void finish(ExtensionContext context, String status) {
        Row row = summary(context).row(context);
        row.status = status;
        System.out.printf("[TIMING] %7.2f s  %-7s %s  [%s]%n",
                row.durationNanos / NANOS_IN_SECOND, status, row.name, row.thread);
    }

    private Summary summary(ExtensionContext context) {
        return context.getRoot().getStore(NAMESPACE)
                .getOrComputeIfAbsent(Summary.class, key -> new Summary(context), Summary.class);
    }

    private static final class Row {
        private final String name;
        private volatile long durationNanos;
        private volatile String status = "UNKNOWN";
        private volatile String thread = "-";

        private Row(String name) {
            this.name = name;
        }
    }

    // хранится в корневом контексте JUnit; метод close() вызывается один раз, когда все тесты закончились
    private static final class Summary implements ExtensionContext.Store.CloseableResource {
        private final long startNanos = System.nanoTime();
        private final Map<String, Row> rows = new ConcurrentHashMap<>();
        private final String parallelEnabled;
        private final String parallelism;

        private Summary(ExtensionContext context) {
            this.parallelEnabled = context.getConfigurationParameter(PARALLEL_ENABLED_PARAM).orElse("false");
            this.parallelism = context.getConfigurationParameter(PARALLELISM_PARAM).orElse("-");
        }

        private Row row(ExtensionContext context) {
            return rows.computeIfAbsent(context.getUniqueId(), id -> new Row(testName(context)));
        }

        private static String testName(ExtensionContext context) {
            String className = context.getTestClass().map(Class::getName).orElse("?");
            String methodName = context.getTestMethod().map(method -> method.getName()).orElse(context.getDisplayName());
            // у параметризованных тестов добавляем номер запуска: "[1] ..."
            String display = context.getDisplayName().startsWith("[") ? " " + context.getDisplayName() : "";
            return className + "." + methodName + display;
        }

        @Override
        public void close() {
            double wallSeconds = (System.nanoTime() - startNanos) / NANOS_IN_SECOND;
            List<Row> sorted = rows.values().stream()
                    .sorted(Comparator.comparingLong((Row row) -> row.durationNanos).reversed())
                    .toList();
            double sumSeconds = sorted.stream().mapToLong(row -> row.durationNanos).sum() / NANOS_IN_SECOND;
            long passed = count("PASSED");
            long failed = count("FAILED") + count("ABORTED") + count("UNKNOWN");
            long skipped = count("SKIPPED");
            String threads = "true".equals(parallelEnabled) ? parallelism : "1";

            System.out.println();
            System.out.println("================ ЗАМЕРЫ ВРЕМЕНИ [" + LABEL + "] ================");
            System.out.printf("Параллельный запуск: %s, потоков: %s%n", parallelEnabled, threads);
            System.out.printf("Тестов: %d (прошло %d, упало %d, пропущено %d)%n", rows.size(), passed, failed, skipped);
            System.out.printf("Чистое время прогона (от первого до последнего теста): %.1f с%n", wallSeconds);
            System.out.printf("Сумма времён всех тестов: %.1f с (ускорение за счёт потоков: x%.2f)%n",
                    sumSeconds, wallSeconds == 0 ? 0 : sumSeconds / wallSeconds);
            System.out.println("Самые долгие тесты:");
            sorted.stream().limit(SLOWEST_TESTS_COUNT).forEach(row -> System.out.printf(
                    "  %7.2f s  %s%n", row.durationNanos / NANOS_IN_SECOND, row.name));
            System.out.println("==========================================================");

            write(sorted, wallSeconds, sumSeconds, threads, passed, failed, skipped);
        }

        private long count(String status) {
            return rows.values().stream().filter(row -> row.status.equals(status)).count();
        }

        private void write(List<Row> sorted, double wallSeconds, double sumSeconds, String threads,
                           long passed, long failed, long skipped) {
            try {
                Path dir = Path.of(OUTPUT_DIR);
                Files.createDirectories(dir);

                StringBuilder csv = new StringBuilder("test;status;seconds;thread\n");
                sorted.forEach(row -> csv.append(String.format(java.util.Locale.ROOT, "%s;%s;%.3f;%s%n",
                        row.name, row.status, row.durationNanos / NANOS_IN_SECOND, row.thread)));
                Files.writeString(dir.resolve("timings-" + LABEL + ".csv"), csv, StandardCharsets.UTF_8);

                String summary = String.format(java.util.Locale.ROOT,
                        "label=%s%nparallel=%s%nthreads=%s%ntests=%d%npassed=%d%nfailed=%d%nskipped=%d%n"
                                + "wallSeconds=%.1f%nsumSeconds=%.1f%n",
                        LABEL, parallelEnabled, threads, rows.size(), passed, failed, skipped, wallSeconds, sumSeconds);
                Files.writeString(dir.resolve("timing-summary-" + LABEL + ".properties"), summary, StandardCharsets.UTF_8);
            } catch (IOException e) {
                System.out.println("[TIMING] Не удалось записать файлы с замерами: " + e.getMessage());
            }
        }
    }
}
