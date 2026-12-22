package co.edu.cun.refugio.desktop;

import java.util.prefs.AbstractPreferences;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;
import java.util.prefs.PreferencesFactory;

/** Almacenamiento aislado que simula el rechazo de Windows al borrar una sesión. */
public final class FailingPreferencesFactory implements PreferencesFactory {
    private final Preferences root = new Store(null, "");
    @Override public Preferences userRoot() { return root; }
    @Override public Preferences systemRoot() { return root; }

    private static final class Store extends AbstractPreferences {
        Store(AbstractPreferences parent, String name) { super(parent, name); }
        @Override protected void putSpi(String key, String value) { }
        @Override protected String getSpi(String key) { return null; }
        @Override protected void removeSpi(String key) { }
        @Override protected void removeNodeSpi() { }
        @Override protected String[] keysSpi() { return new String[0]; }
        @Override protected String[] childrenNamesSpi() { return new String[0]; }
        @Override protected AbstractPreferences childSpi(String name) { return new Store(this, name); }
        @Override protected void syncSpi() { }
        @Override protected void flushSpi() throws BackingStoreException { throw new BackingStoreException("Simulated storage rejection"); }
    }

    public static void main(String[] args) {
        if (co.edu.cun.refugio.desktop.api.SessionStore.clear()) {
            throw new AssertionError("No se debe informar éxito si falla el borrado persistente");
        }
        System.out.println("Fallo de almacenamiento local detectado correctamente; no se usó el registro real.");
    }
}
