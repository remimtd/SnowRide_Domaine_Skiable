package snowride.app.ui;

import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;

import javax.swing.JComponent;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Frise verticale des étapes d'un trajet : point de départ, chaque piste ou remontée
// (couleur, nom, durée), puis point d'arrivée.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Chronologie extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int HAUTEUR = 58;
    private transient List<Troncon> etapes = new ArrayList<>();
    private transient Point depart;

    // Crée une frise vide.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Chronologie() {
        setAlignmentX(0f);
    }

    // Affiche un trajet.
    // Entrée : depart = point de départ
    // Entrée : etapes = tronçons dans l'ordre
    // Sortie : rien
    public void setTrajet(Point depart, List<Troncon> etapes) {
        this.depart = depart;
        this.etapes = new ArrayList<>(etapes);
        revalidate();
        repaint();
    }

    // Vide la frise.
    // Entrée : rien
    // Sortie : rien
    public void vider() {
        setTrajet(null, new ArrayList<>());
    }

    // Nombre de lignes de la frise (départ + étapes + arrivée).
    // Entrée : rien
    // Sortie : le nombre de lignes
    private int nbLignes() {
        return depart == null ? 0 : etapes.isEmpty() ? 1 : etapes.size() + 2;
    }

    // Position verticale du milieu d'une ligne de la frise.
    // Entrée : ligne = le numéro de ligne
    // Sortie : la position y en pixels
    private static float centre(int ligne) {
        return 6 + HAUTEUR * ligne + HAUTEUR / 2f;
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(300, depart == null ? 0 : HAUTEUR * nbLignes() + 12);
    }

    // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
    // Entrée : rien
    // Sortie : la taille maximale
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        if (depart == null) {
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        int w = getWidth();
        int n = etapes.size();
        if (n > 0) {
            g.setColor(Theme.BORDURE_FORTE);
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{0.5f, 5f}, 0f));
            g.draw(new Line2D.Float(19, centre(0), 19, centre(n + 1)));
            g.setStroke(new BasicStroke(1f));
        }
        dessinerPoint(g, depart, 0, n == 0 ? "Départ = arrivée" : "Départ", n == 0 ? Theme.PRIMAIRE : Theme.SUCCES);
        for (int i = 0; i < n; i++) {
            Troncon t = etapes.get(i);
            float yc = centre(i + 1);
            Color c = Theme.couleur(t);
            g.setColor(Theme.SURFACE);
            g.fill(new RoundRectangle2D.Float(3, yc - 16, 32, 32, 10, 10));
            g.setColor(Theme.eclaircir(c, 0.86));
            g.fill(new RoundRectangle2D.Float(5, yc - 14, 28, 28, 9, 9));
            new Icone(t instanceof Piste ? Icone.Forme.DESCENTE : Icone.Forme.MONTEE, 16, c)
                    .paintIcon(this, g, 11, (int) (yc - 8));
            g.setFont(Theme.police(Theme.DEMI, 13));
            g.setColor(Theme.TEXTE);
            g.drawString(t.getNom(), 48, yc - 3);
            FontMetrics fm = g.getFontMetrics();
            int xb = 48 + fm.stringWidth(t.getNom()) + 8;
            Theme.pastille(g, t.getId(), xb, yc - 7.5f, Theme.eclaircir(c, 0.86), c.darker(), Theme.police(Theme.DEMI, 10));
            g.setFont(Theme.police(Theme.NORMAL, 12));
            g.setColor(Theme.TEXTE_2);
            String type = t instanceof Piste ? "Piste " + ((Piste) t).getNiveau().name().toLowerCase()
                    : Theme.nom(((Remontee) t).getType());
            g.drawString(type + "  ·  " + Theme.distance(t.getLongueur()) + "  ·  vers " + t.getDestination().getNom(),
                    48, yc + 15);
            String d = Theme.duree(t.getDuree());
            g.setFont(Theme.police(Theme.DEMI, 12.5f));
            fm = g.getFontMetrics();
            g.setColor(Theme.TEXTE);
            g.drawString(d, w - fm.stringWidth(d) - 4, yc + 4);
        }
        if (n > 0) {
            dessinerPoint(g, etapes.get(n - 1).getDestination(), n + 1, "Arrivée", Theme.DANGER);
        }
        g.dispose();
    }

    // Dessine un point de la frise (rond de couleur + nom du point).
    // Entrée : g = l'outil de dessin
    // Entrée : p = un point du domaine
    // Entrée : ligne = le numéro de ligne
    // Entrée : libelle = le texte avant le nom (ex. Départ)
    // Entrée : c = la couleur
    // Sortie : rien
    private void dessinerPoint(Graphics2D g, Point p, int ligne, String libelle, Color c) {
        float y = centre(ligne);
        g.setColor(Theme.SURFACE);
        g.fill(new Ellipse2D.Float(8, y - 11, 22, 22));
        g.setColor(Theme.alpha(c, 45));
        g.fill(new Ellipse2D.Float(10, y - 9, 18, 18));
        g.setColor(c);
        g.fill(new Ellipse2D.Float(14, y - 5, 10, 10));
        String txt = libelle + " — " + p.getNom();
        g.setFont(Theme.police(Theme.DEMI, 13));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(Theme.TEXTE);
        g.drawString(txt, 48, y + 4.5f);
        g.setFont(Theme.police(Theme.NORMAL, 12));
        g.setColor(Theme.TEXTE_3);
        g.drawString(p.getId() + " · " + p.getAltitude() + " m", 48 + fm.stringWidth(txt) + 10, y + 4.5f);
    }

}
