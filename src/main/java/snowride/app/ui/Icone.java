package snowride.app.ui;

import javax.swing.Icon;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

// Icônes vectorielles dessinées en Java2D (trait arrondi, grille 24×24) : aucune image
// externe, rendu net à toutes les tailles.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Icone implements Icon {

    // Formes disponibles.
    public enum Forme {
        // Tableau de bord.
        ACCUEIL,
        // Itinéraire.
        ITINERAIRE,
        // Boucle / parcours.
        BOUCLE,
        // Liste.
        LISTE,
        // Interrupteur (gestion des états).
        ETATS,
        // Alerte (impact).
        IMPACT,
        // Graphique (saturation).
        SATURATION,
        // Dameuse (entretien).
        DAMAGE,
        // Base de données (administration).
        ADMIN,
        // Utilisateur.
        UTILISATEUR,
        // Déconnexion.
        DECONNEXION,
        // Échange (inverser).
        ECHANGE,
        // Flocon.
        FLOCON,
        // Loupe.
        RECHERCHE,
        // Plus.
        PLUS,
        // Moins.
        MOINS,
        // Recentrer.
        CIBLE,
        // Coche.
        COCHE,
        // Croix.
        CROIX,
        // Horloge.
        HORLOGE,
        // Règle (distance).
        REGLE,
        // Montée.
        MONTEE,
        // Descente.
        DESCENTE,
        // Dossier.
        DOSSIER,
        // Disquette.
        SAUVEGARDE,
        // Cadenas.
        CADENAS,
        // Point de carte.
        REPERE,
        // Éclair (action).
        ECLAIR
    }

    private final Forme forme;
    private final int taille;
    private Color couleur;

    // Crée une icône.
    // Entrée : forme = la forme de l'icône
    // Entrée : taille = taille en pixels
    // Entrée : couleur = couleur du trait
    // Sortie : rien (constructeur : il crée l'objet)
    public Icone(Forme forme, int taille, Color couleur) {
        this.forme = forme;
        this.taille = taille;
        this.couleur = couleur;
    }

    // Modifie la couleur.
    // Entrée : c = nouvelle couleur
    // Sortie : rien
    public void setCouleur(Color c) {
        this.couleur = c;
    }

    // Largeur de l'icône.
    // Entrée : rien
    // Sortie : la largeur en pixels
    @Override
    public int getIconWidth() {
        return taille;
    }

    // Hauteur de l'icône.
    // Entrée : rien
    // Sortie : la hauteur en pixels
    @Override
    public int getIconHeight() {
        return taille;
    }

    // Dessine l'icône à la position demandée.
    // Entrée : c = le composant concerné
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Entrée : x = la position x en pixels
    // Entrée : y = la position y en pixels
    // Sortie : rien
    @Override
    public void paintIcon(Component c, Graphics g0, int x, int y) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        g.translate(x, y);
        double k = taille / 24.0;
        g.scale(k, k);
        g.setColor(couleur);
        g.setStroke(new BasicStroke(1.9f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        dessiner(g, forme);
        g.dispose();
    }

    // Dessine une forme dans la grille 24×24 (le contexte est déjà mis à l'échelle).
    // Entrée : g = contexte graphique
    // Entrée : f = forme
    // Sortie : rien
    static void dessiner(Graphics2D g, Forme f) {
        Path2D.Double p = new Path2D.Double();
        switch (f) {
            case ACCUEIL:
                g.draw(new RoundRectangle2D.Double(3, 3, 7.5, 7.5, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(13.5, 3, 7.5, 7.5, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(3, 13.5, 7.5, 7.5, 2.5, 2.5));
                g.draw(new RoundRectangle2D.Double(13.5, 13.5, 7.5, 7.5, 2.5, 2.5));
                break;
            case ITINERAIRE:
                g.draw(new Ellipse2D.Double(3.5, 15.5, 5, 5));
                g.draw(new Ellipse2D.Double(15.5, 3.5, 5, 5));
                p.moveTo(8.5, 18);
                p.lineTo(14, 18);
                p.curveTo(18, 18, 18, 12, 14, 12);
                p.lineTo(10, 12);
                p.curveTo(6, 12, 6, 6, 10, 6);
                p.lineTo(15.5, 6);
                g.draw(p);
                break;
            case BOUCLE:
                g.draw(new Arc2D.Double(4, 4, 16, 16, 60, 290, Arc2D.OPEN));
                p.moveTo(16.5, 2.5);
                p.lineTo(17.2, 6.6);
                p.lineTo(13.2, 7.5);
                g.draw(p);
                break;
            case LISTE:
                for (int i = 0; i < 3; i++) {
                    g.fill(new Ellipse2D.Double(3.2, 5.2 + i * 6.5, 2.6, 2.6));
                    g.draw(new Line2D.Double(9, 6.5 + i * 6.5, 21, 6.5 + i * 6.5));
                }
                break;
            case ETATS:
                g.draw(new RoundRectangle2D.Double(2.5, 7, 19, 10, 10, 10));
                g.fill(new Ellipse2D.Double(13, 9, 6, 6));
                break;
            case IMPACT:
                p.moveTo(12, 3);
                p.lineTo(22, 20.5);
                p.lineTo(2, 20.5);
                p.closePath();
                g.draw(p);
                g.draw(new Line2D.Double(12, 9.5, 12, 14));
                g.fill(new Ellipse2D.Double(10.9, 16.3, 2.2, 2.2));
                break;
            case SATURATION:
                g.draw(new Line2D.Double(3, 21, 21, 21));
                g.draw(new RoundRectangle2D.Double(5, 12, 3.5, 8, 1.2, 1.2));
                g.draw(new RoundRectangle2D.Double(10.3, 6, 3.5, 14, 1.2, 1.2));
                g.draw(new RoundRectangle2D.Double(15.6, 9.5, 3.5, 10.5, 1.2, 1.2));
                break;
            case DAMAGE:
                g.draw(new RoundRectangle2D.Double(6, 7, 11, 8, 2, 2));
                g.draw(new Line2D.Double(9, 7, 10, 4));
                g.draw(new Line2D.Double(10, 4, 14, 4));
                p.moveTo(17, 11);
                p.lineTo(21, 11);
                p.lineTo(22, 16);
                g.draw(p);
                g.draw(new RoundRectangle2D.Double(3, 16, 15, 4.5, 4.5, 4.5));
                break;
            case ADMIN:
                g.draw(new Ellipse2D.Double(4, 2.8, 16, 5.4));
                g.draw(new Arc2D.Double(4, 9.2, 16, 5.4, 180, 180, Arc2D.OPEN));
                g.draw(new Arc2D.Double(4, 15.6, 16, 5.4, 180, 180, Arc2D.OPEN));
                g.draw(new Line2D.Double(4, 5.5, 4, 18.3));
                g.draw(new Line2D.Double(20, 5.5, 20, 18.3));
                break;
            case UTILISATEUR:
                g.draw(new Ellipse2D.Double(8, 3.5, 8, 8));
                g.draw(new Arc2D.Double(4, 14, 16, 14, 0, 180, Arc2D.OPEN));
                break;
            case DECONNEXION:
                p.moveTo(9, 3.5);
                p.lineTo(5, 3.5);
                p.quadTo(3.5, 3.5, 3.5, 5);
                p.lineTo(3.5, 19);
                p.quadTo(3.5, 20.5, 5, 20.5);
                p.lineTo(9, 20.5);
                g.draw(p);
                g.draw(new Line2D.Double(9.5, 12, 20.5, 12));
                Path2D.Double fl = new Path2D.Double();
                fl.moveTo(16.5, 7.5);
                fl.lineTo(21, 12);
                fl.lineTo(16.5, 16.5);
                g.draw(fl);
                break;
            case ECHANGE:
                g.draw(new Line2D.Double(7, 4, 7, 19));
                p.moveTo(3.5, 15.5);
                p.lineTo(7, 19.5);
                p.lineTo(10.5, 15.5);
                p.moveTo(17, 20);
                p.lineTo(17, 5);
                p.moveTo(13.5, 8.5);
                p.lineTo(17, 4.5);
                p.lineTo(20.5, 8.5);
                g.draw(p);
                break;
            case FLOCON:
                for (int i = 0; i < 3; i++) {
                    double a = Math.PI / 3 * i;
                    double dx = Math.cos(a) * 9;
                    double dy = Math.sin(a) * 9;
                    g.draw(new Line2D.Double(12 - dx, 12 - dy, 12 + dx, 12 + dy));
                    for (int s = -1; s <= 1; s += 2) {
                        double ex = 12 + s * Math.cos(a) * 6;
                        double ey = 12 + s * Math.sin(a) * 6;
                        double b1 = a + s * 0 + Math.PI * (s > 0 ? 0 : 1);
                        g.draw(new Line2D.Double(ex, ey, ex + Math.cos(b1 + 2.4) * 3, ey + Math.sin(b1 + 2.4) * 3));
                        g.draw(new Line2D.Double(ex, ey, ex + Math.cos(b1 - 2.4) * 3, ey + Math.sin(b1 - 2.4) * 3));
                    }
                }
                break;
            case RECHERCHE:
                g.draw(new Ellipse2D.Double(3.5, 3.5, 13, 13));
                g.draw(new Line2D.Double(14.5, 14.5, 20.5, 20.5));
                break;
            case PLUS:
                g.draw(new Line2D.Double(12, 5, 12, 19));
                g.draw(new Line2D.Double(5, 12, 19, 12));
                break;
            case MOINS:
                g.draw(new Line2D.Double(5, 12, 19, 12));
                break;
            case CIBLE:
                g.draw(new Ellipse2D.Double(5, 5, 14, 14));
                g.fill(new Ellipse2D.Double(10, 10, 4, 4));
                g.draw(new Line2D.Double(12, 1.5, 12, 4.5));
                g.draw(new Line2D.Double(12, 19.5, 12, 22.5));
                g.draw(new Line2D.Double(1.5, 12, 4.5, 12));
                g.draw(new Line2D.Double(19.5, 12, 22.5, 12));
                break;
            case COCHE:
                p.moveTo(4.5, 12.5);
                p.lineTo(9.5, 17.5);
                p.lineTo(19.5, 6.5);
                g.draw(p);
                break;
            case CROIX:
                g.draw(new Line2D.Double(6, 6, 18, 18));
                g.draw(new Line2D.Double(18, 6, 6, 18));
                break;
            case HORLOGE:
                g.draw(new Ellipse2D.Double(3, 3, 18, 18));
                p.moveTo(12, 7);
                p.lineTo(12, 12);
                p.lineTo(15.5, 14);
                g.draw(p);
                break;
            case REGLE:
                g.draw(new RoundRectangle2D.Double(2.5, 7.5, 19, 9, 2, 2));
                for (int i = 0; i < 4; i++) {
                    g.draw(new Line2D.Double(6.5 + i * 3.8, 7.5, 6.5 + i * 3.8, i % 2 == 0 ? 12 : 10.5));
                }
                break;
            case MONTEE:
                g.draw(new Line2D.Double(3, 19, 21, 5));
                g.fill(new RoundRectangle2D.Double(7, 13, 4, 5, 1, 1));
                g.fill(new RoundRectangle2D.Double(14, 7.5, 4, 5, 1, 1));
                break;
            case DESCENTE:
                p.moveTo(3, 5);
                p.curveTo(9, 6, 8, 14, 14, 15);
                p.curveTo(18, 15.7, 19, 19, 21, 20);
                g.draw(p);
                break;
            case DOSSIER:
                p.moveTo(3, 7);
                p.quadTo(3, 5, 5, 5);
                p.lineTo(9.5, 5);
                p.lineTo(11.5, 7.5);
                p.lineTo(19, 7.5);
                p.quadTo(21, 7.5, 21, 9.5);
                p.lineTo(21, 17.5);
                p.quadTo(21, 19.5, 19, 19.5);
                p.lineTo(5, 19.5);
                p.quadTo(3, 19.5, 3, 17.5);
                p.closePath();
                g.draw(p);
                break;
            case SAUVEGARDE:
                p.moveTo(5, 3.5);
                p.lineTo(16, 3.5);
                p.lineTo(20.5, 8);
                p.lineTo(20.5, 19);
                p.quadTo(20.5, 20.5, 19, 20.5);
                p.lineTo(5, 20.5);
                p.quadTo(3.5, 20.5, 3.5, 19);
                p.lineTo(3.5, 5);
                p.quadTo(3.5, 3.5, 5, 3.5);
                g.draw(p);
                g.draw(new Rectangle2D.Double(7.5, 13.5, 9, 7));
                g.draw(new Line2D.Double(8, 3.5, 8, 8));
                g.draw(new Line2D.Double(8, 8, 14, 8));
                break;
            case CADENAS:
                g.draw(new RoundRectangle2D.Double(4.5, 10.5, 15, 10, 3, 3));
                g.draw(new Arc2D.Double(7.5, 3.5, 9, 13, 0, 180, Arc2D.OPEN));
                g.draw(new Line2D.Double(7.5, 10, 7.5, 10.5));
                g.draw(new Line2D.Double(16.5, 10, 16.5, 10.5));
                break;
            case REPERE:
                p.moveTo(12, 21.5);
                p.curveTo(12, 21.5, 4.5, 14, 4.5, 9.5);
                p.curveTo(4.5, 5.3, 7.9, 2.5, 12, 2.5);
                p.curveTo(16.1, 2.5, 19.5, 5.3, 19.5, 9.5);
                p.curveTo(19.5, 14, 12, 21.5, 12, 21.5);
                g.draw(p);
                g.draw(new Ellipse2D.Double(9.3, 6.8, 5.4, 5.4));
                break;
            case ECLAIR:
            default:
                p.moveTo(13.5, 2.5);
                p.lineTo(4.5, 13.5);
                p.lineTo(11.5, 13.5);
                p.lineTo(10.5, 21.5);
                p.lineTo(19.5, 10.5);
                p.lineTo(12.5, 10.5);
                p.closePath();
                g.draw(p);
                break;
        }
    }
}
