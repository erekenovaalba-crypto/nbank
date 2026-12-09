package common.utils;

import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Общий механизм повторов (явное ожидание динамичного состояния).
 * Принимает на вход:
 * 1) что повторяем
 * 2) условие выхода
 * 3) максимальное количество попыток
 * 4) задержку между попытками
 * Исключения внутри действия (например, элемент устарел во время перерисовки страницы)
 * тоже считаются неудачной попыткой, а не обрывают ожидание.
 */
public final class RetryUtils {
    public static final int DEFAULT_MAX_ATTEMPTS = 6;
    public static final long DEFAULT_DELAY_MILLIS = 500;

    private RetryUtils() {}

    public static <T> T retry(Supplier<T> action, Predicate<T> condition) {
        return retry(action, condition, DEFAULT_MAX_ATTEMPTS, DEFAULT_DELAY_MILLIS);
    }

    public static <T> T retry(
            Supplier<T> action,
            Predicate<T> condition,
            int maxAttempts,
            long delayMillis) {

        RuntimeException lastError = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                T result = action.get();
                if (condition.test(result)) {
                    return result;
                }
            } catch (RuntimeException e) {
                lastError = e;
            }
            if (attempt < maxAttempts) {
                pause(delayMillis);
            }
        }

        throw new IllegalStateException("Условие не выполнилось за " + maxAttempts + " попыток", lastError);
    }

    private static void pause(long delayMillis) {
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
