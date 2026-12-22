package co.edu.cun.refugio.desktop.report;

import co.edu.cun.refugio.desktop.model.Exercise;
import co.edu.cun.refugio.desktop.model.Stats;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

/** Genera el reporte de indicadores y catálogo en formato CSV (abre en Excel). */
public final class CsvExporter {

    private static final String SEPARATOR = ";";

    private CsvExporter() {
    }

    public static String build(Stats stats, List<Exercise> exercises) {
        StringBuilder csv = new StringBuilder();
        String generated = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        line(csv, "Reporte Refugio", generated);
        csv.append('\n');
        line(csv, "Indicador", "Valor");
        line(csv, "Personas registradas", stats.totalUsers());
        line(csv, "Entradas de diario", stats.totalEntries());
        line(csv, "Registros de ánimo", stats.totalMoodLogs());
        line(csv, "Ejercicios completados", stats.totalCompletions());
        section(csv, "Estado de ánimo", stats.moodDistribution());
        section(csv, "Entradas por mes", stats.entriesByMonth());
        section(csv, "Ejercicios más usados", stats.topExercises());
        csv.append('\n');
        line(csv, "Título", "Categoría", "Formato", "Minutos", "Estado");
        for (Exercise exercise : exercises) {
            line(csv, exercise.title(), exercise.categoryLabel(), exercise.formatLabel(),
                    exercise.durationMin(), exercise.active() ? "Publicado" : "Oculto");
        }
        return csv.toString();
    }

    public static void save(Path file, Stats stats, List<Exercise> exercises) throws IOException {
        // BOM para que Excel reconozca las tildes en UTF-8.
        Files.writeString(file, "﻿" + build(stats, exercises), StandardCharsets.UTF_8);
    }

    public static String escape(Object value) {
        String text = String.valueOf(value);
        boolean needsQuotes = text.contains(SEPARATOR) || text.contains("\"") || text.contains("\n");
        String safe = text.replace("\"", "\"\"");
        if (!safe.isEmpty() && "=+-@".indexOf(safe.charAt(0)) >= 0) {
            safe = "'" + safe; // Evita inyección de fórmulas en hojas de cálculo.
        }
        return needsQuotes ? "\"" + safe + "\"" : safe;
    }

    private static void section(StringBuilder csv, String title, Map<String, Integer> values) {
        csv.append('\n');
        line(csv, title, "Total");
        values.forEach((label, total) -> line(csv, label, total));
    }

    private static void line(StringBuilder csv, Object... cells) {
        for (int i = 0; i < cells.length; i++) {
            if (i > 0) {
                csv.append(SEPARATOR);
            }
            csv.append(escape(cells[i]));
        }
        csv.append('\n');
    }
}
