package snowride.app.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.RoundRectangle2D;

// Zones défilantes avec des barres de défilement fines et discrètes.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class Defilement {

    // Constructeur privé : la classe ne contient que des méthodes statiques.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    private Defilement() {
    }

    // Enveloppe un composant dans une zone défilante stylée.
    // Entrée : contenu = composant
    // Entrée : fondOpaque = true pour un fond blanc, false pour un fond transparent
    // Sortie : la zone défilante
    public static JScrollPane envelopper(Component contenu, boolean fondOpaque) {
        JScrollPane s = new JScrollPane(contenu);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.setViewportBorder(null);
        s.getViewport().setOpaque(fondOpaque);
        s.getViewport().setBackground(Theme.SURFACE);
        s.setOpaque(fondOpaque);
        s.getVerticalScrollBar().setUI(new UI());
        s.getHorizontalScrollBar().setUI(new UI());
        s.getVerticalScrollBar().setPreferredSize(new Dimension(10, 10));
        s.getHorizontalScrollBar().setPreferredSize(new Dimension(10, 10));
        s.getVerticalScrollBar().setUnitIncrement(18);
        s.getVerticalScrollBar().setOpaque(false);
        s.setCorner(JScrollPane.UPPER_RIGHT_CORNER, null);
        return s;
    }

    // Barre fine arrondie, sans flèches.
    private static final class UI extends BasicScrollBarUI {
        // Bouton flèche du haut de la barre de défilement : on le cache.
        // Entrée : o = l'orientation
        // Sortie : un bouton de taille 0
        @Override
        protected JButton createDecreaseButton(int o) {
            return bouton();
        }

        // Bouton flèche du bas de la barre de défilement : on le cache.
        // Entrée : o = l'orientation
        // Sortie : un bouton de taille 0
        @Override
        protected JButton createIncreaseButton(int o) {
            return bouton();
        }

        // Crée un bouton invisible (taille 0).
        // Entrée : rien
        // Sortie : le bouton
        private JButton bouton() {
            JButton b = new JButton();
            b.setPreferredSize(new Dimension(0, 0));
            b.setMaximumSize(new Dimension(0, 0));
            return b;
        }

        // Dessine le fond de la barre de défilement (ici on ne dessine rien).
        // Entrée : g = l'outil de dessin fourni par Swing
        // Entrée : c = la barre
        // Entrée : r = la zone
        // Sortie : rien
        @Override
        protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
            // piste invisible
        }

        // Dessine le curseur de la barre de défilement (arrondi, plus foncé au survol).
        // Entrée : g0 = l'outil de dessin
        // Entrée : c = la barre
        // Entrée : r = la zone du curseur
        // Sortie : rien
        @Override
        protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
            if (r.isEmpty()) {
                return;
            }
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            g.setColor(isThumbRollover() ? Theme.TEXTE_3 : Theme.BORDURE_FORTE);
            boolean vertical = scrollbar.getOrientation() == JScrollBar.VERTICAL;
            if (vertical) {
                g.fill(new RoundRectangle2D.Float(r.x + 3, r.y + 2, 5, r.height - 4, 5, 5));
            } else {
                g.fill(new RoundRectangle2D.Float(r.x + 2, r.y + 3, r.width - 4, 5, 5, 5));
            }
            g.dispose();
        }
    }
}
