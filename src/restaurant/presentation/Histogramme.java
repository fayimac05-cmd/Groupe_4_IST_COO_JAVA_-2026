package restaurant.presentation;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.LongFunction;
import javax.swing.JPanel;

/** Graphique à barres horizontales dessiné avec Java 2D. */
class Histogramme extends JPanel {
    private static final long serialVersionUID = 1L;
    private static final int PAS = 30;
    private final transient Map<String, Long> valeurs = new LinkedHashMap<>();
    private transient LongFunction<String> format = String::valueOf;

    void afficher(Map<String, Long> nouvelles, LongFunction<String> nouveauFormat) {
        valeurs.clear();
        valeurs.putAll(nouvelles);
        format = nouveauFormat;
        setPreferredSize(new Dimension(400, valeurs.size() * PAS + 20));
        revalidate();
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        if (valeurs.isEmpty()) {
            g2.drawString("Aucune vente sur cette période.", 12, 24);
        }
        long max = valeurs.values().stream().mapToLong(Long::longValue).max().orElse(1);
        int largeur = Math.max(50, getWidth() - 330);
        int y = 10;
        for (Map.Entry<String, Long> e : valeurs.entrySet()) {
            int barre = (int) Math.max(2, largeur * e.getValue() / max);
            g2.setColor(getForeground());
            g2.drawString(e.getKey(), 10, y + 15);
            g2.setColor(new Color(46, 125, 110));
            g2.fillRoundRect(200, y + 2, barre, 18, 6, 6);
            g2.setColor(getForeground());
            g2.drawString(format.apply(e.getValue()), 208 + barre, y + 15);
            y += PAS;
        }
        g2.dispose();
    }
}
