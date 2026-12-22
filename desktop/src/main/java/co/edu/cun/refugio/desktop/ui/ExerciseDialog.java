package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.model.Exercise;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/** Formulario para crear o editar un ejercicio, con validación previa al envío. */
public final class ExerciseDialog extends JDialog {

    private final JTextField titleField = new JTextField(18);
    private final JTextArea descriptionArea = new JTextArea(3, 18);
    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{"respiracion", "calma", "movimiento"});
    private final JComboBox<String> formatBox = new JComboBox<>(new String[]{"guia_visual", "audio", "video", "paso_a_paso"});
    private final JSpinner durationSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 60, 1));
    private final JTextField patternField = new JTextField(10);
    private final JTextArea stepsArea = new JTextArea(5, 18);
    private final JCheckBox activeBox = new JCheckBox("Publicado", true);
    private final JCheckBox featuredBox = new JCheckBox("Destacado");
    private final JLabel errorLabel = Theme.label(" ", Theme.BODY, Theme.DANGER);
    private Exercise result;

    public ExerciseDialog(JFrame owner, Exercise exercise) {
        super(owner, exercise == null ? "Nuevo ejercicio" : "Editar ejercicio", true);
        if (exercise != null) {
            fill(exercise);
        }
        getContentPane().setBackground(Theme.BACKGROUND);
        add(dialogHeader(exercise == null), BorderLayout.NORTH);
        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Theme.CARD);
        form.setBorder(BorderFactory.createEmptyBorder(12, 18, 10, 18));
        styleFields();
        int row = 0;
        row = addRow(form, row, "Título", roundedField(titleField));
        row = addRow(form, row, "Descripción", roundedArea(descriptionArea));
        row = addRow(form, row, "Categoría", roundedField(categoryBox));
        row = addRow(form, row, "Formato", roundedField(formatBox));
        row = addRow(form, row, "Duración (min)", roundedField(durationSpinner));
        row = addRow(form, row, "Patrón respiración", roundedField(patternField));
        row = addRow(form, row, "Pasos (uno por línea)", roundedArea(stepsArea));
        JPanel checks = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        checks.setBackground(Theme.CARD);
        checks.add(activeBox);
        checks.add(featuredBox);
        row = addRow(form, row, "", checks);
        addRow(form, row, "", errorLabel);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(BorderFactory.createEmptyBorder(8, 12, 4, 12));
        formScroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        formScroll.getViewport().setBackground(Theme.CARD);
        formScroll.getVerticalScrollBar().setUnitIncrement(16);
        add(formScroll, BorderLayout.CENTER);
        add(buttons(), BorderLayout.SOUTH);
        setSize(590, 570);
        setMinimumSize(new Dimension(520, 420));
        setLocationRelativeTo(owner);
    }

    private static JPanel dialogHeader(boolean creating) {
        JPanel header = new JPanel();
        header.setBackground(Theme.MINT);
        header.setLayout(new javax.swing.BoxLayout(header, javax.swing.BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 22));
        header.add(Theme.label("CATÁLOGO DE EJERCICIOS", Theme.OVERLINE, Theme.TEAL));
        header.add(javax.swing.Box.createVerticalStrut(5));
        header.add(Theme.label(creating ? "Nuevo ejercicio" : "Editar ejercicio", Theme.TITLE.deriveFont(21f), Theme.TEXT));
        header.add(javax.swing.Box.createVerticalStrut(4));
        header.add(Theme.label("Completa la información de la práctica.", Theme.BODY, Theme.TEXT_2));
        return header;
    }

    private void styleFields() {
        patternField.setToolTipText("Opcional. Usa números separados por guiones, por ejemplo 4-7-8.");
        stepsArea.setToolTipText("Escribe cada paso en una línea distinta; máximo 12 pasos.");
        durationSpinner.setToolTipText("Duración estimada de la práctica, entre 1 y 60 minutos.");
        activeBox.setToolTipText("Si está desmarcado, el ejercicio queda oculto para la comunidad.");
        featuredBox.setToolTipText("Marca este ejercicio como destacado en el catálogo.");
        titleField.setFont(Theme.BODY);
        patternField.setFont(Theme.BODY);
        descriptionArea.setFont(Theme.BODY);
        stepsArea.setFont(Theme.BODY);
        categoryBox.setFont(Theme.BODY);
        formatBox.setFont(Theme.BODY);
        durationSpinner.setFont(Theme.BODY);
        activeBox.setFont(Theme.BODY);
        featuredBox.setFont(Theme.BODY);
        activeBox.setBackground(Theme.CARD);
        featuredBox.setBackground(Theme.CARD);
        titleField.setOpaque(false);
        patternField.setOpaque(false);
        titleField.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
        patternField.setBorder(BorderFactory.createEmptyBorder(7, 10, 7, 10));
        categoryBox.setBackground(Theme.BACKGROUND);
        formatBox.setBackground(Theme.BACKGROUND);
        descriptionArea.setBackground(Theme.BACKGROUND);
        stepsArea.setBackground(Theme.BACKGROUND);
        descriptionArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        stepsArea.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
    }

    private static JPanel roundedField(Component field) {
        JPanel panel = Theme.roundedPanel(Theme.BACKGROUND, Theme.LINE, 16, 2);
        panel.setLayout(new BorderLayout());
        panel.add(field, BorderLayout.CENTER);
        return panel;
    }

    private static JPanel roundedArea(JTextArea area) {
        JScrollPane scroll = new JScrollPane(area);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.getViewport().setBackground(Theme.BACKGROUND);
        return roundedField(scroll);
    }

    /** Muestra el diálogo y devuelve el ejercicio solo si el usuario lo guardó. */
    public Optional<Exercise> ask() {
        setVisible(true);
        return Optional.ofNullable(result);
    }

    private JPanel buttons() {
        JButton cancel = Theme.secondaryButton("Cancelar");
        JButton save = Theme.primaryButton("Guardar");
        cancel.addActionListener(event -> dispose());
        save.addActionListener(event -> save());
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 5));
        panel.setBackground(Theme.CARD);
        panel.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        panel.add(cancel);
        panel.add(save);
        getRootPane().setDefaultButton(save);
        return panel;
    }

    private void fill(Exercise exercise) {
        titleField.setText(exercise.title());
        descriptionArea.setText(exercise.description());
        categoryBox.setSelectedItem(exercise.category());
        formatBox.setSelectedItem(exercise.format());
        durationSpinner.setValue(exercise.durationMin());
        patternField.setText(exercise.breathingPattern() == null ? "" : exercise.breathingPattern());
        stepsArea.setText(String.join("\n", exercise.steps()));
        activeBox.setSelected(exercise.active());
        featuredBox.setSelected(exercise.featured());
    }

    private void save() {
        Exercise candidate = new Exercise(
                null,
                titleField.getText().trim(),
                descriptionArea.getText().trim(),
                (String) categoryBox.getSelectedItem(),
                (String) formatBox.getSelectedItem(),
                (Integer) durationSpinner.getValue(),
                parseSteps(stepsArea.getText()),
                patternField.getText().trim(),
                featuredBox.isSelected(),
                activeBox.isSelected());
        Optional<String> problem = validate(candidate);
        if (problem.isPresent()) {
            errorLabel.setText(problem.get());
            return;
        }
        result = candidate;
        dispose();
    }

    public static List<String> parseSteps(String text) {
        return Arrays.stream(text.split("\\R")).map(String::trim).filter(step -> !step.isEmpty()).toList();
    }

    public static Optional<String> validate(Exercise exercise) {
        if (exercise.title().length() < 3) {
            return Optional.of("El título debe tener al menos 3 caracteres.");
        }
        if (exercise.description().length() < 5) {
            return Optional.of("Escribe una descripción más completa.");
        }
        String pattern = exercise.breathingPattern();
        if (pattern != null && !pattern.isBlank() && !pattern.matches("\\d{1,2}(-\\d{1,2}){1,3}")) {
            return Optional.of("El patrón debe tener el formato 4-7-8.");
        }
        return Optional.empty();
    }

    private static int addRow(JPanel form, int row, String label, Component field) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.insets = new Insets(5, 4, 5, 12);
        constraints.anchor = GridBagConstraints.NORTHWEST;
        constraints.gridy = row;
        constraints.gridx = 0;
        JLabel caption = Theme.label(label, Theme.BODY.deriveFont(java.awt.Font.BOLD), Theme.TEXT_2);
        caption.setLabelFor(field);
        form.add(caption, constraints);
        constraints.gridx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.weightx = 1;
        form.add(field, constraints);
        return row + 1;
    }
}
