package snowride.app.ui;

import javax.swing.JComponent;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import java.awt.BasicStroke;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Compteur « − valeur + » pour saisir un entier borné (durée, nombre de descentes...).
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Compteur extends JComponent {
    private static final long serialVersionUID = 1L;
    private int valeur;
    private final int min;
    private final int max;
    private final int pas;
    private final String suffixe;
    private final transient List<ChangeListener> ecouteurs = new ArrayList<>();

    // Crée le compteur.
    // Entrée : valeur = valeur initiale
    // Entrée : min = minimum
    // Entrée : max = maximum
    // Entrée : pas = incrément
    // Entrée : suffixe = unité affichée après la valeur (ex. « min »)
    // Sortie : rien (constructeur : il crée l'objet)
    public Compteur(int valeur, int min, int max, int pas, String suffixe) {
        this.valeur = valeur;
        this.min = min;
        this.max = max;
        this.pas = pas;
        this.suffixe = suffixe;
        setFont(Theme.police(Theme.DEMI, 13.5f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            // Appelée quand on appuie sur le bouton de la souris.
            // Entrée : e = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mousePressed(MouseEvent e) {
                if (!isEnabled()) {
                    return;
                }
                if (e.getX() < 36) {
                    setValeur(valeur - pas);
                } else if (e.getX() > getWidth() - 36) {
                    setValeur(valeur + pas);
                }
            }
        });
    }

    // Renvoie la valeur.
    // Entrée : rien
    // Sortie : la valeur courante
    public int getValeur() {
        return valeur;
    }

    // Modifie la valeur (bornée entre min et max).
    // Entrée : v = nouvelle valeur
    // Sortie : rien
    public void setValeur(int v) {
        int n = Math.max(min, Math.min(max, v));
        if (n != valeur) {
            valeur = n;
            repaint();
            for (ChangeListener l : ecouteurs) {
                l.stateChanged(new ChangeEvent(this));
            }
        }
    }

    // Ajoute un écouteur de changement.
    // Entrée : l = écouteur
    // Sortie : rien
    public void addChangeListener(ChangeListener l) {
        ecouteurs.add(l);
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(150, 40);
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
        int w = getWidth();
        int h = getHeight();
        RoundRectangle2D.Float f = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 10, 10);
        g.setColor(isEnabled() ? Theme.SURFACE : Theme.SURFACE_2);
        g.fill(f);
        g.setColor(Theme.BORDURE_FORTE);
        g.draw(f);
        g.draw(new Line2D.Float(36, 8, 36, h - 8));
        g.draw(new Line2D.Float(w - 36, 8, w - 36, h - 8));
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(isEnabled() && valeur > min ? Theme.TEXTE_2 : Theme.BORDURE_FORTE);
        g.draw(new Line2D.Float(13, h / 2f, 23, h / 2f));
        g.setColor(isEnabled() && valeur < max ? Theme.TEXTE_2 : Theme.BORDURE_FORTE);
        g.draw(new Line2D.Float(w - 23, h / 2f, w - 13, h / 2f));
        g.draw(new Line2D.Float(w - 18, h / 2f - 5, w - 18, h / 2f + 5));
        String t = valeur + (suffixe.isEmpty() ? "" : " " + suffixe);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        g.setColor(isEnabled() ? Theme.TEXTE : Theme.TEXTE_3);
        g.drawString(t, (w - fm.stringWidth(t)) / 2f, (h + fm.getAscent() - fm.getDescent()) / 2f);
        g.dispose();
    }
}
