package co.edu.cun.refugio.desktop.api;

import java.lang.reflect.Proxy;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/** Comprueba qué pide el cliente a la API, con un transporte simulado (sin red). */
public final class AccountRequestsTest {
    private AccountRequestsTest() { }

    public static void logoutIsLocal() {
        List<String> calls = new ArrayList<>();
        AtomicInteger cleared = new AtomicInteger();
        ApiClient client = client(calls, cleared);
        client.restoreSession("token");
        calls.clear();
        client.logout();
        if (!calls.isEmpty() || client.sessionToken() != null || cleared.get() != 1)
            throw new AssertionError("Debe borrar la sesión local sin pedir nada: " + calls);
    }

    public static void requests() {
        List<String> calls = new ArrayList<>();
        ApiClient client = client(calls, new AtomicInteger());
        client.forgotPassword("admin@example.com");
        client.resetPassword("codigo-de-prueba", "Nueva1234");
        client.patch("/api/auth/me", java.util.Map.of("name", "Nuevo"));
        client.requestEmailChange("nuevo@example.com", "Prueba123");
        client.restoreSession("token");
        client.verifyEmailChange("123456");
        List<String> expected = List.of("POST /api/auth/forgot-password", "POST /api/auth/reset-password",
                "PATCH /api/auth/me", "POST /api/auth/me/email", "GET /api/auth/me", "POST /api/auth/me/email/verify");
        if (!calls.equals(expected)) throw new AssertionError("Rutas inesperadas: " + calls);
        if (!"nuevo-token".equals(client.sessionToken())) throw new AssertionError("No conservó el token nuevo");
    }

    @SuppressWarnings("unchecked")
    private static ApiClient client(List<String> calls, AtomicInteger cleared) {
        HttpResponse<String> response = (HttpResponse<String>) Proxy.newProxyInstance(
                HttpResponse.class.getClassLoader(), new Class<?>[]{HttpResponse.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "statusCode" -> 200;
                    case "body" -> "{\"message\":\"ok\",\"access_token\":\"nuevo-token\"}";
                    default -> null;
                });
        return new ApiClient("http://example.test", () -> { cleared.incrementAndGet(); return true; }, token -> true,
                request -> {
                    calls.add(request.method() + " " + request.uri().getPath());
                    return response;
                });
    }
}
