package co.edu.cun.refugio.desktop.ui;

import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.ImageIcon;
import java.awt.Image;
import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Arc2D;

/** Indicador de espera fluido; su movimiento no representa un porcentaje ficticio. */
final class EntryLoader extends JPanel {
    private final Timer timer = new Timer(16, event -> repaint());
    private long started;
    private final Image leaf;

    EntryLoader() {
        java.net.URL resource = EntryLoader.class.getResource("/images/entry-leaf.png");
        leaf = resource == null ? null : new ImageIcon(resource).getImage().getScaledInstance(42, 42, Image.SCALE_SMOOTH);
        setOpaque(false);
        setPreferredSize(new Dimension(88, 88));
        setMaximumSize(new Dimension(88, 88));
        getAccessibleContext().setAccessibleName("Acceso a Refugio en curso");
    }

    void setRunning(boolean running) {
        if (running) { started = System.nanoTime(); timer.start(); }
        else timer.stop();
        repaint();
    }

    @Override public void removeNotify() { timer.stop(); super.removeNotify(); }

    @Override protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.translate((getWidth() - 88) / 2.0, (getHeight() - 88) / 2.0);
        g.setColor(Theme.MINT);
        g.fillOval(12, 12, 64, 64);
        g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(Theme.LINE);
        g.drawOval(3, 3, 82, 82);
        double elapsed = (System.nanoTime() - started) / 1_000_000_000.0;
        g.setColor(Theme.TEAL);
        g.draw(new Arc2D.Double(3, 3, 82, 82, 90 - elapsed * 480, 225, Arc2D.OPEN));
        if (leaf != null) g.drawImage(leaf, 23, 23, this);
        g.dispose();
    }
}
