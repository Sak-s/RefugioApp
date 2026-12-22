package co.edu.cun.refugio.desktop.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Colores, fuentes y utilidades visuales compartidas (tokens de Figma; ver docs/diseno/tokens.md). */
public final class Theme {

    public static final int ADMIN_WINDOW_WIDTH = 1100;
    public static final int ADMIN_WINDOW_HEIGHT = 640;
    public static final int ADMIN_WINDOW_INITIAL_HEIGHT = 680;

    public static final Color BACKGROUND = new Color(0xF8FAFC);
    public static final Color CARD = Color.WHITE;
    public static final Color CARD_LINE = new Color(0xF1F5F9);
    public static final Color TEXT = new Color(0x1E293B);
    public static final Color TEXT_2 = new Color(0x334155);
    public static final Color MUTED = new Color(0x64748B);
    public static final Color LINE = new Color(0xE2E8F0);
    /** #0d9488 de Figma oscurecido para cumplir contraste AA con texto blanco. */
    public static final Color TEAL = new Color(0x0A7F74);
    public static final Color TEAL_ACCENT = new Color(0x0D9488);
    public static final Color MINT = new Color(0xE6F6F2);
    public static final Color SKY = new Color(0xE0F2FE);
    public static final Color SKY_TEXT = new Color(0x1D4ED8);
    public static final Color LAVENDER = new Color(0xECEFFD);
    public static final Color INDIGO = new Color(0x4F46E5);
    public static final Color PEACH = new Color(0xFFEDD5);
    public static final Color ORANGE = new Color(0xC2410C);
    public static final Color NAVY = new Color(0x1E293B);
    public static final Color DANGER = new Color(0xBE123C);
    public static final Color DANGER_BG = new Color(0xFFE4E6);

    private static final String FAMILY = preferredFamily();
    public static final Font TITLE = new Font(FAMILY, Font.BOLD, 30);
    public static final Font SUBTITLE = new Font(FAMILY, Font.BOLD, 18);
    public static final Font BODY = new Font(FAMILY, Font.PLAIN, 15);
    public static final Font BIG_NUMBER = new Font(FAMILY, Font.BOLD, 34);
    public static final Font OVERLINE = new Font(FAMILY, Font.BOLD, 12);

    /** Usa Nunito (la tipografía del diseño) si está instalada; si no, la sans-serif del sistema. */
    private static String preferredFamily() {
        if (GraphicsEnvironment.isHeadless()) {
            return Font.SANS_SERIF;
        }
        String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames();
        return Arrays.asList(installed).contains("Nunito") ? "Nunito" : Font.SANS_SERIF;
    }

    private Theme() {
    }

    /** Windows elige la resolución adecuada para la ventana y la barra de tareas. */
    public static void applyWindowIcon(java.awt.Window window) {
        java.net.URL resource = Theme.class.getResource("/images/app-icon.png");
        if (resource == null) return;
        java.awt.Image original = new javax.swing.ImageIcon(resource).getImage();
        java.util.List<java.awt.Image> icons = new java.util.ArrayList<>();
        for (int size : new int[]{16, 24, 32, 48, 64, 128, 256}) {
            icons.add(original.getScaledInstance(size, size, java.awt.Image.SCALE_SMOOTH));
        }
        window.setIconImages(icons);
    }

    public static JButton primaryButton(String text) {
        return button(text, TEAL, Color.WHITE);
    }

    public static JButton secondaryButton(String text) {
        return button(text, MINT, TEAL);
    }

    public static JButton dangerButton(String text) {
        return button(text, DANGER_BG, DANGER);
    }

    public static JButton actionButton(String text, Color background, Color foreground) {
        return button(text, background, foreground);
    }

    private static JButton button(String text, Color background, Color foreground) {
        JButton button = new RoundedButton(text, background);
        button.setBackground(background);
        button.setForeground(foreground);
        button.setFont(BODY.deriveFont(Font.BOLD));
        button.setFocusPainted(false);
        button.setContentAreaFilled(false);
        button.setOpaque(false);
        button.setBorder(BorderFactory.createEmptyBorder(12, 22, 12, 22));
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return button;
    }

    public static JLabel label(String text, Font font, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(font);
        label.setForeground(color);
        return label;
    }

    public static void asCard(JComponent component) {
        component.setBackground(CARD);
        component.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(CARD_LINE, 1, true),
                BorderFactory.createEmptyBorder(24, 24, 24, 24)));
    }

    /** Panel con borde suavemente redondeado, coherente con las tarjetas del sistema. */
    public static JPanel roundedPanel(Color background, Color border, int radius, int padding) {
        JPanel panel = new RoundedPanel(background, border, radius);
        panel.setBorder(BorderFactory.createEmptyBorder(padding, padding, padding, padding));
        return panel;
    }

    private static final class RoundedPanel extends JPanel {
        private final Color fill;
        private final Color outline;
        private final int radius;

        RoundedPanel(Color fill, Color outline, int radius) {
            this.fill = fill;
            this.outline = outline;
            this.radius = radius;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(fill);
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (outline != null) {
                g.setColor(outline);
                g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            }
            g.dispose();
            super.paintComponent(graphics);
        }
    }

    /** Botón redondeado con respuesta visual al pasar el cursor o pulsarlo. */
    private static final class RoundedButton extends JButton {
        private final Color base;
        private boolean hovered;
        private float hoverProgress;
        private final Timer hoverTimer;

        RoundedButton(String text, Color base) {
            super(text);
            this.base = base;
            hoverTimer = new Timer(15, event -> animateHover());
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent event) {
                    hovered = true;
                    hoverTimer.start();
                }

                @Override
                public void mouseExited(MouseEvent event) {
                    hovered = false;
                    hoverTimer.start();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float factor = getModel().isPressed() ? .84f : 1f - (.07f * hoverProgress);
            g.setColor(tint(base, factor));
            g.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            g.dispose();
            super.paintComponent(graphics);
        }

        private void animateHover() {
            float target = hovered ? 1f : 0f;
            hoverProgress += (target - hoverProgress) * .28f;
            if (Math.abs(target - hoverProgress) < .02f) {
                hoverProgress = target;
                hoverTimer.stop();
            }
            repaint();
        }
    }

    private static Color tint(Color color, float factor) {
        return new Color(Math.round(color.getRed() * factor), Math.round(color.getGreen() * factor),
                Math.round(color.getBlue() * factor));
    }

    public static void showError(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Refugio", JOptionPane.ERROR_MESSAGE);
    }

    /** Ejecuta una llamada a la API fuera del hilo de la interfaz para no congelarla. */
    public static <T> void runAsync(Supplier<T> task, Consumer<T> onSuccess, Consumer<String> onError) {
        new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() {
                return task.get();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (ExecutionException error) {
                    if (!(error.getCause() instanceof co.edu.cun.refugio.desktop.api.SessionExpiredException)) {
                        onError.accept(error.getCause().getMessage());
                    }
                } catch (InterruptedException error) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }
}
