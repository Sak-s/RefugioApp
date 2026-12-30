package co.edu.cun.refugio.desktop.api;

import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/** Cliente HTTP de la API Refugio. Guarda el token de sesión en memoria (no en disco). */
public class ApiClient {

    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private final String baseUrl;
    private volatile String token;
    private volatile java.util.function.Consumer<Boolean> sessionExpired = cleared -> { };
    private final java.util.function.BooleanSupplier clearSession;
    private final java.util.function.Predicate<String> saveSession;
    private final Transport transport;

    interface Transport {
        HttpResponse<String> send(HttpRequest request) throws IOException, InterruptedException;
    }

    public ApiClient(String baseUrl) {
        this(baseUrl, SessionStore::clear);
    }

    ApiClient(String baseUrl, java.util.function.BooleanSupplier clearSession) {
        this(baseUrl, clearSession, null);
    }

    ApiClient(String baseUrl, java.util.function.BooleanSupplier clearSession, Transport transport) {
        this(baseUrl, clearSession, SessionStore::save, transport);
    }

    ApiClient(String baseUrl, java.util.function.BooleanSupplier clearSession,
              java.util.function.Predicate<String> saveSession, Transport transport) {
        this.baseUrl = baseUrl.replaceAll("/+$", "");
        this.clearSession = clearSession;
        this.saveSession = saveSession;
        this.transport = transport == null ? request -> http.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)) : transport;
    }

    public void onSessionExpired(java.util.function.Consumer<Boolean> listener) { sessionExpired = listener; }

    public String baseUrl() {
        return baseUrl;
    }

    /** Inicia sesión y devuelve el usuario. Lanza ApiException si las credenciales fallan. */
    @SuppressWarnings("unchecked")
    public Map<String, Object> login(String email, String password) {
        Map<String, Object> body = Map.of("email", email, "password", password, "remember", true);
        Map<String, Object> response = (Map<String, Object>) send("POST", "/api/auth/login", body);
        token = (String) response.get("access_token");
        return (Map<String, Object>) response.get("user");
    }

    /** Cierra la sesión en este equipo (como la web): olvida el token en memoria y el guardado. */
    public synchronized void logout() {
        token = null;
        if (!clearSession.getAsBoolean()) {
            throw new ApiException("Se cerró la sesión, pero Windows no permitió borrar su registro local.", 0);
        }
    }

    public String sessionToken() { return token; }

    /** Cambia la contraseña y conserva el token emitido por el servidor. */
    @SuppressWarnings("unchecked")
    public synchronized boolean changePassword(String currentPassword, String newPassword) {
        String previousToken = token;
        // remember: el escritorio siempre inicia con "Recordar sesión"; el token nuevo debe durar lo mismo.
        Map<String, Object> response = (Map<String, Object>) post("/api/auth/me/password",
                Map.of("current_password", currentPassword, "new_password", newPassword, "remember", true));
        return replaceToken(previousToken, requireToken(response, "La contraseña cambió"));
    }

    /** Paso 1 del cambio de correo: pide el código al correo nuevo. Devuelve el mensaje del servidor. */
    public String requestEmailChange(String newEmail, String currentPassword) {
        return message(post("/api/auth/me/email",
                Map.of("new_email", newEmail, "current_password", currentPassword)));
    }

    /** Paso 2: confirma el código. Devuelve false si el token nuevo no se pudo guardar en el equipo. */
    @SuppressWarnings("unchecked")
    public synchronized boolean verifyEmailChange(String code) {
        String previousToken = token;
        Map<String, Object> response = (Map<String, Object>) post("/api/auth/me/email/verify",
                Map.of("code", code, "remember", true));
        return replaceToken(previousToken, requireToken(response, "El correo cambió"));
    }

    public String resendEmailCode() {
        return message(post("/api/auth/me/email/resend", Map.of()));
    }

    public String cancelEmailChange() {
        return message(delete("/api/auth/me/email/pending"));
    }

    /** Pide el enlace de recuperación. El servidor responde igual exista o no la cuenta. */
    public String forgotPassword(String email) {
        return message(post("/api/auth/forgot-password", Map.of("email", email)));
    }

    public String resetPassword(String recoveryToken, String newPassword) {
        return message(post("/api/auth/reset-password",
                Map.of("token", recoveryToken, "new_password", newPassword)));
    }

    private static String message(Object response) {
        return response instanceof Map<?, ?> map && map.get("message") instanceof String text ? text : "";
    }

    private static String requireToken(Map<String, Object> response, String done) {
        if (response.get("access_token") instanceof String value && !value.isBlank()) return value;
        throw new ApiException(done + ", pero el servidor no entregó una sesión válida. Inicia sesión de nuevo.", 0);
    }

    private synchronized boolean replaceToken(String previousToken, String newToken) {
        if (previousToken == null || !previousToken.equals(token)) {
            throw new ApiException("El cambio se guardó, pero la sesión ya se cerró. Inicia sesión de nuevo.", 0);
        }
        token = newToken;
        return clearSession.getAsBoolean() && saveSession.test(newToken);
    }

    public Map<String, Object> restoreSession(String savedToken) {
        token = savedToken;
        return getObject("/api/auth/me");
    }

    @SuppressWarnings("unchecked")
    public Map<String, Object> getObject(String path) {
        return (Map<String, Object>) send("GET", path, null);
    }

    @SuppressWarnings("unchecked")
    public List<Object> getList(String path) {
        return (List<Object>) send("GET", path, null);
    }

    public Object post(String path, Object body) {
        return send("POST", path, body);
    }

    public Object patch(String path, Object body) {
        return send("PATCH", path, body);
    }

    public Object put(String path, Object body) {
        return send("PUT", path, body);
    }

    public Object delete(String path) {
        return send("DELETE", path, null);
    }

    private Object send(String method, String path, Object body) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(TIMEOUT)
                .header("Accept", "application/json");
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (body == null) {
            request.method(method, HttpRequest.BodyPublishers.noBody());
        } else {
            request.header("Content-Type", "application/json");
            request.method(method, HttpRequest.BodyPublishers.ofString(Json.stringify(body), StandardCharsets.UTF_8));
        }
        return execute(request.build());
    }

    private Object execute(HttpRequest request) {
        try {
            HttpResponse<String> response = transport.send(request);
            if (response.statusCode() == 401 && request.headers().firstValue("Authorization").isPresent()) {
                invalidateSession(request.headers().firstValue("Authorization").orElse(""));
                throw new SessionExpiredException();
            }
            Object data = response.body().isBlank() ? Map.of() : Json.parse(response.body());
            if (response.statusCode() >= 400) {
                throw new ApiException(errorMessage(data), response.statusCode());
            }
            return data;
        } catch (ConnectException error) {
            throw new ApiException("No hay conexión con el servidor " + baseUrl + ". Verifica que la API esté encendida.", 0);
        } catch (IOException error) {
            throw new ApiException("Error de comunicación: " + error.getMessage(), 0);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new ApiException("La operación fue interrumpida", 0);
        } catch (IllegalArgumentException error) {
            throw new ApiException("Respuesta no válida del servidor", 0);
        }
    }

    synchronized void invalidateSession(String authorization) {
        if (token == null || !authorization.equals("Bearer " + token)) return;
        token = null;
        sessionExpired.accept(clearSession.getAsBoolean());
    }

    private static String errorMessage(Object data) {
        if (data instanceof Map<?, ?> map && map.get("detail") instanceof String detail) {
            return detail;
        }
        return "Algo salió mal. Inténtalo de nuevo.";
    }
}
