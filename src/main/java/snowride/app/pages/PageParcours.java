package snowride.app.pages;

import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Alerte;
import snowride.app.ui.Bouton;
import snowride.app.ui.Carte;
import snowride.app.ui.Chronologie;
import snowride.app.ui.Compteur;
import snowride.app.ui.Icone;
import snowride.app.ui.Interrupteur;
import snowride.app.ui.Selecteur;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.algorithmes.RechercheParcours;
import snowride.modele.domaine.Point;
import snowride.modele.resultats.Trajet;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// Page « Parcours de glisse » (UC2) : enchaîner des descentes dans une durée maximale,
// avec ou sans retour au départ. Toutes les solutions du DFS sont proposées.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageParcours extends Page {
    private static final long serialVersionUID = 1L;

    private final Selecteur<Point> depart = new Selecteur<>();
    private final Interrupteur boucle = new Interrupteur(true);
    private final Compteur descentes = new Compteur(1, 1, 20, 1, "");
    private final Compteur duree = new Compteur(15, 0, 600, 5, "min");
    private final PanneauPreferences preferences = new PanneauPreferences(true);
    private final Alerte alerte = new Alerte();
    private final Carte resultats = new Carte();
    private final JPanel liste = new JPanel();
    private final JLabel entete = Theme.label(" ", Theme.DEMI, 15, Theme.TEXTE);
    private final Chronologie frise = new Chronologie();
    private final transient RechercheParcours recherche = new RechercheParcours();
    private transient List<Trajet> solutions = new ArrayList<>();
    private int choisi = -1;
    private boolean calcule;

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageParcours(FenetreApp app) {
        super(app);
        depart.setLibelles(Point::getNom, p -> p.getId() + " · " + p.getAltitude() + " m");
        depart.setIcone(Icone.Forme.REPERE);
        depart.addActionListener(e -> majCarte());
        boucle.addActionListener(e -> boucle.setActif(!boucle.isActif()));

        Carte session = new Carte();
        JPanel lBoucle = new JPanel(new BorderLayout());
        lBoucle.setOpaque(false);
        JPanel tb = colonne(2, Theme.label("Revenir au point de départ", Theme.MOYEN, 13, Theme.TEXTE),
                Theme.label("Parcours en boucle", Theme.NORMAL, 11.5f, Theme.TEXTE_3));
        lBoucle.add(tb, BorderLayout.WEST);
        lBoucle.add(boucle, BorderLayout.EAST);
        lBoucle.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        JPanel compteurs = new JPanel(new java.awt.GridLayout(1, 2, 12, 0));
        compteurs.setOpaque(false);
        compteurs.add(champ("Descentes minimum", descentes));
        compteurs.add(champ("Durée maximale", duree));
        compteurs.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        session.add(colonne(0, Theme.titre("Votre session"), espace(14), champ("Point de départ", depart), espace(16),
                lBoucle, espace(16), compteurs));

        Bouton chercher = grandBouton("Trouver des parcours", Icone.Forme.BOUCLE);
        chercher.addActionListener(e -> chercher(true));

        liste.setOpaque(false);
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
        resultats.add(colonne(0, entete, espace(12), liste, espace(14), separateur(), espace(14),
                Theme.rubrique("Détail du parcours"), espace(8), frise));
        resultats.setVisible(false);
        add(colonne(16, session, preferences, chercher, alerte, resultats), BorderLayout.NORTH);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Parcours de glisse";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Enchaînez les descentes selon votre temps disponible";
    }

    // Lance la recherche.
    // Entrée : notifier = true pour afficher une notification
    // Sortie : rien
    public void chercher(boolean notifier) {
        if (domaine() == null) {
            return;
        }
        Criteres c = preferences.criteres();
        if (c == null) {
            alerte.afficher(Toast.Type.ALERTE, "Préférences incomplètes",
                    "Sélectionnez au moins un niveau de piste et un type de remontée.");
            return;
        }
        int minutes = duree.getValeur();
        c.setDureeMax(minutes * 60);
        Point dep = depart.getChoix();
        calcule = true;
        Optional<Trajet> best = recherche.chercher(domaine(), dep, c, boucle.isActif(), descentes.getValeur());
        solutions = new ArrayList<>();
        if (best.isPresent()) {
            solutions.addAll(recherche.getSolutions());
            alerte.masquer();
            entete.setText(solutions.size() + " parcours trouvé" + (solutions.size() > 1 ? "s" : ""));
            if (notifier) {
                app.notifier(solutions.size() + " parcours en moins de " + minutes + " min depuis " + dep.getNom(),
                        Toast.Type.SUCCES);
            }
        } else {
            Optional<Trajet> proche = recherche.chercherPlusProche(domaine(), dep, c, boucle.isActif(),
                    descentes.getValeur());
            if (proche.isPresent()) {
                solutions.add(proche.get());
                alerte.afficher(Toast.Type.ALERTE, "Aucun parcours en " + minutes + " min",
                        "Voici le parcours le plus proche : " + Theme.duree(proche.get().getDureeTotale()) + ".");
                entete.setText("Parcours le plus proche");
            } else {
                alerte.afficher(Toast.Type.ERREUR, "Aucun parcours possible",
                        "Aucun parcours n'existe depuis ce point avec ces préférences.");
            }
        }
        remplirListe();
        selectionner(solutions.isEmpty() ? -1 : 0);
        resultats.setVisible(!solutions.isEmpty());
        revalidate();
        repaint();
    }

    // Remplit la liste avec les meilleurs parcours trouvés (8 maximum).
    // Entrée : rien
    // Sortie : rien
    private void remplirListe() {
        liste.removeAll();
        for (int i = 0; i < Math.min(8, solutions.size()); i++) {
            liste.add(new LigneSolution(i));
            liste.add(espace(6));
        }
    }

    // Sélectionne un des parcours trouvés et l'affiche sur la frise et la carte.
    // Entrée : i = le rang du parcours (-1 = aucun)
    // Sortie : rien
    private void selectionner(int i) {
        choisi = i;
        for (java.awt.Component c : liste.getComponents()) {
            c.repaint();
        }
        if (i >= 0) {
            frise.setTrajet(depart.getChoix(), solutions.get(i).getEtapes());
        } else {
            frise.vider();
        }
        majCarte();
    }

    // Met à jour la carte avec le départ et le parcours choisi.
    // Entrée : rien
    // Sortie : rien
    private void majCarte() {
        if (!visible()) {
            return;
        }
        carte().setDepartArrivee(depart.getChoix(), null);
        carte().setTrajet(choisi >= 0 && choisi < solutions.size() ? solutions.get(choisi).getEtapes()
                : new ArrayList<>(), true);
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        majCarte();
    }

    // Appelée lors d'un clic sur un point de la carte.
    // Entrée : p = point cliqué
    // Sortie : rien
    @Override
    public void pointClique(Point p) {
        depart.setSelectedItem(p);
        chercher(true);
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        DefaultComboBoxModel<Point> m = new DefaultComboBoxModel<>();
        if (domaine() != null) {
            for (Point p : domaine().getPoints()) {
                m.addElement(p);
            }
        }
        depart.setModel(m);
        if (app.getPointBorne() != null) {
            depart.setSelectedItem(app.getPointBorne());
        }
        solutions = new ArrayList<>();
        choisi = -1;
        calcule = false;
        resultats.setVisible(false);
        alerte.masquer();
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        if (calcule) {
            chercher(false);
        }
    }

    // Appelée quand l'usager change de borne.
    // Entrée : p = point de la borne (peut être null)
    // Sortie : rien
    @Override
    public void borneChangee(Point p) {
        if (p != null) {
            depart.setSelectedItem(p);
        }
    }

    // Carte cliquable représentant une solution.
    private final class LigneSolution extends JComponent {
        private static final long serialVersionUID = 1L;
        private final int rang;
        private boolean survol;

        // Crée la ligne qui présente un parcours trouvé.
        // Entrée : rang = le rang du parcours (0 = le meilleur)
        // Sortie : rien (constructeur : il crée l'objet)
        LigneSolution(int rang) {
            this.rang = rang;
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder());
            addMouseListener(new MouseAdapter() {
                // Appelée quand on clique avec la souris.
                // Entrée : e = l'événement souris (position, bouton...)
                // Sortie : rien
                @Override
                public void mouseClicked(MouseEvent e) {
                    selectionner(rang);
                }

                // Appelée quand la souris entre sur le composant (effet de survol).
                // Entrée : e = l'événement souris (position, bouton...)
                // Sortie : rien
                @Override
                public void mouseEntered(MouseEvent e) {
                    survol = true;
                    repaint();
                }

                // Appelée quand la souris sort du composant (on enlève le survol).
                // Entrée : e = l'événement souris (position, bouton...)
                // Sortie : rien
                @Override
                public void mouseExited(MouseEvent e) {
                    survol = false;
                    repaint();
                }
            });
        }

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(360, 56);
        }

        // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
        // Entrée : rien
        // Sortie : la taille maximale
        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 56);
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            Trajet t = solutions.get(rang);
            boolean sel = rang == choisi;
            RoundRectangle2D.Float f = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(sel ? Theme.PRIMAIRE_CLAIR : survol ? Theme.SURFACE_2 : Theme.SURFACE);
            g.fill(f);
            g.setColor(sel ? Theme.alpha(Theme.PRIMAIRE, 160) : Theme.BORDURE);
            g.draw(f);
            g.setColor(sel ? Theme.PRIMAIRE : Theme.FOND);
            g.fill(new Ellipse2D.Float(12, 14, 28, 28));
            g.setFont(Theme.police(Theme.GRAS, 12));
            FontMetrics fm = g.getFontMetrics();
            String r = String.valueOf(rang + 1);
            g.setColor(sel ? java.awt.Color.WHITE : Theme.TEXTE_2);
            g.drawString(r, 26 - fm.stringWidth(r) / 2f, 32);
            g.setFont(Theme.police(Theme.DEMI, 13));
            g.setColor(Theme.TEXTE);
            g.drawString(t.getResumeEtapes(), 52, 25);
            g.setFont(Theme.police(Theme.NORMAL, 11.5f));
            g.setColor(Theme.TEXTE_3);
            g.drawString(t.getNbDescentes() + " descente(s) · " + t.getNbRemontees() + " remontée(s) · "
                    + Theme.distance(t.getDistanceTotale()), 52, 42);
            String d = Theme.duree(t.getDureeTotale());
            g.setFont(Theme.police(Theme.GRAS, 13.5f));
            fm = g.getFontMetrics();
            g.setColor(sel ? Theme.PRIMAIRE : Theme.TEXTE);
            g.drawString(d, getWidth() - fm.stringWidth(d) - 14, 33);
            g.dispose();
        }
    }
}
