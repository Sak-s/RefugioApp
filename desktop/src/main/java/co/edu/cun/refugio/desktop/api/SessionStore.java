package co.edu.cun.refugio.desktop.api;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;
import java.util.concurrent.TimeUnit;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

/** Guarda únicamente el token cifrado con la protección de datos del usuario de Windows. */
public final class SessionStore {
    private static final String KEY = "sesion_protegida";
    private static final String SERVER_KEY = "servidor_api";
    private SessionStore() { }

    public static boolean save(String token) {
        Optional<String> encrypted = transform(token, true);
        if (encrypted.isEmpty()) return false;
        try {
            Preferences store = Preferences.userNodeForPackage(SessionStore.class);
            store.put(KEY, encrypted.get()); store.flush(); return true;
        }
        catch (BackingStoreException | SecurityException error) { return false; }
    }

    public static Optional<String> load() {
        try {
            String encrypted = Preferences.userNodeForPackage(SessionStore.class).get(KEY, "");
            return encrypted.isEmpty() ? Optional.empty() : transform(encrypted, false);
        } catch (SecurityException error) { return Optional.empty(); }
    }

    /** Dirección de la API usada en el último inicio de sesión; no es un dato secreto. */
    public static Optional<String> loadServer() {
        try {
            return Optional.ofNullable(Preferences.userNodeForPackage(SessionStore.class).get(SERVER_KEY, null));
        } catch (SecurityException error) { return Optional.empty(); }
    }

    public static void saveServer(String url) {
        try {
            Preferences store = Preferences.userNodeForPackage(SessionStore.class);
            store.put(SERVER_KEY, url); store.flush();
        }
        catch (BackingStoreException | SecurityException error) { /* se usará la dirección por defecto */ }
    }

    public static boolean clear() {
        try {
            Preferences store = Preferences.userNodeForPackage(SessionStore.class);
            store.remove(KEY); store.flush(); return true;
        }
        catch (BackingStoreException | SecurityException error) { return false; }
    }

    private static Optional<String> transform(String input, boolean protect) {
        if (!System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows")) return Optional.empty();
        String operation = protect
                ? "[Convert]::ToBase64String([Security.Cryptography.ProtectedData]::Protect([Text.Encoding]::UTF8.GetBytes($v),$null,[Security.Cryptography.DataProtectionScope]::CurrentUser))"
                : "[Text.Encoding]::UTF8.GetString([Security.Cryptography.ProtectedData]::Unprotect([Convert]::FromBase64String($v),$null,[Security.Cryptography.DataProtectionScope]::CurrentUser))";
        String script = "$ErrorActionPreference='Stop';Add-Type -AssemblyName System.Security;$v=[Console]::In.ReadToEnd();[Console]::Out.Write(" + operation + ")";
        String encoded = Base64.getEncoder().encodeToString(script.getBytes(StandardCharsets.UTF_16LE));
        try {
            Process process = new ProcessBuilder("powershell.exe", "-NoProfile", "-NonInteractive", "-WindowStyle", "Hidden", "-EncodedCommand", encoded)
                    .redirectError(ProcessBuilder.Redirect.DISCARD).start();
            try (var out = process.getOutputStream()) { out.write(input.getBytes(StandardCharsets.UTF_8)); }
            if (!process.waitFor(10, TimeUnit.SECONDS)) { process.destroyForcibly(); return Optional.empty(); }
            if (process.exitValue() != 0) return Optional.empty();
            String result = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            return result.isEmpty() ? Optional.empty() : Optional.of(result);
        } catch (IOException | SecurityException error) { return Optional.empty(); }
        catch (InterruptedException error) { Thread.currentThread().interrupt(); return Optional.empty(); }
    }
}
