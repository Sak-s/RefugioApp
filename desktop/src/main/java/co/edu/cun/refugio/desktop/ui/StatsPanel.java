package co.edu.cun.refugio.desktop.ui;

import co.edu.cun.refugio.desktop.model.Stats;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.GridBagLayout;
import java.awt.GridBagConstraints;
import java.awt.Insets;

/** Pestaña de indicadores: tarjetas de totales y gráficos. */
public final class StatsPanel extends JPanel {

    private final JLabel users = number();
    private final JLabel entries = number();
    private final JLabel moods = number();
    private final JLabel completions = number();
    private final BarChart moodChart = new BarChart("Distribución de estados de ánimo", Theme.TEAL);
    private final BarChart monthChart = new BarChart("Actividad del diario por mes", Theme.INDIGO);
    private final BarChart topChart = new BarChart("Ejercicios que más acompañan", Theme.ORANGE);

    public StatsPanel() {
        super(new BorderLayout(0, 18));
        setBackground(Theme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 28, 28, 28));
        moodChart.setExplanation("Cantidad de registros en cada estado de ánimo, no de personas distintas.");
        monthChart.setExplanation("Entradas de diario agrupadas por la fecha registrada en cada entrada.");
        topChart.setExplanation("Hasta cinco ejercicios con más registros de finalización.");
        add(summary(), BorderLayout.NORTH);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(card("Personas registradas", "Cuentas activas en Refugio", "👥", users, Theme.MINT, Theme.TEAL, "Total de cuentas con rol de usuario; excluye administradores."));
        cards.add(card("Entradas de diario", "Registros privados creados", "✎", entries, Theme.SKY, Theme.SKY_TEXT, "Total de entradas de diario; su contenido permanece privado."));
        cards.add(card("Registros de ánimo", "Momentos de seguimiento", "◔", moods, Theme.LAVENDER, Theme.INDIGO, "Total de registros de ánimo; una persona puede registrar varios."));
        cards.add(card("Ejercicios completados", "Prácticas terminadas", "✓", completions, Theme.PEACH, Theme.ORANGE, "Total de finalizaciones registradas, incluidas repeticiones."));
        content.add(cards, BorderLayout.NORTH);

