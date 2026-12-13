package snowride.app.ui;

import javax.swing.JComponent;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Sélecteur segmenté (plusieurs options côte à côte, une seule active), comme sur iOS.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Segmente extends JComponent {
    private static final long serialVersionUID = 1L;
    private final String[] options;
    private int choix;
    private final transient List<ActionListener> ecouteurs = new ArrayList<>();

    // Crée le sélecteur.
    // Entrée : options = libellés
    // Sortie : rien (constructeur : il crée l'objet)
    public Segmente(String... options) {
        this.options = options;
        setFont(Theme.police(Theme.MOYEN, 12.5f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            // Appelée quand on appuie sur le bouton de la souris.
            // Entrée : e = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mousePressed(MouseEvent e) {
                int i = Math.min(options.length - 1, Math.max(0, e.getX() * options.length / Math.max(1, getWidth())));
                if (i != choix) {
                    choix = i;
                    repaint();
                    for (ActionListener l : ecouteurs) {
                        l.actionPerformed(new ActionEvent(Segmente.this, ActionEvent.ACTION_PERFORMED, options[i]));
                    }
                }
            }
        });
    }

    // Ajoute un écouteur prévenu à chaque changement.
    // Entrée : l = écouteur
    // Sortie : rien
    public void addActionListener(ActionListener l) {
        ecouteurs.add(l);
    }

    // Renvoie l'option choisie.
    // Entrée : rien
    // Sortie : l'indice choisi
    public int getChoix() {
        return choix;
    }

    // Modifie l'option choisie.
    // Entrée : i = indice
    // Sortie : rien
    public void setChoix(int i) {
        choix = i;
        repaint();
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        int max = 0;
        for (String o : options) {
            max = Math.max(max, fm.stringWidth(o));
        }
        return new Dimension((max + 26) * options.length + 8, 38);
    }

    // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
    // Entrée : rien
    // Sortie : la taille maximale
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, 38);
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
        g.setColor(Theme.FOND);
        g.fill(new RoundRectangle2D.Float(0, 0, w, h, 11, 11));
        float lw = (w - 6f) / options.length;
        float x = 3 + choix * lw;
        g.setColor(Theme.alpha(Theme.NUIT, 18));
        g.fill(new RoundRectangle2D.Float(x, 4, lw, h - 6, 9, 9));
        g.setColor(Theme.SURFACE);
        g.fill(new RoundRectangle2D.Float(x, 3, lw, h - 6, 9, 9));
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        for (int i = 0; i < options.length; i++) {
            g.setFont(i == choix ? Theme.police(Theme.DEMI, 12.5f) : getFont());
            fm = g.getFontMetrics();
            g.setColor(i == choix ? Theme.TEXTE : Theme.TEXTE_2);
            float tx = 3 + i * lw + (lw - fm.stringWidth(options[i])) / 2;
            g.drawString(options[i], tx, (h + fm.getAscent() - fm.getDescent()) / 2f);
        }
        g.dispose();
    }
}
