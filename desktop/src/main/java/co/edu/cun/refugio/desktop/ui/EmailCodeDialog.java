package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.api.ApiClient;
import javax.swing.*;
import java.awt.*;

/** Confirma el cambio de correo con el código de 6 dígitos enviado al correo nuevo. */
public final class EmailCodeDialog extends JDialog {
    private final ApiClient client;
    private final JTextField code = new JTextField(10);
    private final JLabel message = Theme.label(" ", Theme.BODY, Theme.TEXT_2);
    private final JButton confirm = Theme.primaryButton("Confirmar");
    private boolean verified;

    public EmailCodeDialog(Window owner, ApiClient client, String sentMessage) {
        super(owner, "Verificar correo", ModalityType.APPLICATION_MODAL);
        this.client = client;
        JPanel form = Theme.roundedPanel(Theme.CARD, Theme.LINE, 20, 24);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        JLabel label = Theme.label("Código de verificación", Theme.BODY, Theme.TEXT);
        label.setLabelFor(code);
        code.setFont(Theme.BODY);
        code.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        JButton resend = Theme.secondaryButton("Reenviar código");
        JButton cancel = Theme.secondaryButton("Cancelar cambio");
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(cancel);
        actions.add(resend);
        actions.add(confirm);
        for (JComponent component : new JComponent[]{message, label, code, actions}) {
            component.setAlignmentX(Component.LEFT_ALIGNMENT);
            form.add(component);
            form.add(Box.createVerticalStrut(10));
        }
        confirm.addActionListener(event -> submit());
        resend.addActionListener(event -> Theme.runAsync(client::resendEmailCode, this::show, this::showError));
        cancel.addActionListener(event -> Theme.runAsync(client::cancelEmailChange, done -> dispose(), this::showError));
        setContentPane(form);
        getRootPane().setDefaultButton(confirm);
        show(sentMessage);
        setLocationRelativeTo(owner);
    }

    public boolean verified() {
        return verified;
    }

    private void submit() {
        String value = code.getText().trim();
        if (!value.matches("\\d{6}")) {
            showError("El código tiene 6 dígitos.");
            return;
        }
        confirm.setEnabled(false);
        Theme.runAsync(() -> client.verifyEmailChange(value), saved -> {
            verified = true;
            dispose();
            String text = "Correo actualizado. Cerramos tus otras sesiones.";
            if (!saved) text += " No se pudo guardar la nueva sesión en Windows; tendrás que iniciar sesión la próxima vez.";
            JOptionPane.showMessageDialog(getOwner(), text);
        }, failure -> {
            confirm.setEnabled(true);
            showError(failure);
        });
    }

    private void show(String text) {
        display(text, Theme.TEXT_2);
    }

    private void showError(String text) {
        display(text, Theme.DANGER);
    }

    private void display(String text, Color color) {
        message.setForeground(color);
        message.setText("<html><body style='width:320px'>" + text.replace("&", "&amp;").replace("<", "&lt;") + "</body></html>");
        pack();
    }
}