        JPanel charts = new JPanel(new GridBagLayout());
        charts.setOpaque(false);
        GridBagConstraints position = new GridBagConstraints();
        position.fill = GridBagConstraints.BOTH;
        position.weightx = 1;
        position.gridx = 0;
        position.gridy = 0;
        position.insets = new Insets(0, 0, 14, 7);
        charts.add(chartCard(moodChart, "PANORAMA EMOCIONAL", "Vista agregada, sin identificar personas."), position);
        position.gridx = 1;
        position.insets = new Insets(0, 7, 14, 0);
        charts.add(chartCard(monthChart, "USO DEL DIARIO", "Evolución de entradas registradas."), position);
        position.gridx = 0;
        position.gridy = 1;
        position.gridwidth = 2;
        position.insets = new Insets(0, 0, 0, 0);
        charts.add(chartCard(topChart, "PRÁCTICAS DESTACADAS", "Preferencias en ejercicios terminados."), position);
        content.add(charts, BorderLayout.CENTER);
        add(content, BorderLayout.CENTER);
    }

    public void show(Stats stats) {
        users.setText(String.valueOf(stats.totalUsers()));
        entries.setText(String.valueOf(stats.totalEntries()));
        moods.setText(String.valueOf(stats.totalMoodLogs()));
        completions.setText(String.valueOf(stats.totalCompletions()));
        moodChart.setValues(stats.moodDistribution());
        monthChart.setValues(stats.entriesByMonth());
        topChart.setValues(stats.topExercises());
    }

    private static JLabel number() {
        return Theme.label("–", Theme.BIG_NUMBER, Theme.TEXT);
    }

    private static JPanel summary() {
        JPanel summary = Theme.roundedPanel(Theme.NAVY, null, 24, 22);
        summary.setLayout(new BorderLayout(20, 0));
        JPanel copy = new JPanel();
        copy.setOpaque(false);
        copy.setLayout(new BoxLayout(copy, BoxLayout.Y_AXIS));
        JLabel eyebrow = Theme.label("CENTRO DE CONTROL", Theme.OVERLINE, Theme.MINT);
        JLabel title = Theme.label("Indicadores de bienestar", Theme.TITLE.deriveFont(28f), Color.WHITE);
        JLabel subtitle = Theme.label("Consulta la actividad general sin acceder a información personal.", Theme.BODY, new Color(0xCBD5E1));
        copy.add(eyebrow);
        copy.add(javax.swing.Box.createVerticalStrut(5));
        copy.add(title);
        copy.add(javax.swing.Box.createVerticalStrut(4));
        copy.add(subtitle);
        JPanel privacy = Theme.roundedPanel(new Color(0x334155), new Color(0x475569), 18, 14);
        privacy.setLayout(new BoxLayout(privacy, BoxLayout.Y_AXIS));
        privacy.setPreferredSize(new Dimension(250, 76));
        privacy.setMaximumSize(new Dimension(250, 76));
        JLabel privacyTitle = Theme.label("PRIVACIDAD PROTEGIDA", Theme.OVERLINE.deriveFont(13f), Theme.MINT);
        JLabel privacyText = Theme.label("Datos agregados y anónimos", Theme.BODY.deriveFont(java.awt.Font.BOLD, 14f), Color.WHITE);
        privacyTitle.setAlignmentX(CENTER_ALIGNMENT);
        privacyText.setAlignmentX(CENTER_ALIGNMENT);
        privacy.add(javax.swing.Box.createVerticalGlue());
        privacy.add(privacyTitle);
        privacy.add(javax.swing.Box.createVerticalStrut(5));
        privacy.add(privacyText);
        privacy.add(javax.swing.Box.createVerticalGlue());
        summary.add(copy, BorderLayout.CENTER);
        summary.add(privacy, BorderLayout.EAST);
        return summary;
    }

    private static JPanel card(String caption, String detail, String icon, JLabel value, Color accentBackground, Color accent, String tooltip) {
        JPanel card = Theme.roundedPanel(Theme.CARD, Theme.CARD_LINE, 20, 18);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JPanel iconBadge = Theme.roundedPanel(accentBackground, null, 14, 7);
        iconBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 0, 0));
        iconBadge.add(Theme.label(icon, Theme.SUBTITLE, accent));
        top.add(iconBadge, BorderLayout.WEST);
        top.add(Theme.label("TOTAL", Theme.OVERLINE, Theme.MUTED), BorderLayout.EAST);
        card.add(top);
        card.add(javax.swing.Box.createVerticalStrut(12));
        card.add(value);
        card.add(Theme.label(caption, Theme.BODY.deriveFont(java.awt.Font.BOLD), Theme.TEXT_2));
        card.add(javax.swing.Box.createVerticalStrut(3));
        card.add(Theme.label(detail, Theme.BODY.deriveFont(12f), Theme.MUTED));
        card.setToolTipText(tooltip);
        value.setToolTipText(tooltip);
        for (java.awt.Component child : card.getComponents()) {
            if (child instanceof javax.swing.JComponent component) component.setToolTipText(tooltip);
        }
        return card;
    }

    private static JPanel chartCard(BarChart chart, String eyebrow, String description) {
        JPanel card = Theme.roundedPanel(Theme.CARD, Theme.CARD_LINE, 20, 0);
        card.setLayout(new BorderLayout());
        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(18, 20, 0, 20));
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.add(Theme.label(eyebrow, Theme.OVERLINE.deriveFont(13f), Theme.TEAL));
        header.add(javax.swing.Box.createVerticalStrut(5));
        header.add(Theme.label(description, Theme.BODY.deriveFont(14f), Theme.TEXT_2));
        card.add(header, BorderLayout.NORTH);
        card.add(chart, BorderLayout.CENTER);
        card.setMinimumSize(new Dimension(280, 170));
        return card;
    }
}
