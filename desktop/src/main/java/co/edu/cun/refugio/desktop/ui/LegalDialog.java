package co.edu.cun.refugio.desktop.ui;

import javax.swing.*;
import java.awt.*;

/** Ventana de lectura para los textos legales, con el mismo estilo del panel. */
final class LegalDialog extends JDialog {

    private static final int TEXT_WIDTH = 490;
    private static final int CALLOUT_PADDING = 14;

    LegalDialog(Window owner, LegalTexts.Document document) {
        super(owner, document.title(), ModalityType.APPLICATION_MODAL);

        JPanel header = column(Theme.MINT);
        header.setBorder(BorderFactory.createEmptyBorder(20, 32, 20, 32));
        add(header, Theme.label("REFUGIO", Theme.OVERLINE, Theme.TEAL), 4);
        add(header, Theme.label(document.title(), Theme.TITLE.deriveFont(24f), Theme.TEXT), 0);

        Body body = new Body();
        body.setBorder(BorderFactory.createEmptyBorder(22, 32, 12, 32));
        for (LegalTexts.Section section : document.sections()) {
            if (!section.heading().isEmpty()) {
                add(body, Theme.label(section.heading(), Theme.SUBTITLE.deriveFont(16f), Theme.TEAL), 6);
            }
            JTextArea text = paragraph(section.body(), Theme.BODY, Theme.TEXT_2,
                    section.highlight() ? TEXT_WIDTH - 2 * CALLOUT_PADDING : TEXT_WIDTH);
            if (section.highlight()) {
                JPanel callout = Theme.roundedPanel(Theme.SKY, null, 16, CALLOUT_PADDING);
                callout.setLayout(new BorderLayout());
                callout.add(text);
                add(body, callout, 18);
            } else {
                add(body, text, 18);
            }
        }
        add(body, paragraph(document.footnote(), Theme.BODY.deriveFont(13f), Theme.MUTED, TEXT_WIDTH), 0);

        JScrollPane scroll = new JScrollPane(body);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.CARD);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.getVerticalScrollBar().setUnitIncrement(16);

        JButton close = Theme.primaryButton("Entendido");
        close.addActionListener(event -> dispose());
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 14));
        footer.setBackground(Theme.CARD);
        footer.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE));
        footer.add(close);

        add(header, BorderLayout.NORTH);
        add(scroll, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(close);
        getRootPane().registerKeyboardAction(event -> dispose(),
                KeyStroke.getKeyStroke(java.awt.event.KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(600, 560);
        setResizable(false);
        setLocationRelativeTo(owner);
    }

    private static JPanel column(Color background) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(background);
        return panel;
    }

    private static void add(JPanel panel, JComponent component, int gap) {
        component.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(component);
        panel.add(Box.createVerticalStrut(gap));
    }

    /** Párrafo de ancho fijo: la altura se calcula ya con los saltos de línea. */
    private static JTextArea paragraph(String value, Font font, Color color, int width) {
        JTextArea text = new JTextArea(value) {
            @Override public Dimension getPreferredSize() {
                if (getWidth() != width) setSize(width, Short.MAX_VALUE);
                return new Dimension(width, super.getPreferredSize().height);
            }

            @Override public Dimension getMaximumSize() { return getPreferredSize(); }
        };
        text.setFont(font);
        text.setForeground(color);
        text.setEditable(false);
        text.setFocusable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setOpaque(false);
        text.setBorder(BorderFactory.createEmptyBorder());
        return text;
    }

    /** Se ajusta al ancho de la ventana para que los párrafos hagan salto de línea. */
    private static final class Body extends JPanel implements Scrollable {
        Body() {
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBackground(Theme.CARD);
        }

        @Override public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        @Override public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) { return 16; }
        @Override public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(16, visible.height - 16);
        }
        @Override public boolean getScrollableTracksViewportWidth() { return true; }
        @Override public boolean getScrollableTracksViewportHeight() { return false; }
    }
}
