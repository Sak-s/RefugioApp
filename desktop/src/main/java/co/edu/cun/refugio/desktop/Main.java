package co.edu.cun.refugio.desktop;

import co.edu.cun.refugio.desktop.ui.LoginFrame;
import co.edu.cun.refugio.desktop.ui.Theme;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/** Punto de entrada de la aplicación de escritorio Refugio. */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) {
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (ClassNotFoundException | InstantiationException | IllegalAccessException
                 | UnsupportedLookAndFeelException ignored) {
            // Si el tema no está disponible se usa el predeterminado de Java.
        }
        UIManager.put("ToolTip.font", Theme.BODY.deriveFont(java.awt.Font.BOLD, 14f));
        UIManager.put("ToolTip.foreground", Theme.TEXT);
        UIManager.put("ToolTip.background", java.awt.Color.WHITE);
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createCompoundBorder(
                javax.swing.BorderFactory.createLineBorder(Theme.TEAL),
                javax.swing.BorderFactory.createEmptyBorder(9, 12, 9, 12)));
        javax.swing.ToolTipManager.sharedInstance().setInitialDelay(450);
        javax.swing.ToolTipManager.sharedInstance().setDismissDelay(12000);
        SwingUtilities.invokeLater(() -> {
            LoginFrame login = new LoginFrame();
            login.setVisible(true);
            login.restoreSession();
        });
    }
}
