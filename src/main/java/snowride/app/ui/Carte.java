package snowride.app.ui;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;

// Carte (panneau blanc aux coins arrondis, bordure fine et ombre douce) : brique de base
// de la mise en page de l'application.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Carte extends JPanel {
    private static final long serialVersionUID = 1L;
    private final int marge;

    // Crée une carte.
    // Entrée : layout = gestionnaire de disposition du contenu
    // Entrée : marge = marge intérieure en pixels
    // Sortie : rien (constructeur : il crée l'objet)
    public Carte(LayoutManager layout, int marge) {
        super(layout);
        this.marge = marge;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(marge + 2, marge + 2, marge + 4, marge + 2));
    }

    // Crée une carte avec une disposition verticale et une marge de 18 px.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Carte() {
        this(null, 18);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
    }

    // Crée une carte avec un en-tête (titre et sous-titre) au-dessus du contenu.
    // Entrée : titre = le titre
    // Entrée : sousTitre = sous-titre (peut être null)
    // Entrée : contenu = le contenu
    // Sortie : la carte
    public static Carte avecTitre(String titre, String sousTitre, JComponent contenu) {
        Carte c = new Carte(new BorderLayout(0, 12), 18);
        JPanel entete = new JPanel();
        entete.setOpaque(false);
        entete.setLayout(new BoxLayout(entete, BoxLayout.Y_AXIS));
        JLabel t = Theme.titre(titre);
        entete.add(t);
        if (sousTitre != null) {
            JLabel s = Theme.label(sousTitre, Theme.NORMAL, 12.5f, Theme.TEXTE_2);
            s.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
            entete.add(s);
        }
        c.add(entete, BorderLayout.NORTH);
        c.add(contenu, BorderLayout.CENTER);
        return c;
    }

    // Renvoie la marge intérieure.
    // Entrée : rien
    // Sortie : la marge en pixels
    public int getMarge() {
        return marge;
    }

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        int w = getWidth() - 2;
        int h = getHeight() - 4;
        // ombre douce
        g.setColor(Theme.alpha(Theme.NUIT, 10));
        g.fill(new RoundRectangle2D.Float(1, 3, w, h, Theme.RAYON, Theme.RAYON));
        g.setColor(Theme.alpha(Theme.NUIT, 8));
        g.fill(new RoundRectangle2D.Float(1, 2, w, h, Theme.RAYON, Theme.RAYON));
        g.setColor(Theme.SURFACE);
        g.fill(new RoundRectangle2D.Float(1, 1, w - 1, h - 1, Theme.RAYON, Theme.RAYON));
        g.setColor(Theme.BORDURE);
        g.draw(new RoundRectangle2D.Float(1, 1, w - 1, h - 1, Theme.RAYON, Theme.RAYON));
        g.dispose();
        super.paintComponent(g0);
    }
}
