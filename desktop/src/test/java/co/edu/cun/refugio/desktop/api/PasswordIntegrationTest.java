package co.edu.cun.refugio.desktop.api;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/** Solo contra una API de pruebas: crea una cuenta nueva, nunca usa el administrador. */
public final class PasswordIntegrationTest {
    private PasswordIntegrationTest() { }
    public static void verify(String url) {
        AtomicReference<String> saved = new AtomicReference<>();
        ApiClient client = new ApiClient(url, () -> { saved.set(null); return true; }, token -> { saved.set(token); return true; }, null);
        String email = "test-" + UUID.randomUUID() + "@example.com";
        @SuppressWarnings("unchecked") Map<String, Object> registered = (Map<String, Object>) client.post("/api/auth/register",
                Map.of("name", "Cuenta de prueba", "email", email, "password", "Anterior123", "accept_terms", true));
        String oldToken = (String) registered.get("access_token");
        client.restoreSession(oldToken);
        try { client.changePassword("Incorrecta1", "Nueva1234"); throw new AssertionError("Aceptó una contraseña incorrecta"); }
        catch (ApiException error) {
            if (error.status() != 400 || !error.getMessage().contains("actual")) throw error;
        }
        if (!oldToken.equals(client.sessionToken())) throw new AssertionError("Se cerró la sesión por un error de contraseña");
        if (!client.changePassword("Anterior123", "Nueva1234")) throw new AssertionError("No se guardó el token nuevo");
        if (oldToken.equals(saved.get()) || !saved.get().equals(client.sessionToken())) throw new AssertionError("Token no renovado");
        ApiClient oldSession = new ApiClient(url, () -> true);
        try { oldSession.restoreSession(oldToken); throw new AssertionError("El token viejo sigue activo"); }
        catch (SessionExpiredException expected) { /* el token anterior fue revocado */ }
        if (!email.equals(client.getObject("/api/auth/me").get("email"))) throw new AssertionError("El token nuevo no funciona");
        client.delete("/api/auth/me");
    }
}
