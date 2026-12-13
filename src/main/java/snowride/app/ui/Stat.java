package snowride.app.ui;

import javax.swing.JComponent;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

// Petite statistique : icône sur fond teinté, valeur en gras et libellé discret.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Stat extends JComponent {
    private static final long serialVersionUID = 1L;
    private final transient Icone icone;
    private final Color teinte;
    private String valeur = "—";
    private final String libelle;

    // Crée la statistique.
    // Entrée : forme = icône
    // Entrée : teinte = couleur
    // Entrée : libelle = libellé
    // Sortie : rien (constructeur : il crée l'objet)
    public Stat(Icone.Forme forme, Color teinte, String libelle) {
        this.icone = new Icone(forme, 17, teinte);
        this.teinte = teinte;
        this.libelle = libelle;
    }

    // Modifie la valeur affichée.
    // Entrée : v = valeur
    // Sortie : rien
    public void setValeur(String v) {
        valeur = v;
        repaint();
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(118, 42);
    }

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        g.setColor(Theme.eclaircir(teinte, 0.88));
        g.fill(new RoundRectangle2D.Float(0, 3, 36, 36, 10, 10));
        icone.paintIcon(this, g, 9, 12);
        g.setFont(Theme.police(Theme.GRAS, 14));
        g.setColor(Theme.TEXTE);
        g.drawString(valeur, 46, 20);
        g.setFont(Theme.police(Theme.NORMAL, 11.5f));
        g.setColor(Theme.TEXTE_3);
        g.drawString(libelle, 46, 36);
        g.dispose();
    }
}
