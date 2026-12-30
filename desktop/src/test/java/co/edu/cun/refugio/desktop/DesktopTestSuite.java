package co.edu.cun.refugio.desktop;

import co.edu.cun.refugio.desktop.api.ApiClient;
import co.edu.cun.refugio.desktop.api.ApiException;
import co.edu.cun.refugio.desktop.api.Json;
import co.edu.cun.refugio.desktop.model.Exercise;
import co.edu.cun.refugio.desktop.model.Stats;
import co.edu.cun.refugio.desktop.report.CsvExporter;
import co.edu.cun.refugio.desktop.ui.ExerciseDialog;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pruebas unitarias del módulo de escritorio (casos CP-D01 a CP-D17).
 * Se ejecutan sin librerías externas: {@code java -cp ... DesktopTestSuite}.
 * Si se quiere probar contra la API real: la variable REFUGIO_API=http://localhost:8000.
 */
public final class DesktopTestSuite {

    private static final List<String> FAILURES = new ArrayList<>();
    private static int passed;

    private DesktopTestSuite() {
    }

    public static void main(String[] args) {
        run("CP-D01 JSON lee objetos anidados", DesktopTestSuite::jsonParsesNestedObjects);
        run("CP-D02 JSON escapa comillas y saltos", DesktopTestSuite::jsonEscapesStrings);
        run("CP-D03 JSON ida y vuelta", DesktopTestSuite::jsonRoundTrip);
        run("CP-D04 JSON rechaza texto inválido", DesktopTestSuite::jsonRejectsInvalid);
        run("CP-D05 Exercise desde JSON", DesktopTestSuite::exerciseFromJson);
        run("CP-D06 Exercise a JSON omite patrón vacío", DesktopTestSuite::exerciseToJson);
        run("CP-D07 Stats desde JSON", DesktopTestSuite::statsFromJson);
        run("CP-D08 CSV escapa separador y fórmulas", DesktopTestSuite::csvEscapes);
        run("CP-D09 CSV contiene indicadores y catálogo", DesktopTestSuite::csvContent);
        run("CP-D10 Validación del formulario", DesktopTestSuite::dialogValidation);
        run("CP-D11 Pasos se separan por línea", DesktopTestSuite::stepsParsing);
        run("CP-D12 Cliente informa servidor caído", DesktopTestSuite::clientReportsOffline);
        run("Sesión invalidada y campos opcionales", co.edu.cun.refugio.desktop.api.SessionRegressionTest::verify);
        run("Validación de contraseña", co.edu.cun.refugio.desktop.ui.PasswordValidationTest::verify);
        run("Perfil conserva cambios durante recarga", co.edu.cun.refugio.desktop.ui.ProfileRegressionTest::verify);
        run("CP-D14 Cierre de sesión sin llamar a la API", co.edu.cun.refugio.desktop.api.AccountRequestsTest::logoutIsLocal);
        run("CP-D15 Recuperación y cambio de correo usan las rutas de la API", co.edu.cun.refugio.desktop.api.AccountRequestsTest::requests);
        run("CP-D16 Código tomado del enlace de recuperación", co.edu.cun.refugio.desktop.ui.AccessInputTest::recoveryToken);
        run("CP-D17 Dirección del servidor", co.edu.cun.refugio.desktop.ui.AccessInputTest::serverUrl);
        String api = System.getProperty("refugio.api", System.getenv("REFUGIO_API"));
        if (api != null) {
            run("CP-D13 Integración: login admin, estadísticas y usuarios", () -> integration(api));
        }
        String accountApi = System.getenv("REFUGIO_ACCOUNT_TEST_API");
        if (accountApi != null) run("Cambio de contraseña con usuario de prueba",
                () -> co.edu.cun.refugio.desktop.api.PasswordIntegrationTest.verify(accountApi));
        System.out.printf("%nResultado: %d pruebas aprobadas, %d fallidas%n", passed, FAILURES.size());
        FAILURES.forEach(failure -> System.out.println("  ✗ " + failure));
        System.exit(FAILURES.isEmpty() ? 0 : 1);
    }

    // ---- Casos -------------------------------------------------------------

    @SuppressWarnings("unchecked")
    private static void jsonParsesNestedObjects() {
        Map<String, Object> data = (Map<String, Object>) Json.parse(
                "{\"a\": 1, \"b\": [true, null, 2.5], \"c\": {\"d\": \"Respiración\"}}");
        check(Long.valueOf(1).equals(data.get("a")), "a debe ser 1");
        List<Object> list = (List<Object>) data.get("b");
        check(Boolean.TRUE.equals(list.get(0)) && list.get(1) == null, "lista con true y null");
        check(Double.valueOf(2.5).equals(list.get(2)), "decimal 2.5");
        check("Respiración".equals(((Map<String, Object>) data.get("c")).get("d")), "texto con tilde");
    }

    private static void jsonEscapesStrings() {
        String json = Json.stringify(Map.of("t", "Dijo \"hola\"\nadiós"));
        check(json.equals("{\"t\":\"Dijo \\\"hola\\\"\\nadiós\"}"), "escape incorrecto: " + json);
    }

    private static void jsonRoundTrip() {
        Map<String, Object> original = new LinkedHashMap<>();
        original.put("steps", List.of("Inhala 4", "Exhala 8"));
        original.put("active", true);
        original.put("pattern", null);
        check(Json.parse(Json.stringify(original)).equals(original), "ida y vuelta");
        check("ñ".equals(Json.parse("\"\\u00f1\"")), "unicode escapado");
    }

    private static void jsonRejectsInvalid() {
        expectThrows(() -> Json.parse("{\"a\": }"));
        expectThrows(() -> Json.parse("[1, 2"));
        expectThrows(() -> Json.parse("{} basura"));
    }

