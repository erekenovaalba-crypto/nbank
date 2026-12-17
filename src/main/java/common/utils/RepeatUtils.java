package common.utils;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

public final class RepeatUtils {
    private RepeatUtils() {}

    // выполняет действие count раз и возвращает результаты в порядке выполнения
    public static <T> List<T> repeat(int count, Supplier<T> action) {
        List<T> results = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            results.add(action.get());
        }
        return results;
    }
}
