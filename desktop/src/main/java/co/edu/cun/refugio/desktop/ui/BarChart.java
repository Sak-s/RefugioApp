package co.edu.cun.refugio.desktop.ui;

import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

/** Gráfico de barras horizontal simple, dibujado con Java2D. */
public final class BarChart extends JPanel {

    private static final int ROW_HEIGHT = 42;

    private final String title;
    private final Color barColor;
    private Map<String, Integer> values = new LinkedHashMap<>();
    private String explanation;
    private float animationProgress = 1f;
    private javax.swing.Timer animation;

    public BarChart(String title) {
        this(title, Theme.TEAL);
    }

    public BarChart(String title, Color barColor) {
        this.title = title;
        this.barColor = barColor;
        setOpaque(false);
        setToolTipText("Gráfico de indicadores");
        setBorder(javax.swing.BorderFactory.createEmptyBorder(20, 20, 20, 20));
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    @Override
    public String getToolTipText(java.awt.event.MouseEvent event) {
        int row = (event.getY() - 50) / ROW_HEIGHT;
        if (event.getY() >= 50 && row >= 0 && row < values.size()) {
            Map.Entry<String, Integer> entry = values.entrySet().stream().skip(row).findFirst().orElse(null);
            if (entry != null) return entry.getKey() + ": " + entry.getValue();
        }
        return explanation;
    }

    public void setValues(Map<String, Integer> newValues) {
        values = new LinkedHashMap<>(newValues);
        setPreferredSize(new Dimension(380, 58 + Math.max(1, values.size()) * ROW_HEIGHT));
        animateBars();
        revalidate();
        repaint();
    }

    private void animateBars() {
        if (animation != null) {
            animation.stop();
        }
        animationProgress = 0f;
        long started = System.nanoTime();
        animation = new javax.swing.Timer(16, event -> {
            float elapsed = Math.min(1f, (System.nanoTime() - started) / 450_000_000f);
            animationProgress = 1f - (1f - elapsed) * (1f - elapsed);
            repaint();
            if (elapsed >= 1f) {
                ((javax.swing.Timer) event.getSource()).stop();
            }
        });
        animation.start();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setFont(Theme.SUBTITLE.deriveFont(17f));
        g.setColor(Theme.TEXT);
        g.drawString(title, 20, 28);
        g.setFont(Theme.BODY);
        if (values.isEmpty()) {
            g.setColor(Theme.TEXT_2);
            g.drawString("Aún no hay datos para mostrar.", 20, 62);
        } else {
            drawBars(g);
        }
        g.dispose();
    }

    private void drawBars(Graphics2D g) {
        int max = values.values().stream().mapToInt(Integer::intValue).max().orElse(1);
        int labelWidth = Math.max(100, Math.min(185, (getWidth() - 40) / 2));
        int barStart = 20 + labelWidth;
        int barSpace = Math.max(0, getWidth() - barStart - 58);
        g.setFont(Theme.BODY.deriveFont(java.awt.Font.BOLD, 14f));
        FontMetrics metrics = g.getFontMetrics();
        int y = 50;
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            int width = max == 0 ? 0 : Math.round(barSpace * (float) entry.getValue() * animationProgress / max);
            g.setColor(Theme.TEXT_2);
            g.drawString(shorten(entry.getKey(), metrics, labelWidth - 12), 20, y + 18);
            g.setColor(Theme.BACKGROUND);
            g.fillRoundRect(barStart, y + 5, barSpace, 14, 14, 14);
            if (width > 0) {
                g.setColor(barColor);
                g.fillRoundRect(barStart, y + 5, width, 14, 14, 14);
            }
            g.setColor(Theme.TEXT);
            g.drawString(String.valueOf(entry.getValue()), barStart + barSpace + 8, y + 18);
            y += ROW_HEIGHT;
        }
    }

    private static String shorten(String text, FontMetrics metrics, int available) {
        String result = text;
        while (metrics.stringWidth(result + "…") > available && !result.isEmpty()) {
            result = result.substring(0, result.length() - 1);
        }
        return result.equals(text) ? text : result + "…";
    }
}
