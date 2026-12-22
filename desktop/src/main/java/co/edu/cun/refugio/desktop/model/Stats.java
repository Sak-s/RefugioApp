package co.edu.cun.refugio.desktop.model;

import java.util.LinkedHashMap;
import java.util.Map;

/** Indicadores agregados y anónimos del sistema. */
public record Stats(
        int totalUsers,
        int totalEntries,
        int totalMoodLogs,
        int totalCompletions,
        Map<String, Integer> moodDistribution,
        Map<String, Integer> entriesByMonth,
        Map<String, Integer> topExercises) {

    public static Stats fromJson(Map<?, ?> json) {
        Map<String, Integer> top = new LinkedHashMap<>();
        if (json.get("top_exercises") instanceof Iterable<?> rows) {
            for (Object row : rows) {
                Map<?, ?> item = (Map<?, ?>) row;
                top.put((String) item.get("title"), ((Number) item.get("total")).intValue());
            }
        }
        return new Stats(
                intValue(json.get("total_users")),
                intValue(json.get("total_entries")),
                intValue(json.get("total_mood_logs")),
                intValue(json.get("total_completions")),
                toCounts(json.get("mood_distribution")),
                toCounts(json.get("entries_by_month")),
                top);
    }

    private static int intValue(Object value) {
        return value instanceof Number number ? number.intValue() : 0;
    }

    private static Map<String, Integer> toCounts(Object value) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        if (value instanceof Map<?, ?> map) {
            map.forEach((key, count) -> counts.put(String.valueOf(key), intValue(count)));
        }
        return counts;
    }
}
