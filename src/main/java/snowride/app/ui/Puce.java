package snowride.app.ui;

import javax.swing.JToggleButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

// Puce de filtre activable (comme les filtres d'une application mobile) avec une pastille
// de couleur facultative.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Puce extends JToggleButton {
    private static final long serialVersionUID = 1L;
    private final Color pastille;

    // Crée une puce.
    // Entrée : texte = le texte
    // Entrée : pastille = couleur de la pastille (null = aucune)
    // Entrée : active = état initial
    // Sortie : rien (constructeur : il crée l'objet)
    public Puce(String texte, Color pastille, boolean active) {
        super(texte, active);
        this.pastille = pastille;
        setFont(Theme.police(Theme.MOYEN, 12.5f));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 26 + (pastille != null ? 14 : 0) + (isSelected() ? 0 : 0), 32);
    }

    // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
    // Entrée : rien
    // Sortie : la taille maximale
    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        boolean sel = isSelected();
        boolean survol = getModel().isRollover();
        Color teinte = pastille != null ? pastille : Theme.PRIMAIRE;
        RoundRectangle2D.Float f = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1,
                getHeight(), getHeight());
        g.setColor(sel ? Theme.eclaircir(teinte, 0.88) : survol ? Theme.SURFACE_2 : Theme.SURFACE);
        g.fill(f);
        g.setColor(sel ? Theme.alpha(teinte, 150) : Theme.BORDURE);
        g.draw(f);
        int x = 13;
        if (pastille != null) {
            g.setColor(sel ? pastille : Theme.alpha(pastille, 90));
            g.fill(new Ellipse2D.Float(x, getHeight() / 2f - 4.5f, 9, 9));
            x += 15;
        }
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        g.setColor(sel ? Theme.TEXTE : Theme.TEXTE_3);
        g.drawString(getText(), x, (getHeight() + fm.getAscent() - fm.getDescent()) / 2f);
        g.dispose();
    }
}
