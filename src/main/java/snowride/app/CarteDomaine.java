package snowride.app;

import snowride.app.ui.Icone;
import snowride.app.ui.Theme;
import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.domaine.Zone;

import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.ToolTipManager;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

// Carte interactive du domaine skiable (vue du multigraphe orienté).
// - disposition automatique : une colonne par zone, hauteur selon l'altitude ;
// - molette = zoom, glisser le fond = déplacer la vue, glisser un point = le repositionner ;
// - arcs parallèles en courbes, remontées dessinées comme des câbles ;
// - trajet surligné et animé, points inaccessibles, sélection, survol avec infobulle.
// Composant d'affichage pur : il ne modifie jamais le modèle.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class CarteDomaine extends JComponent {
    private static final long serialVersionUID = 1L;
    private static final int RAYON = 15;
    private static final double ECART = 30;
    private static final Color[] COULEURS_ZONES = {new Color(37, 99, 235), new Color(5, 150, 105),
            new Color(217, 119, 6), new Color(147, 51, 234), new Color(219, 39, 119)};

    private transient DomaineSkiable domaine;
    private final transient Map<Point, Point2D.Double> positions = new HashMap<>();
    private final transient Map<Zone, Color> couleursZones = new HashMap<>();
    private transient List<Troncon> trajet = new ArrayList<>();
    private boolean numeroter;
    private transient Set<Point> rouges = new HashSet<>();
    private transient Set<Point> oranges = new HashSet<>();
    private transient Set<Troncon> barres = new HashSet<>();
    private transient Set<Troncon> selection = new HashSet<>();
    private transient Point depart;
    private transient Point arrivee;

    private double zoom = 1;
    private double decalX;
    private double decalY;
    private transient Object survol;
    private transient Point glisse;
    private java.awt.Point origineGlisse;
    private boolean aBouge;
    private float phase;
    private final Timer animation;

    private transient Consumer<Point> clicPoint = p -> { };
    private transient Consumer<Troncon> clicTroncon = t -> { };

    // Crée une carte vide.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public CarteDomaine() {
        setPreferredSize(new Dimension(700, 600));
        setMinimumSize(new Dimension(300, 300));
        ToolTipManager.sharedInstance().registerComponent(this);
        animation = new Timer(40, e -> {
            phase = (phase + 11f - 1.2f) % 11f; // motif 2 + 9 = 11 : défilement vers l'avant
            repaint();
        });
        MouseAdapter souris = new Souris();
        addMouseListener(souris);
        addMouseMotionListener(souris);
        addMouseWheelListener(souris);
    }

    // ================================================================ API

    // Affiche un domaine (nouvelle disposition, vue recentrée).
    // Entrée : d = domaine (peut être null)
    // Sortie : rien
    public void setDomaine(DomaineSkiable d) {
        domaine = d;
        positions.clear();
        couleursZones.clear();
        effacer();
        recentrer();
        if (d != null) {
            int i = 0;
            for (Zone z : d.getZones()) {
                couleursZones.put(z, COULEURS_ZONES[i++ % COULEURS_ZONES.length]);
            }
            disposer();
        }
        repaint();
    }

    // Définit les actions déclenchées par un clic.
    // Entrée : surPoint = action pour un point
    // Entrée : surTroncon = action pour une piste ou une remontée
    // Sortie : rien
    public void setActions(Consumer<Point> surPoint, Consumer<Troncon> surTroncon) {
        this.clicPoint = surPoint;
        this.clicTroncon = surTroncon;
    }

    // Efface tous les surlignages.
    // Entrée : rien
    // Sortie : rien
    public void effacer() {
        trajet = new ArrayList<>();
        rouges = new HashSet<>();
        oranges = new HashSet<>();
        barres = new HashSet<>();
        selection = new HashSet<>();
        depart = null;
        arrivee = null;
        animation.stop();
        repaint();
    }

    // Surligne un trajet.
    // Entrée : t = tronçons dans l'ordre
    // Entrée : numeroter = true pour afficher les numéros d'étape
    // Sortie : rien
    public void setTrajet(Collection<Troncon> t, boolean numeroter) {
        trajet = new ArrayList<>(t);
        this.numeroter = numeroter;
        if (trajet.isEmpty()) {
            animation.stop();
        } else if (!animation.isRunning()) {
            animation.start();
        }
        repaint();
    }

    // Marque des points.
    // Entrée : inaccessibles = points rouges
    // Entrée : pieges = points orange
    // Sortie : rien
    public void marquer(Collection<Point> inaccessibles, Collection<Point> pieges) {
        rouges = new HashSet<>(inaccessibles);
        oranges = new HashSet<>(pieges);
        repaint();
    }

    // Barre des tronçons (fermeture simulée).
    // Entrée : t = tronçons
    // Sortie : rien
    public void setBarres(Collection<Troncon> t) {
        barres = new HashSet<>(t);
        repaint();
    }

    // Met des tronçons en évidence (sélection).
    // Entrée : t = tronçons sélectionnés
    // Sortie : rien
    public void setSelection(Collection<Troncon> t) {
        selection = new HashSet<>(t);
        repaint();
    }

    // Indique le départ et l'arrivée.
    // Entrée : dep = départ (peut être null)
    // Entrée : arr = arrivée (peut être null)
    // Sortie : rien
    public void setDepartArrivee(Point dep, Point arr) {
        depart = dep;
        arrivee = arr;
        repaint();
    }

    // Remet le zoom et la vue à leur état initial.
    // Entrée : rien
    // Sortie : rien
    public void recentrer() {
        zoom = 1;
        decalX = 0;
        decalY = 0;
        repaint();
    }

    // ========================================================= géométrie

    // Calcule la position de chaque point sur la carte : une colonne par zone, et la hauteur selon l'altitude.
    // Entrée : rien
    // Sortie : rien
    private void disposer() {
        Map<Zone, List<Point>> parZone = new LinkedHashMap<>();
        for (Zone z : domaine.getZones()) {
            parZone.put(z, new ArrayList<>());
        }
        List<Point> autres = new ArrayList<>();
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        for (Point p : domaine.getPoints()) {
            min = Math.min(min, p.getAltitude());
            max = Math.max(max, p.getAltitude());
            List<Point> l = p.getZone() == null ? null : parZone.get(p.getZone());
            (l != null ? l : autres).add(p);
        }
        if (!autres.isEmpty()) {
            parZone.put(null, autres);
        }
        parZone.values().removeIf(List::isEmpty);
        int nb = parZone.size();
        int col = 0;
        for (List<Point> ps : parZone.values()) {
            ps.sort((a, b) -> b.getAltitude() - a.getAltitude());
            for (int i = 0; i < ps.size(); i++) {
                double dans = ps.size() == 1 ? 0.5 : 0.18 + 0.64 * i / (ps.size() - 1.0);
                double y = max == min ? 0.5 : (max - ps.get(i).getAltitude()) / (double) (max - min);
                positions.put(ps.get(i), new Point2D.Double((col + dans) / nb, y));
            }
            col++;
        }
    }

    // Zone de la fenêtre où on dessine la carte (on laisse des marges autour).
    // Entrée : rien
    // Sortie : le rectangle de dessin
    private Rectangle cadre() {
        return new Rectangle(70, 80, Math.max(50, getWidth() - 140), Math.max(50, getHeight() - 190));
    }

    // Transforme une position "normalisée" (entre 0 et 1) en position en pixels, en tenant compte du zoom et du déplacement.
    // Entrée : n = la position normalisée (entre 0 et 1)
    // Sortie : la position à l'écran en pixels
    private Point2D.Double ecran(Point2D.Double n) {
        Rectangle r = cadre();
        double bx = r.x + n.x * r.width;
        double by = r.y + n.y * r.height;
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        return new Point2D.Double(cx + (bx - cx) * zoom + decalX, cy + (by - cy) * zoom + decalY);
    }

    // Donne la position d'un point du domaine à l'écran.
    // Entrée : p = le point du domaine
    // Sortie : la position à l'écran en pixels
    private Point2D.Double ecran(Point p) {
        return ecran(positions.getOrDefault(p, new Point2D.Double(0.5, 0.5)));
    }

    // Fait l'inverse de ecran() : transforme une position en pixels en position normalisée (entre 0 et 1).
    // Entrée : sx = x en pixels
    // Entrée : sy = y en pixels
    // Sortie : la position normalisée
    private Point2D.Double normalise(double sx, double sy) {
        Rectangle r = cadre();
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        double bx = (sx - decalX - cx) / zoom + cx;
        double by = (sy - decalY - cy) / zoom + cy;
        return new Point2D.Double((bx - r.x) / r.width, (by - r.y) / r.height);
    }

    // Calcule de combien il faut courber chaque tronçon.
    // Quand plusieurs tronçons relient les mêmes points (multigraphe), on les écarte pour qu'ils ne se superposent pas.
    // Entrée : rien
    // Sortie : le décalage de chaque tronçon (0 = ligne presque droite)
    private Map<Troncon, Double> decalages() {
        Map<String, List<Troncon>> groupes = new LinkedHashMap<>();
        for (Troncon t : domaine.getTroncons()) {
            String a = t.getOrigine().getId();
            String b = t.getDestination().getId();
            groupes.computeIfAbsent(a.compareTo(b) < 0 ? a + "|" + b : b + "|" + a, k -> new ArrayList<>()).add(t);
        }
        Map<Troncon, Double> res = new HashMap<>();
        for (List<Troncon> g : groupes.values()) {
            for (int k = 0; k < g.size(); k++) {
                res.put(g.get(k), (k - (g.size() - 1) / 2.0) * ECART);
            }
        }
        return res;
    }

    // Calcule les 3 points de contrôle de la courbe (courbe de Bézier) qui représente un tronçon.
    // Entrée : t = un tronçon (piste ou remontée)
    // Entrée : dec = le décalage de la courbe (voir decalages())
    // Sortie : un tableau de 3 points : départ, contrôle, arrivée
    private Point2D.Double[] courbe(Troncon t, double dec) {
        Point2D.Double a = ecran(t.getOrigine());
        Point2D.Double b = ecran(t.getDestination());
        boolean canon = t.getOrigine().getId().compareTo(t.getDestination().getId()) < 0;
        Point2D.Double u = canon ? a : b;
        Point2D.Double v = canon ? b : a;
        double len = Math.max(1, u.distance(v));
        double px = -(v.y - u.y) / len;
        double py = (v.x - u.x) / len;
        double k = dec * 2 * Math.min(1.6, Math.max(0.7, zoom));
        return new Point2D.Double[]{a, new Point2D.Double((a.x + b.x) / 2 + px * k, (a.y + b.y) / 2 + py * k), b};
    }

    // Donne un point sur la courbe de Bézier (formule de la courbe quadratique).
    // Entrée : q = les 3 points de contrôle
    // Entrée : t = la position sur la courbe, entre 0 (début) et 1 (fin)
    // Sortie : le point de la courbe
    private static Point2D.Double sur(Point2D.Double[] q, double t) {
        double u = 1 - t;
        return new Point2D.Double(u * u * q[0].x + 2 * u * t * q[1].x + t * t * q[2].x,
                u * u * q[0].y + 2 * u * t * q[1].y + t * t * q[2].y);
    }

    // Transforme les 3 points de contrôle en forme Java dessinable.
    // Entrée : q = les 3 points de contrôle
    // Sortie : la courbe à dessiner
    private static QuadCurve2D.Double forme(Point2D.Double[] q) {
        return new QuadCurve2D.Double(q[0].x, q[0].y, q[1].x, q[1].y, q[2].x, q[2].y);
    }

    // Cherche le point du domaine qui est sous la souris.
    // Entrée : x = la position x en pixels
    // Entrée : y = la position y en pixels
    // Sortie : le point sous la souris, ou null s'il n'y en a pas
    private Point pointSous(int x, int y) {
        if (domaine == null) {
            return null;
        }
        for (Point p : domaine.getPoints()) {
            if (ecran(p).distance(x, y) <= RAYON + 4) {
                return p;
            }
        }
        return null;
    }

    // Cherche le tronçon le plus proche de la souris (à moins de 8 pixels).
    // Entrée : x = la position x en pixels
    // Entrée : y = la position y en pixels
    // Sortie : le tronçon sous la souris, ou null
    private Troncon tronconSous(int x, int y) {
        if (domaine == null) {
            return null;
        }
        Map<Troncon, Double> dec = decalages();
        Troncon best = null;
        double min = 8;
        for (Troncon t : domaine.getTroncons()) {
            Point2D.Double[] q = courbe(t, dec.get(t));
            Point2D.Double prec = q[0];
            for (int i = 1; i <= 32; i++) {
                Point2D.Double c = sur(q, i / 32.0);
                double d = Line2D.ptSegDist(prec.x, prec.y, c.x, c.y, x, y);
                if (d < min) {
                    min = d;
                    best = t;
                }
                prec = c;
            }
        }
        return best;
    }

    // Boutons de contrôle (zoom +, zoom −, recentrer) en haut à droite.
    // Entrée : i = le numéro du bouton (0 = zoom +, 1 = zoom -, 2 = recentrer)
    // Sortie : la zone du bouton à l'écran
    private Rectangle bouton(int i) {
        return new Rectangle(getWidth() - 50, 16 + i * 40, 34, 34);
    }

    // Texte de l'info-bulle affichée quand la souris reste sur le composant.
    // Entrée : e = l'événement souris (position, bouton...)
    // Sortie : le texte de l'info-bulle (null = pas d'info-bulle)
    @Override
    public String getToolTipText(MouseEvent e) {
        Point p = pointSous(e.getX(), e.getY());
        if (p != null) {
            return "<html><b>" + p.getNom() + "</b> (" + p.getId() + ")<br>Altitude " + p.getAltitude() + " m"
                    + (p.getZone() != null ? " · " + p.getZone().getNom() : "") + "</html>";
        }
        Troncon t = tronconSous(e.getX(), e.getY());
        if (t == null) {
            return null;
        }
        String type = t instanceof Piste ? "Piste " + ((Piste) t).getNiveau().name().toLowerCase() : "Remontée";
        return "<html><b>" + t.getNom() + "</b> (" + t.getId() + ")<br>" + type + " · " + Theme.distance(t.getLongueur())
                + " · " + Theme.duree(t.getDuree()) + "<br>" + t.getOrigine().getNom() + " → " + t.getDestination().getNom()
                + (t.estOuvert() ? "" : "<br><font color='#f87171'><b>Fermé</b></font>") + "</html>";
    }

    // ============================================================ souris

    // Gère la souris sur la carte : clics, survol, glisser pour déplacer, molette pour zoomer.
    private final class Souris extends MouseAdapter {
        // Appelée quand on appuie sur le bouton de la souris.
        // Entrée : e = l'événement souris (position, bouton...)
        // Sortie : rien
        @Override
        public void mousePressed(MouseEvent e) {
            for (int i = 0; i < 3; i++) {
                if (bouton(i).contains(e.getPoint())) {
                    if (i == 0) {
                        zoomer(1.2, getWidth() / 2.0, getHeight() / 2.0);
                    } else if (i == 1) {
                        zoomer(1 / 1.2, getWidth() / 2.0, getHeight() / 2.0);
                    } else {
                        recentrer();
                    }
                    origineGlisse = null;
                    glisse = null;
                    return;
                }
            }
            glisse = pointSous(e.getX(), e.getY());
            origineGlisse = e.getPoint();
            aBouge = false;
        }

        // Appelée quand on bouge la souris en gardant le bouton appuyé (glisser).
        // Entrée : e = l'événement souris (position, bouton...)
        // Sortie : rien
        @Override
        public void mouseDragged(MouseEvent e) {
            if (origineGlisse == null) {
                return;
            }
            if (Math.abs(e.getX() - origineGlisse.x) + Math.abs(e.getY() - origineGlisse.y) > 3) {
                aBouge = true;
            }
            if (!aBouge) {
                return;
            }
            if (glisse != null) {
                positions.put(glisse, normalise(e.getX(), e.getY()));
            } else {
                decalX += e.getX() - origineGlisse.x;
                decalY += e.getY() - origineGlisse.y;
                origineGlisse = e.getPoint();
                setCursor(Cursor.getPredefinedCursor(Cursor.MOVE_CURSOR));
            }
            repaint();
        }

        // Appelée quand on relâche le bouton de la souris.
        // Entrée : e = l'événement souris (position, bouton...)
        // Sortie : rien
        @Override
        public void mouseReleased(MouseEvent e) {
            if (origineGlisse != null && !aBouge) {
                if (glisse != null) {
                    clicPoint.accept(glisse);
                } else {
                    Troncon t = tronconSous(e.getX(), e.getY());
                    if (t != null) {
                        clicTroncon.accept(t);
                    }
                }
            }
            glisse = null;
            origineGlisse = null;
            mouseMoved(e);
        }

        // Appelée quand la souris bouge sur le composant.
        // Entrée : e = l'événement souris (position, bouton...)
        // Sortie : rien
        @Override
        public void mouseMoved(MouseEvent e) {
            Object s = pointSous(e.getX(), e.getY());
            if (s == null) {
                s = tronconSous(e.getX(), e.getY());
            }
            boolean surBouton = false;
            for (int i = 0; i < 3; i++) {
                surBouton |= bouton(i).contains(e.getPoint());
            }
            setCursor(Cursor.getPredefinedCursor(s != null || surBouton ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            if (s != survol) {
                survol = s;
                repaint();
            }
        }

        // Appelée quand la souris sort du composant (on enlève le survol).
        // Entrée : e = l'événement souris (position, bouton...)
        // Sortie : rien
        @Override
        public void mouseExited(MouseEvent e) {
            survol = null;
            repaint();
        }

        // Appelée quand on tourne la molette de la souris.
        // Entrée : e = l'événement molette
        // Sortie : rien
        @Override
        public void mouseWheelMoved(MouseWheelEvent e) {
            zoomer(e.getWheelRotation() < 0 ? 1.12 : 1 / 1.12, e.getX(), e.getY());
        }
    }

    // Zoome ou dézoome en gardant immobile le point qui est sous la souris.
    // Entrée : facteur = plus grand que 1 pour zoomer, plus petit que 1 pour dézoomer
    // Entrée : sx = x du point qui ne doit pas bouger
    // Entrée : sy = y du point qui ne doit pas bouger
    // Sortie : rien
    private void zoomer(double facteur, double sx, double sy) {
        double nz = Math.max(0.5, Math.min(3.5, zoom * facteur));
        double f = nz / zoom;
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0;
        // le point sous le curseur reste immobile
        decalX = (sx - cx) - ((sx - cx) - decalX) * f;
        decalY = (sy - cy) - ((sy - cy) - decalY) * f;
        zoom = nz;
        repaint();
    }

    // ============================================================= dessin

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        dessinerFond(g);
        if (domaine == null) {
            g.setFont(Theme.police(Theme.MOYEN, 14));
            g.setColor(Theme.TEXTE_3);
            g.drawString("Aucun domaine chargé", 30, 40);
            g.dispose();
            return;
        }
        dessinerZones(g);
        Map<Troncon, Double> dec = decalages();
        dessinerSurlignages(g, dec);
        for (Troncon t : domaine.getTroncons()) {
            dessinerArc(g, t, dec.get(t));
        }
        dessinerEtiquettesZones(g);
        for (Troncon t : domaine.getTroncons()) {
            dessinerEtiquette(g, t, dec.get(t));
        }
        for (Point p : domaine.getPoints()) {
            dessinerPoint(g, p);
        }
        if (numeroter) {
            dessinerNumeros(g, dec);
        }
        dessinerControles(g);
        dessinerLegende(g);
        g.dispose();
    }

    // Dessine le fond de la carte (dégradé + courbes de niveau décoratives).
    // Entrée : g = l'outil de dessin
    // Sortie : rien
    private void dessinerFond(Graphics2D g) {
        int w = getWidth();
        int h = getHeight();
        g.setPaint(new GradientPaint(0, 0, new Color(239, 246, 255), 0, h, new Color(248, 250, 252)));
        g.fillRect(0, 0, w, h);
        // relief stylisé : courbes de niveau
        g.setStroke(new BasicStroke(1f));
        for (int k = 0; k < 9; k++) {
            Path2D.Double p = new Path2D.Double();
            double base = h * (0.22 + k * 0.085);
            for (int x = 0; x <= w; x += 12) {
                double y = base + Math.sin(x / 140.0 + k * 0.9) * 18 + Math.sin(x / 61.0 + k * 1.7) * 7
                        - Math.exp(-Math.pow((x - w * 0.55) / (w * 0.22), 2)) * (60 - k * 5);
                if (x == 0) {
                    p.moveTo(x, y);
                } else {
                    p.lineTo(x, y);
                }
            }
            g.setColor(new Color(148, 163, 184, 26 + (k % 3 == 0 ? 14 : 0)));
            g.draw(p);
        }
    }

    private final transient Map<Zone, float[]> etiquettesZones = new LinkedHashMap<>();

    // Étiquettes des zones, posées sur le bord haut de leur cadre (dessinées après les arcs).
    // Entrée : g = l'outil de dessin
    // Sortie : rien
    private void dessinerEtiquettesZones(Graphics2D g) {
        for (Map.Entry<Zone, float[]> e : etiquettesZones.entrySet()) {
            Color c = couleursZones.getOrDefault(e.getKey(), Theme.PRIMAIRE);
            Theme.pastille(g, e.getKey().getNom().toUpperCase(), e.getValue()[0], e.getValue()[1],
                    Theme.eclaircir(c, 0.9), c.darker(), Theme.police(Theme.GRAS, 9.5f));
        }
    }

    // Dessine un rectangle de couleur derrière les points de chaque zone, avec le nom de la zone.
    // Entrée : g = l'outil de dessin
    // Sortie : rien
    private void dessinerZones(Graphics2D g) {
        etiquettesZones.clear();
        Map<Zone, double[]> bornes = new LinkedHashMap<>();
        for (Point p : domaine.getPoints()) {
            if (p.getZone() == null) {
                continue;
            }
            Point2D.Double e = ecran(p);
            double[] b = bornes.computeIfAbsent(p.getZone(), z -> new double[]{1e9, 1e9, -1e9, -1e9});
            b[0] = Math.min(b[0], e.x);
            b[1] = Math.min(b[1], e.y);
            b[2] = Math.max(b[2], e.x);
            b[3] = Math.max(b[3], e.y);
        }
        for (Map.Entry<Zone, double[]> en : bornes.entrySet()) {
            double[] b = en.getValue();
            Color c = couleursZones.getOrDefault(en.getKey(), Theme.PRIMAIRE);
            double m = 48 * Math.min(1.3, zoom);
            RoundRectangle2D.Double r = new RoundRectangle2D.Double(b[0] - m, b[1] - m, b[2] - b[0] + 2 * m,
                    b[3] - b[1] + 2 * m + 18, 28, 28);
            g.setColor(Theme.alpha(c, 13));
            g.fill(r);
            g.setColor(Theme.alpha(c, 45));
            g.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{5f, 5f}, 0f));
            g.draw(r);
            etiquettesZones.put(en.getKey(), new float[]{(float) (r.x + 14), (float) r.y});
        }
        g.setStroke(new BasicStroke(1f));
    }

    // Dessine le surlignage des tronçons sélectionnés ou survolés par la souris.
    // Entrée : g = l'outil de dessin
    // Entrée : dec = le décalage de chaque tronçon
    // Sortie : rien
    private void dessinerSurlignages(Graphics2D g, Map<Troncon, Double> dec) {
        for (Troncon t : selection) {
            g.setColor(Theme.alpha(new Color(124, 58, 237), 70));
            g.setStroke(new BasicStroke(14, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme(courbe(t, dec.get(t))));
        }
        if (survol instanceof Troncon && !trajet.contains(survol)) {
            Troncon t = (Troncon) survol;
            g.setColor(Theme.alpha(Theme.couleur(t), 45));
            g.setStroke(new BasicStroke(12, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme(courbe(t, dec.get(t))));
        }
        for (Troncon t : trajet) {
            g.setColor(Theme.alpha(Theme.PRIMAIRE, 45));
            g.setStroke(new BasicStroke(16, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme(courbe(t, dec.get(t))));
        }
    }

    // Dessine un tronçon (couleur selon le niveau, pointillés si fermé, plus épais s'il fait partie du trajet).
    // Entrée : g = l'outil de dessin
    // Entrée : t = un tronçon (piste ou remontée)
    // Entrée : d = le décalage de la courbe
    // Sortie : rien
    private void dessinerArc(Graphics2D g, Troncon t, double d) {
        Point2D.Double[] q = courbe(t, d);
        Color c = Theme.couleur(t);
        boolean surChemin = trajet.contains(t);
        boolean piste = t instanceof Piste;
        if (!t.estOuvert()) {
            g.setColor(c);
            g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{6f, 6f}, 0f));
            g.draw(forme(q));
        } else if (piste) {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(6.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme(q));
            g.setColor(c);
            g.setStroke(new BasicStroke(surChemin ? 4.2f : 3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme(q));
        } else {
            // remontée : câble fin + sièges
            g.setColor(Theme.alpha(c, 230));
            g.setStroke(new BasicStroke(surChemin ? 2.6f : 2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(forme(q));
            double longueur = q[0].distance(q[2]);
            int n = Math.max(3, (int) (longueur / 22));
            for (int i = 1; i < n; i++) {
                Point2D.Double s = sur(q, i / (double) n);
                g.setColor(Color.WHITE);
                g.fill(new Ellipse2D.Double(s.x - 3.2, s.y - 3.2, 6.4, 6.4));
                g.setColor(c);
                g.fill(new Ellipse2D.Double(s.x - 2.2, s.y - 2.2, 4.4, 4.4));
            }
        }
        if (surChemin) {
            g.setColor(Color.WHITE);
            g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 9f}, phase));
            g.draw(forme(q));
        }
        // flèche d'orientation
        Point2D.Double pf = sur(q, 0.74);
        Point2D.Double pa = sur(q, 0.68);
        double ang = Math.atan2(pf.y - pa.y, pf.x - pa.x);
        Path2D.Double f = new Path2D.Double();
        f.moveTo(pf.x + 7 * Math.cos(ang), pf.y + 7 * Math.sin(ang));
        f.lineTo(pf.x + 6 * Math.cos(ang + 2.45), pf.y + 6 * Math.sin(ang + 2.45));
        f.lineTo(pf.x + 2 * Math.cos(ang + Math.PI), pf.y + 2 * Math.sin(ang + Math.PI));
        f.lineTo(pf.x + 6 * Math.cos(ang - 2.45), pf.y + 6 * Math.sin(ang - 2.45));
        f.closePath();
        g.setColor(c);
        g.fill(f);
        if (barres.contains(t) || !t.estOuvert()) {
            Point2D.Double m = sur(q, 0.56);
            Color cx = barres.contains(t) ? Theme.DANGER : Theme.TEXTE_3;
            g.setColor(Color.WHITE);
            g.fill(new Ellipse2D.Double(m.x - 9, m.y - 9, 18, 18));
            g.setColor(cx);
            g.setStroke(new BasicStroke(1.6f));
            g.draw(new Ellipse2D.Double(m.x - 9, m.y - 9, 18, 18));
            g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g.draw(new Line2D.Double(m.x - 3.5, m.y - 3.5, m.x + 3.5, m.y + 3.5));
            g.draw(new Line2D.Double(m.x - 3.5, m.y + 3.5, m.x + 3.5, m.y - 3.5));
        }
    }

    // Dessine la petite étiquette avec l'identifiant du tronçon (ex. PI2).
    // Entrée : g = l'outil de dessin
    // Entrée : t = un tronçon (piste ou remontée)
    // Entrée : d = le décalage de la courbe
    // Sortie : rien
    private void dessinerEtiquette(Graphics2D g, Troncon t, double d) {
        Point2D.Double m = sur(courbe(t, d), 0.42);
        Color c = Theme.couleur(t);
        boolean actif = trajet.contains(t) || selection.contains(t) || t == survol;
        Font f = Theme.police(Theme.DEMI, 10.5f);
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        String s = t.getId();
        float w = fm.stringWidth(s) + 12;
        RoundRectangle2D.Float r = new RoundRectangle2D.Float((float) m.x - w / 2, (float) m.y - 9, w, 18, 18, 18);
        g.setColor(actif ? c : Color.WHITE);
        g.fill(r);
        g.setColor(Theme.alpha(c, actif ? 255 : 120));
        g.setStroke(new BasicStroke(1f));
        g.draw(r);
        g.setColor(actif ? Color.WHITE : c.darker());
        g.drawString(s, (float) m.x - w / 2 + 6, (float) m.y + 4);
    }

    // Dessine un point du domaine (rouge s'il est inaccessible, orange si c'est un piège, marqué s'il est départ ou arrivée).
    // Entrée : g = l'outil de dessin
    // Entrée : p = un point du domaine
    // Sortie : rien
    private void dessinerPoint(Graphics2D g, Point p) {
        Point2D.Double c = ecran(p);
        Color zone = couleursZones.getOrDefault(p.getZone(), Theme.PRIMAIRE);
        boolean rouge = rouges.contains(p);
        boolean orange = oranges.contains(p);
        boolean marque = p == depart || p == arrivee;
        if (marque) {
            Color mc = p == depart ? Theme.SUCCES : Theme.DANGER;
            g.setColor(Theme.alpha(mc, 45));
            g.fill(new Ellipse2D.Double(c.x - RAYON - 9, c.y - RAYON - 9, 2 * RAYON + 18, 2 * RAYON + 18));
            g.setColor(mc);
            g.setStroke(new BasicStroke(2.5f));
            g.draw(new Ellipse2D.Double(c.x - RAYON - 5, c.y - RAYON - 5, 2 * RAYON + 10, 2 * RAYON + 10));
        }
        g.setColor(Theme.alpha(Theme.NUIT, 35));
        g.fill(new Ellipse2D.Double(c.x - RAYON + 1, c.y - RAYON + 3, 2 * RAYON, 2 * RAYON));
        Color fond = rouge ? Theme.DANGER : orange ? Theme.ALERTE : Color.WHITE;
        g.setColor(fond);
        g.fill(new Ellipse2D.Double(c.x - RAYON, c.y - RAYON, 2 * RAYON, 2 * RAYON));
        g.setColor(rouge || orange ? Color.WHITE : zone);
        g.setStroke(new BasicStroke(p == survol ? 4f : 3f));
        g.draw(new Ellipse2D.Double(c.x - RAYON + 1.5, c.y - RAYON + 1.5, 2 * RAYON - 3, 2 * RAYON - 3));
        g.setFont(Theme.police(Theme.GRAS, 11));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(rouge || orange ? Color.WHITE : Theme.TEXTE);
        g.drawString(p.getId(), (float) (c.x - fm.stringWidth(p.getId()) / 2.0), (float) (c.y + 4));

        // nom + altitude
        String nom = p.getNom();
        String alt = p.getAltitude() + " m";
        g.setFont(Theme.police(Theme.DEMI, 11.5f));
        fm = g.getFontMetrics();
        FontMetrics fa = g.getFontMetrics(Theme.police(Theme.NORMAL, 10.5f));
        float lw = fm.stringWidth(nom) + fa.stringWidth(alt) + 26;
        float lx = (float) c.x - lw / 2;
        float ly = (float) c.y + RAYON + 8;
        g.setColor(Theme.alpha(Theme.NUIT, 20));
        g.fill(new RoundRectangle2D.Float(lx, ly + 1, lw, 21, 21, 21));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(lx, ly, lw, 21, 21, 21));
        g.setColor(Theme.TEXTE);
        g.drawString(nom, lx + 10, ly + 14.5f);
        g.setFont(Theme.police(Theme.NORMAL, 10.5f));
        g.setColor(Theme.TEXTE_3);
        g.drawString(alt, lx + 16 + fm.stringWidth(nom), ly + 14.5f);

        // badges : entrée, bornes
        float bx = (float) c.x + RAYON + 5;
        float by = (float) c.y - RAYON + 2;
        if (domaine.getEntrees().contains(p)) {
            bx += Theme.pastille(g, "ENTRÉE", bx, by, Theme.SUCCES, Color.WHITE, Theme.police(Theme.GRAS, 9)) + 4;
        }
        for (Borne b : domaine.getBornes()) {
            if (b.getPoint() == p) {
                bx += Theme.pastille(g, b.getId(), bx, by, new Color(124, 58, 237), Color.WHITE,
                        Theme.police(Theme.GRAS, 9)) + 4;
            }
        }
    }

    // Dessine le numéro de chaque étape du trajet sur les tronçons.
    // Entrée : g = l'outil de dessin
    // Entrée : dec = le décalage de chaque tronçon
    // Sortie : rien
    private void dessinerNumeros(Graphics2D g, Map<Troncon, Double> dec) {
        Map<Troncon, List<Integer>> nums = new LinkedHashMap<>();
        for (int i = 0; i < trajet.size(); i++) {
            nums.computeIfAbsent(trajet.get(i), k -> new ArrayList<>()).add(i + 1);
        }
        g.setFont(Theme.police(Theme.GRAS, 10.5f));
        FontMetrics fm = g.getFontMetrics();
        for (Map.Entry<Troncon, List<Integer>> e : nums.entrySet()) {
            Point2D.Double p = sur(courbe(e.getKey(), dec.get(e.getKey())), 0.22);
            String s = e.getValue().toString().replaceAll("[\\[\\] ]", "");
            float w = Math.max(20, fm.stringWidth(s) + 10);
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float((float) p.x - w / 2 - 2, (float) p.y - 12, w + 4, 24, 24, 24));
            g.setColor(Theme.PRIMAIRE);
            g.fill(new RoundRectangle2D.Float((float) p.x - w / 2, (float) p.y - 10, w, 20, 20, 20));
            g.setColor(Color.WHITE);
            g.drawString(s, (float) p.x - fm.stringWidth(s) / 2f, (float) p.y + 4);
        }
    }

    // Dessine les 3 boutons de zoom en haut à droite.
    // Entrée : g = l'outil de dessin
    // Sortie : rien
    private void dessinerControles(Graphics2D g) {
        Icone.Forme[] formes = {Icone.Forme.PLUS, Icone.Forme.MOINS, Icone.Forme.CIBLE};
        for (int i = 0; i < 3; i++) {
            Rectangle r = bouton(i);
            g.setColor(Theme.alpha(Theme.NUIT, 25));
            g.fill(new RoundRectangle2D.Float(r.x, r.y + 2, r.width, r.height, 10, 10));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float(r.x, r.y, r.width, r.height, 10, 10));
            g.setColor(Theme.BORDURE);
            g.draw(new RoundRectangle2D.Float(r.x, r.y, r.width, r.height, 10, 10));
            new Icone(formes[i], 16, Theme.TEXTE_2).paintIcon(this, g, r.x + 9, r.y + 9);
        }
        g.setFont(Theme.police(Theme.MOYEN, 10.5f));
        g.setColor(Theme.TEXTE_3);
        String z = Math.round(zoom * 100) + " %";
        g.drawString(z, getWidth() - 33 - g.getFontMetrics().stringWidth(z) / 2f, 146);
    }

    // Dessine la légende en bas de la carte (couleurs des pistes, remontées, fermé, trajet).
    // Entrée : g = l'outil de dessin
    // Sortie : rien
    private void dessinerLegende(Graphics2D g) {
        String[] noms = {"Verte", "Bleue", "Rouge", "Noire", "Remontée", "Fermé", "Trajet"};
        Color[] cs = {Theme.couleur(snowride.modele.enums.Niveau.VERTE), Theme.couleur(snowride.modele.enums.Niveau.BLEUE),
                Theme.couleur(snowride.modele.enums.Niveau.ROUGE), Theme.couleur(snowride.modele.enums.Niveau.NOIRE),
                Theme.REMONTEE, Theme.FERME, Theme.PRIMAIRE};
        g.setFont(Theme.police(Theme.MOYEN, 11.5f));
        FontMetrics fm = g.getFontMetrics();
        int total = 0;
        int[] lw = new int[noms.length];
        for (int i = 0; i < noms.length; i++) {
            lw[i] = 30 + fm.stringWidth(noms[i]) + 16;
            total += lw[i];
        }
        int x0 = 16;
        int y0 = getHeight() - 52;
        g.setColor(Theme.alpha(Theme.NUIT, 18));
        g.fill(new RoundRectangle2D.Float(x0, y0 + 2, total + 16, 36, 12, 12));
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Float(x0, y0, total + 16, 36, 12, 12));
        int x = x0 + 14;
        int y = y0 + 18;
        for (int i = 0; i < noms.length; i++) {
            g.setColor(cs[i]);
            if (i == 4) {
                g.setStroke(new BasicStroke(2f));
                g.draw(new Line2D.Float(x, y, x + 22, y));
                g.fill(new Ellipse2D.Float(x + 8, y - 2.5f, 5, 5));
            } else if (i == 5) {
                g.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{4f, 4f}, 0f));
                g.draw(new Line2D.Float(x, y, x + 22, y));
            } else if (i == 6) {
                g.setColor(Theme.alpha(Theme.PRIMAIRE, 70));
                g.setStroke(new BasicStroke(9, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(x + 4, y, x + 18, y));
            } else {
                g.setStroke(new BasicStroke(3.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.draw(new Line2D.Float(x, y, x + 22, y));
            }
            g.setColor(Theme.TEXTE_2);
            g.drawString(noms[i], x + 30, y + 4);
            x += lw[i];
        }
    }
}
