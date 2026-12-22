package co.edu.cun.refugio.desktop.api;

import java.net.http.HttpResponse;
import java.lang.reflect.Proxy;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

public final class SessionRegressionTest {
    private SessionRegressionTest() { }

    public static void verify() {
        AtomicInteger cleared = new AtomicInteger();
        AtomicInteger notified = new AtomicInteger();
        ApiClient client = new ApiClient("http://example.test", () -> { cleared.incrementAndGet(); return true; }, request -> response());
        client.onSessionExpired(success -> notified.incrementAndGet());
        try { client.restoreSession("token"); throw new AssertionError("Se esperaba un 401"); }
        catch (SessionExpiredException expected) { /* sesión invalidada */ }
        if (client.sessionToken() != null || cleared.get() != 1 || notified.get() != 1)
            throw new AssertionError("Debe borrar y notificar una vez");
        client.invalidateSession("Bearer token");
        if (cleared.get() != 1 || notified.get() != 1) throw new AssertionError("Notificación duplicada");
        verifyUserFields();
    }

    private static void verifyUserFields() {
        for (String json : new String[]{"{\"phone\":null,\"pending_email\":null}",
                "{\"phone\":\"123\",\"pending_email\":\"nuevo@ejemplo.com\"}"}) {
            Map<?, ?> user = (Map<?, ?>) Json.parse(json);
            if (!user.containsKey("phone") || !user.containsKey("pending_email")) throw new AssertionError("Campos ausentes");
            if (json.contains("123") && (!"123".equals(user.get("phone")) || !"nuevo@ejemplo.com".equals(user.get("pending_email"))))
                throw new AssertionError("Valores incorrectos");
            if (!json.contains("123") && (user.get("phone") != null || user.get("pending_email") != null))
                throw new AssertionError("Valores nulos incorrectos");
        }
    }

    @SuppressWarnings("unchecked")
    private static HttpResponse<String> response() {
        return (HttpResponse<String>) Proxy.newProxyInstance(HttpResponse.class.getClassLoader(), new Class<?>[]{HttpResponse.class},
                (proxy, method, args) -> switch (method.getName()) {
                    case "statusCode" -> 401;
                    case "body" -> "{\"detail\":\"No autorizado\"}";
                    default -> null;
                });
    }
}
