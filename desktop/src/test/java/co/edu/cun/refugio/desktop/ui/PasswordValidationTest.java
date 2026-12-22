package co.edu.cun.refugio.desktop.ui;

public final class PasswordValidationTest {
    private PasswordValidationTest() { }
    public static void verify() {
        check("Anterior1", "Nueva123", "Nueva123", true);
        check("", "Nueva123", "Nueva123", false);
        check("Anterior1", "Corta1", "Corta1", false);
        check("Anterior1", "sololetras", "sololetras", false);
        check("Anterior1", "12345678", "12345678", false);
        check("Anterior1", "Nueva123", "Diferente1", false);
        check("Anterior1", "Anterior1", "Anterior1", false);
        check("Anterior1", "a1" + "x".repeat(71), "a1" + "x".repeat(71), false);
    }
    private static void check(String oldValue, String newValue, String confirmation, boolean valid) {
        if (PasswordDialog.validate(oldValue, newValue, confirmation).isEmpty() != valid)
            throw new AssertionError("Validación incorrecta para el caso de prueba");
    }
}