    private static void exerciseFromJson() {
        Exercise exercise = Exercise.fromJson(sampleExerciseJson());
        check(exercise.id() == 2L && exercise.durationMin() == 3, "id y duración");
        check(exercise.steps().size() == 2, "dos pasos");
        check("Respiración".equals(exercise.categoryLabel()), "etiqueta de categoría");
        check("Guía visual".equals(exercise.formatLabel()), "etiqueta de formato");
    }

    private static void exerciseToJson() {
        Exercise exercise = new Exercise(null, "Título", "Descripción", "calma", "audio", 5, List.of(), "  ", false, true);
        Map<String, Object> json = exercise.toJson();
        check(json.get("breathing_pattern") == null, "patrón vacío debe enviarse como null");
        check(Integer.valueOf(5).equals(json.get("duration_min")), "duración");
    }

    private static void statsFromJson() {
        Stats stats = Stats.fromJson(sampleStatsJson());
        check(stats.totalUsers() == 4 && stats.totalEntries() == 7, "totales");
        check(stats.moodDistribution().get("Agobio") == 2, "distribución de ánimo");
        check(stats.topExercises().get("Respiración 4-7-8") == 5, "ejercicio más usado");
    }

    private static void csvEscapes() {
        check(CsvExporter.escape("a;b").equals("\"a;b\""), "separador entre comillas");
        check(CsvExporter.escape("=SUMA(A1)").equals("'=SUMA(A1)"), "fórmula neutralizada");
        check(CsvExporter.escape("dijo \"x\";").equals("\"dijo \"\"x\"\";\""), "comillas dobles");
    }

    private static void csvContent() {
        Stats stats = Stats.fromJson(sampleStatsJson());
        List<Exercise> exercises = List.of(Exercise.fromJson(sampleExerciseJson()));
        String csv = CsvExporter.build(stats, exercises);
        check(csv.contains("Personas registradas;4"), "indicador de personas");
        check(csv.contains("Agobio;2"), "sección de ánimo");
        check(csv.contains("Respiración 4-7-8;Respiración;Guía visual;3;Publicado"), "fila del catálogo");
    }

    private static void dialogValidation() {
        Exercise valid = new Exercise(null, "Respira", "Una descripción", "calma", "audio", 5, List.of(), "4-7-8", false, true);
        check(ExerciseDialog.validate(valid).isEmpty(), "ejercicio válido");
        Exercise shortTitle = new Exercise(null, "Ab", "Una descripción", "calma", "audio", 5, List.of(), "", false, true);
        check(ExerciseDialog.validate(shortTitle).isPresent(), "título corto");
        Exercise badPattern = new Exercise(null, "Respira", "Una descripción", "calma", "audio", 5, List.of(), "abc", false, true);
        check(ExerciseDialog.validate(badPattern).orElse("").contains("4-7-8"), "patrón inválido");
    }

    private static void stepsParsing() {
        check(ExerciseDialog.parseSteps("Uno\n\n  Dos  \r\nTres").equals(List.of("Uno", "Dos", "Tres")), "pasos");
    }

    private static void clientReportsOffline() {
        ApiClient client = new ApiClient("http://127.0.0.1:9");
        try {
            client.getList("/api/exercises");
            check(false, "debía fallar");
        } catch (ApiException error) {
            check(error.getMessage().contains("No hay conexión") || error.getMessage().contains("comunicación"),
                    "mensaje claro: " + error.getMessage());
        }
    }

    private static void integration(String api) {
        ApiClient client = new ApiClient(api);
        Map<String, Object> user = client.login("admin@refugio.app", "Admin1234");
        check("admin".equals(user.get("role")), "rol admin");
        Stats stats = Stats.fromJson(client.getObject("/api/admin/stats"));
        check(stats.moodDistribution().size() == 5, "cinco niveles de ánimo");
        check(client.getList("/api/exercises").size() >= 10, "catálogo inicial");
        Map<String, Object> page = client.getObject("/api/admin/users-page?limit=50&offset=0&sort=name&descending=false&q=");
        check(page.containsKey("items") && page.containsKey("total"), "listado de usuarios");
    }

    // ---- Datos de ejemplo --------------------------------------------------

    private static Map<?, ?> sampleExerciseJson() {
        return (Map<?, ?>) Json.parse("{\"id\":2,\"title\":\"Respiración 4-7-8\",\"description\":\"Ritmo pausado\","
                + "\"category\":\"respiracion\",\"format\":\"guia_visual\",\"duration_min\":3,"
                + "\"steps\":[\"Inhala 4\",\"Exhala 8\"],\"breathing_pattern\":\"4-7-8\",\"featured\":false,\"active\":true}");
    }

    private static Map<?, ?> sampleStatsJson() {
        return (Map<?, ?>) Json.parse("{\"total_users\":4,\"total_entries\":7,\"total_mood_logs\":9,\"total_completions\":5,"
                + "\"mood_distribution\":{\"Agobio\":2,\"Inquietud\":1,\"Neutral\":3,\"Bien\":2,\"Calma\":1},"
                + "\"entries_by_month\":{\"2026-11\":7},\"top_exercises\":[{\"title\":\"Respiración 4-7-8\",\"total\":5}]}");
    }

    // ---- Mini framework de aserciones -------------------------------------

    private static void run(String name, Runnable test) {
        try {
            test.run();
            passed++;
            System.out.println("  ✓ " + name);
        } catch (AssertionError | RuntimeException error) {
            FAILURES.add(name + ": " + error.getMessage());
            System.out.println("  ✗ " + name + ": " + error.getMessage());
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void expectThrows(Runnable action) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        throw new AssertionError("Se esperaba una excepción");
    }
}
