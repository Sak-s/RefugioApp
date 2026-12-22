package co.edu.cun.refugio.desktop.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ejercicio de bienestar tal como lo entrega la API. */
public record Exercise(
        Long id,
        String title,
        String description,
        String category,
        String format,
        int durationMin,
        List<String> steps,
        String breathingPattern,
        boolean featured,
        boolean active) {

    public static final Map<String, String> CATEGORIES = Map.of(
            "respiracion", "Respiración", "calma", "Calma", "movimiento", "Movimiento suave");
    public static final Map<String, String> FORMATS = Map.of(
            "guia_visual", "Guía visual", "audio", "Audio", "video", "Video", "paso_a_paso", "Guía paso a paso");

    public static Exercise fromJson(Map<?, ?> json) {
        List<String> steps = new ArrayList<>();
        if (json.get("steps") instanceof List<?> list) {
            list.forEach(step -> steps.add(String.valueOf(step)));
        }
        return new Exercise(
                ((Number) json.get("id")).longValue(),
                (String) json.get("title"),
                (String) json.get("description"),
                (String) json.get("category"),
                (String) json.get("format"),
                ((Number) json.get("duration_min")).intValue(),
                steps,
                (String) json.get("breathing_pattern"),
                Boolean.TRUE.equals(json.get("featured")),
                Boolean.TRUE.equals(json.get("active")));
    }

    public Map<String, Object> toJson() {
        Map<String, Object> json = new LinkedHashMap<>();
        json.put("title", title);
        json.put("description", description);
        json.put("category", category);
        json.put("format", format);
        json.put("duration_min", durationMin);
        json.put("steps", steps);
        json.put("breathing_pattern", breathingPattern == null || breathingPattern.isBlank() ? null : breathingPattern);
        json.put("featured", featured);
        json.put("active", active);
        return json;
    }

    public String categoryLabel() {
        return CATEGORIES.getOrDefault(category, category);
    }

    public String formatLabel() {
        return FORMATS.getOrDefault(format, format);
    }
}
