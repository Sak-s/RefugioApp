package co.edu.cun.refugio.desktop.ui;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.KeyEvent;

/** Confirmación compartida para acciones de eliminación. */
public final class ConfirmDeleteDialog extends JDialog {
    private boolean confirmed;

    private ConfirmDeleteDialog(JFrame owner, String section, String title, String question, String warning) {
        super(owner, title, true);
        JPanel header = new JPanel();
        header.setBackground(Theme.MINT);
        header.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(Theme.label(section, Theme.OVERLINE, Theme.TEAL));
        header.add(Box.createVerticalStrut(5));
        header.add(Theme.label(title, Theme.TITLE.deriveFont(21f), Theme.TEXT));
        JPanel content = new JPanel();
        content.setBackground(Theme.CARD);
        content.setBorder(BorderFactory.createEmptyBorder(20, 24, 16, 24));
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.add(message(question, Theme.TEXT, Theme.BODY.deriveFont(Font.BOLD)));
        content.add(Box.createVerticalStrut(12));
        content.add(message(warning, Theme.TEXT_2, Theme.BODY));
        JPanel footer = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 10));
        footer.setBackground(Theme.CARD);
        JButton cancel = Theme.secondaryButton("Cancelar");
        JButton delete = Theme.actionButton("Eliminar", Theme.DANGER, java.awt.Color.WHITE);
        cancel.addActionListener(event -> dispose());
        delete.addActionListener(event -> { confirmed = true; dispose(); });
        footer.add(cancel); footer.add(delete);
        getRootPane().setDefaultButton(cancel);
        getRootPane().registerKeyboardAction(event -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                javax.swing.JComponent.WHEN_IN_FOCUSED_WINDOW);
        add(header, BorderLayout.NORTH);
        add(content, BorderLayout.CENTER);
        add(footer, BorderLayout.SOUTH);
        setMinimumSize(new Dimension(440, 260));
        setSize(540, 300);
        setLocationRelativeTo(owner);
    }

    private static JTextArea message(String text, java.awt.Color color, Font font) {
        JTextArea area = new JTextArea(text);
        area.setFont(font);
        area.setForeground(color);
        area.setOpaque(false);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setAlignmentX(LEFT_ALIGNMENT);
        return area;
    }

    public static boolean ask(JFrame owner, String section, String title, String question, String warning) {
        ConfirmDeleteDialog dialog = new ConfirmDeleteDialog(owner, section, title, question, warning);
        dialog.setVisible(true);
        return dialog.confirmed;
    }
}
