package snowride.app.pages;

import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Bouton;
import snowride.app.ui.Carte;
import snowride.app.ui.Icone;
import snowride.app.ui.Theme;
import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.Niveau;
import snowride.modele.resultats.ResultatAccessibilite;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Tableau de bord : indicateurs clés (pistes et remontées ouvertes, points accessibles,
// kilomètres skiables), état par niveau, alertes en cours et carte du domaine.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageAccueil extends Page {
    private static final long serialVersionUID = 1L;

    private final Indicateur kPistes = new Indicateur("Pistes ouvertes", Icone.Forme.DESCENTE, Theme.PRIMAIRE);
    private final Indicateur kRemontees = new Indicateur("Remontées ouvertes", Icone.Forme.MONTEE, Theme.REMONTEE);
    private final Indicateur kPoints = new Indicateur("Points accessibles", Icone.Forme.REPERE, Theme.SUCCES);
    private final Indicateur kKm = new Indicateur("Domaine skiable", Icone.Forme.REGLE, new Color(124, 58, 237));
    private final JPanel niveaux = new JPanel();
    private final JPanel alertes = new JPanel();
    private final JPanel emplacementCarte = new JPanel(new BorderLayout());
    private final transient AnalyseAccessibilite accessibilite = new AnalyseAccessibilite();

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageAccueil(FenetreApp app) {
        super(app);
        setLayout(new BorderLayout(0, 20));
        JPanel kpis = new JPanel(new GridLayout(1, 4, 16, 0));
        kpis.setOpaque(false);
        kpis.add(kPistes);
        kpis.add(kRemontees);
        kpis.add(kPoints);
        kpis.add(kKm);
        add(kpis, BorderLayout.NORTH);

        niveaux.setOpaque(false);
        niveaux.setLayout(new BoxLayout(niveaux, BoxLayout.Y_AXIS));
        alertes.setOpaque(false);
        alertes.setLayout(new BoxLayout(alertes, BoxLayout.Y_AXIS));
        Carte cNiveaux = Carte.avecTitre("Pistes par niveau", "Ouvertes / total", niveaux);
        Carte cAlertes = Carte.avecTitre("Alertes en cours", "Fermetures et zones isolées", alertes);

        Bouton allerItineraire = new Bouton("Itinéraire", Icone.Forme.ITINERAIRE, Bouton.Style.SECONDAIRE);
        Bouton allerParcours = new Bouton("Parcours", Icone.Forme.BOUCLE, Bouton.Style.SECONDAIRE);
        allerItineraire.addActionListener(e -> app.naviguer(FenetreApp.ITINERAIRE));
        allerParcours.addActionListener(e -> app.naviguer(FenetreApp.PARCOURS));
        JPanel acces = new JPanel(new GridLayout(1, 2, 10, 0));
        acces.setOpaque(false);
        acces.add(allerItineraire);
        acces.add(allerParcours);
        Carte cAcces = Carte.avecTitre("Accès rapide", null, acces);

        JPanel gauche = colonne(16, cNiveaux, cAlertes, cAcces);
        JPanel g2 = new JPanel(new BorderLayout());
        g2.setOpaque(false);
        g2.add(gauche, BorderLayout.NORTH);
        g2.setPreferredSize(new Dimension(380, 100));
        JPanel bas = new JPanel(new BorderLayout(20, 0));
        bas.setOpaque(false);
        bas.add(g2, BorderLayout.WEST);
        emplacementCarte.setOpaque(false);
        bas.add(emplacementCarte, BorderLayout.CENTER);
        add(bas, BorderLayout.CENTER);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        DomaineSkiable d = domaine();
        return d == null ? "Tableau de bord" : d.getNom();
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Tableau de bord — état du domaine en temps réel";
    }

    // Indique si la page s'affiche à côté de la carte.
    // Entrée : rien
    // Sortie : true si la carte est visible avec cette page
    @Override
    public boolean avecCarte() {
        return false;
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        emplacementCarte.add(app.getCadreCarte(), BorderLayout.CENTER);
        emplacementCarte.revalidate();
        rafraichir();
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        rafraichir();
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        rafraichir();
    }

    // Appelée lors d'un clic sur une piste ou une remontée de la carte.
    // Entrée : t = tronçon cliqué
    // Sortie : rien
    @Override
    public void tronconClique(Troncon t) {
        carte().setSelection(java.util.Collections.singletonList(t));
    }

    // Recalcule tous les indicateurs.
    // Entrée : rien
    // Sortie : rien
    public void rafraichir() {
        DomaineSkiable d = domaine();
        niveaux.removeAll();
        alertes.removeAll();
        if (d == null) {
            return;
        }
        List<Piste> pistes = d.getPistes();
        List<Remontee> rem = d.getRemontees();
        long po = pistes.stream().filter(Troncon::estOuvert).count();
        long ro = rem.stream().filter(Troncon::estOuvert).count();
        ResultatAccessibilite acc = accessibilite.analyser(d);
        int nbPoints = d.getPoints().size();
        int accessibles = nbPoints - acc.getInaccessibles().size();
        double kmOuverts = pistes.stream().filter(Troncon::estOuvert).mapToDouble(Troncon::getLongueur).sum() / 1000;
        double kmTotal = pistes.stream().mapToDouble(Troncon::getLongueur).sum() / 1000;
        kPistes.maj(po + " / " + pistes.size(), pistes.isEmpty() ? 0 : po / (double) pistes.size(),
                pistes.size() - po == 0 ? "Toutes ouvertes" : (pistes.size() - po) + " fermée(s)");
        kRemontees.maj(ro + " / " + rem.size(), rem.isEmpty() ? 0 : ro / (double) rem.size(),
                rem.size() - ro == 0 ? "Toutes en service" : (rem.size() - ro) + " à l'arrêt");
        kPoints.maj(accessibles + " / " + nbPoints, nbPoints == 0 ? 0 : accessibles / (double) nbPoints,
                acc.getInaccessibles().isEmpty() ? "Tout le domaine est desservi" : acc.getInaccessibles().size() + " isolé(s)");
        kKm.maj(String.format("%.1f km", kmOuverts).replace('.', ','), kmTotal == 0 ? 0 : kmOuverts / kmTotal,
                String.format("sur %.1f km de pistes", kmTotal).replace('.', ','));

        for (Niveau n : Niveau.values()) {
            int total = 0;
            int ouv = 0;
            for (Piste p : pistes) {
                if (p.getNiveau() == n) {
                    total++;
                    ouv += p.estOuvert() ? 1 : 0;
                }
            }
            niveaux.add(new BarreNiveau(n, ouv, total));
        }

        List<String[]> items = new ArrayList<>();
        for (Troncon t : d.getTroncons()) {
            if (!t.estOuvert()) {
                items.add(new String[]{"d", t.getNom() + " (" + t.getId() + ")", (t instanceof Piste ? "Piste" : "Remontée") + " fermée"});
            }
        }
        for (Point p : acc.getInaccessibles()) {
            items.add(new String[]{"d", p.getNom() + " (" + p.getId() + ")", "Inaccessible depuis les entrées"});
        }
        for (Point p : acc.getPieges()) {
            items.add(new String[]{"a", p.getNom() + " (" + p.getId() + ")", "Retour impossible vers une entrée"});
        }
        if (items.isEmpty()) {
            items.add(new String[]{"s", "Aucune alerte", "Tout le domaine est ouvert et accessible"});
        }
        for (String[] it : items.subList(0, Math.min(6, items.size()))) {
            alertes.add(new LigneAlerte(it[0], it[1], it[2]));
        }
        if (items.size() > 6) {
            JLabel plus = Theme.label("+ " + (items.size() - 6) + " autre(s)", Theme.MOYEN, 12, Theme.TEXTE_3);
            plus.setBorder(BorderFactory.createEmptyBorder(6, 4, 0, 0));
            alertes.add(plus);
        }
        niveaux.revalidate();
        alertes.revalidate();
        repaint();
    }

    // Carte indicateur : icône, libellé, grande valeur, barre de progression.
    private static final class Indicateur extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String libelle;
        private final transient Icone icone;
        private final Color teinte;
        private String valeur = "—";
        private String detail = "";
        private double ratio;

        // Crée une carte d'indicateur (ex. pistes ouvertes).
        // Entrée : libelle = le nom de l'indicateur
        // Entrée : forme = l'icône
        // Entrée : teinte = la couleur
        // Sortie : rien (constructeur : il crée l'objet)
        Indicateur(String libelle, Icone.Forme forme, Color teinte) {
            this.libelle = libelle;
            this.icone = new Icone(forme, 18, teinte);
            this.teinte = teinte;
        }

        // Met à jour la valeur affichée par l'indicateur.
        // Entrée : v = la valeur en texte (ex. "8 / 10")
        // Entrée : r = le remplissage de la barre, entre 0 et 1
        // Entrée : d = le petit texte de détail
        // Sortie : rien
        void maj(String v, double r, String d) {
            valeur = v;
            ratio = Math.max(0, Math.min(1, r));
            detail = d;
            repaint();
        }

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(220, 132);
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
            g.setColor(Theme.alpha(Theme.NUIT, 12));
            g.fill(new RoundRectangle2D.Float(1, 3, w, h, 14, 14));
            g.setColor(Color.WHITE);
            g.fill(new RoundRectangle2D.Float(1, 1, w, h, 14, 14));
            g.setColor(Theme.BORDURE);
            g.draw(new RoundRectangle2D.Float(1, 1, w, h, 14, 14));
            g.setColor(Theme.eclaircir(teinte, 0.88));
            g.fill(new RoundRectangle2D.Float(20, 20, 38, 38, 11, 11));
            icone.paintIcon(this, g, 30, 30);
            g.setFont(Theme.police(Theme.MOYEN, 12.5f));
            g.setColor(Theme.TEXTE_2);
            g.drawString(libelle, 70, 35);
            g.setFont(Theme.police(Theme.NORMAL, 11.5f));
            g.setColor(Theme.TEXTE_3);
            g.drawString(detail, 70, 52);
            g.setFont(Theme.police(Theme.GRAS, 26));
            g.setColor(Theme.TEXTE);
            g.drawString(valeur, 20, 96);
            int bw = w - 40;
            g.setColor(Theme.FOND);
            g.fill(new RoundRectangle2D.Float(20, 108, bw, 6, 6, 6));
            g.setColor(ratio >= 0.999 ? teinte : ratio > 0.6 ? teinte : Theme.ALERTE);
            g.fill(new RoundRectangle2D.Float(20, 108, (float) (bw * ratio), 6, 6, 6));
            g.dispose();
        }
    }

    // Ligne « niveau » : pastille, nom, compte, barre.
    private static final class BarreNiveau extends JComponent {
        private static final long serialVersionUID = 1L;
        private final Niveau niveau;
        private final int ouvertes;
        private final int total;

        // Crée une barre qui montre combien de pistes d'un niveau sont ouvertes.
        // Entrée : n = le niveau (couleur)
        // Entrée : ouvertes = le nombre de pistes ouvertes
        // Entrée : total = le nombre total de pistes de ce niveau
        // Sortie : rien (constructeur : il crée l'objet)
        BarreNiveau(Niveau n, int ouvertes, int total) {
            this.niveau = n;
            this.ouvertes = ouvertes;
            this.total = total;
            setAlignmentX(LEFT_ALIGNMENT);
        }

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(300, 40);
        }

        // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
        // Entrée : rien
        // Sortie : la taille maximale
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 40);
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            Color c = Theme.couleur(niveau);
            g.setColor(c);
            g.fill(new RoundRectangle2D.Float(0, 7, 10, 10, 4, 4));
            g.setFont(Theme.police(Theme.MOYEN, 13));
            g.setColor(Theme.TEXTE);
            String n = niveau.name().charAt(0) + niveau.name().substring(1).toLowerCase() + "s";
            g.drawString(n, 18, 16);
            String s = ouvertes + " / " + total;
            g.setFont(Theme.police(Theme.DEMI, 12.5f));
            FontMetrics fm = g.getFontMetrics();
            g.setColor(Theme.TEXTE_2);
            g.drawString(s, getWidth() - fm.stringWidth(s), 16);
            g.setColor(Theme.FOND);
            g.fill(new RoundRectangle2D.Float(0, 25, getWidth(), 6, 6, 6));
            if (total > 0) {
                g.setColor(c);
                g.fill(new RoundRectangle2D.Float(0, 25, (float) (getWidth() * ouvertes / (double) total), 6, 6, 6));
            }
            g.dispose();
        }
    }

    // Ligne d'alerte.
    private static final class LigneAlerte extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String type;
        private final String titre;
        private final String detail;

        // Crée une ligne d'alerte (ex. une piste fermée).
        // Entrée : type = le type d'alerte (change la couleur)
        // Entrée : titre = le titre
        // Entrée : detail = le texte de détail
        // Sortie : rien (constructeur : il crée l'objet)
        LigneAlerte(String type, String titre, String detail) {
            this.type = type;
            this.titre = titre;
            this.detail = detail;
            setAlignmentX(LEFT_ALIGNMENT);
        }

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(300, 46);
        }

        // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
        // Entrée : rien
        // Sortie : la taille maximale
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 46);
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            Color c = type.equals("s") ? Theme.SUCCES : type.equals("a") ? Theme.ALERTE : Theme.DANGER;
            g.setColor(Theme.eclaircir(c, 0.86));
            g.fill(new Ellipse2D.Float(0, 7, 28, 28));
            new Icone(type.equals("s") ? Icone.Forme.COCHE : Icone.Forme.IMPACT, 15, c).paintIcon(this, g, 6, 13);
            g.setFont(Theme.police(Theme.DEMI, 13));
            g.setColor(Theme.TEXTE);
            g.drawString(titre, 40, 19);
            g.setFont(Theme.police(Theme.NORMAL, 11.5f));
            g.setColor(Theme.TEXTE_3);
            g.drawString(detail, 40, 36);
            g.dispose();
        }
    }
}
