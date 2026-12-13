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
import snowride.app.ui.Stat;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.algorithmes.Dijkstra;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.Trajet;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Optional;

// Page « Itinéraire » (UC1) : choix du départ et de l'arrivée (listes ou clics sur la carte),
// préférences, calcul par Dijkstra, résultat détaillé sous forme de frise.
// Le résultat est recalculé automatiquement quand l'état du domaine change.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageItineraire extends Page {
    private static final long serialVersionUID = 1L;

    private final Selecteur<Point> depart = new Selecteur<>();
    private final Selecteur<Point> arrivee = new Selecteur<>();
    private final PanneauPreferences preferences = new PanneauPreferences(true);
    private final Interrupteur limite = new Interrupteur(false);
    private final Compteur dureeMax = new Compteur(30, 5, 300, 5, "min");
    private final Carte resultat = new Carte();
    private final JLabel grandeDuree = Theme.label(" ", Theme.GRAS, 30, Theme.TEXTE);
    private final JLabel resume = Theme.label(" ", Theme.NORMAL, 12.5f, Theme.TEXTE_2);
    private final Stat stDistance = new Stat(Icone.Forme.REGLE, Theme.PRIMAIRE, "distance");
    private final Stat stDescentes = new Stat(Icone.Forme.DESCENTE, Theme.SUCCES, "descentes");
    private final Stat stRemontees = new Stat(Icone.Forme.MONTEE, Theme.REMONTEE, "remontées");
    private final Chronologie frise = new Chronologie();
    private final Alerte alerte = new Alerte();
    private final transient Dijkstra dijkstra = new Dijkstra();
    private transient Trajet dernier;
    private boolean calcule;
    private boolean prochainDepart = true;

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageItineraire(FenetreApp app) {
        super(app);
        for (Selecteur<Point> s : java.util.Arrays.asList(depart, arrivee)) {
            s.setLibelles(Point::getNom, p -> p.getId() + " · " + p.getAltitude() + " m");
            s.addActionListener(e -> majCarte());
        }
        depart.setIcone(Icone.Forme.REPERE);
        arrivee.setIcone(Icone.Forme.REPERE);

        Bouton inverser = new Bouton("", Icone.Forme.ECHANGE, Bouton.Style.SECONDAIRE, 40);
        inverser.setToolTipText("Inverser départ et arrivée");
        inverser.addActionListener(e -> {
            Object d = depart.getSelectedItem();
            depart.setSelectedItem(arrivee.getSelectedItem());
            arrivee.setSelectedItem(d);
        });
        JPanel ligneArrivee = new JPanel(new BorderLayout(8, 0));
        ligneArrivee.setOpaque(false);
        ligneArrivee.add(arrivee, BorderLayout.CENTER);
        ligneArrivee.add(inverser, BorderLayout.EAST);
        ligneArrivee.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));

        Carte trajet = new Carte();
        JLabel aide = Theme.label("<html>Astuce : cliquez sur la carte — 1<sup>er</sup> clic = départ, 2<sup>e</sup> = arrivée.</html>",
                Theme.NORMAL, 12, Theme.TEXTE_3);
        trajet.add(colonne(0, Theme.titre("Votre trajet"), espace(4), aide, espace(14),
                champ("Départ", depart), espace(12), champ("Arrivée", ligneArrivee)));

        limite.addActionListener(e -> {
            limite.setActif(!limite.isActif());
            dureeMax.setEnabled(limite.isActif());
        });
        dureeMax.setEnabled(false);
        JPanel ligneLimite = new JPanel(new BorderLayout(10, 0));
        ligneLimite.setOpaque(false);
        JLabel ll = Theme.label("Limiter la durée", Theme.MOYEN, 13, Theme.TEXTE);
        JPanel gl = ligne(10, limite, ll);
        ligneLimite.add(gl, BorderLayout.WEST);
        ligneLimite.add(dureeMax, BorderLayout.EAST);
        preferences.add(Box.createRigidArea(new Dimension(0, 16)));
        preferences.add(ligneLimite);

        Bouton calculer = new Bouton("Calculer l'itinéraire", Icone.Forme.ITINERAIRE, Bouton.Style.PRIMAIRE, 44) {
            private static final long serialVersionUID = 1L;

            // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
            // Entrée : rien
            // Sortie : la taille maximale
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, 44);
            }

            // Donne la taille idéale du composant (utilisée par le layout pour le placer).
            // Entrée : rien
            // Sortie : la taille idéale (largeur, hauteur)
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(380, 44);
            }
        };
        calculer.addActionListener(e -> calculer(true));

        JPanel stats = new JPanel(new GridLayout(1, 3, 6, 0));
        stats.setOpaque(false);
        stats.add(stDistance);
        stats.add(stDescentes);
        stats.add(stRemontees);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        JLabel rubrique = Theme.rubrique("Durée estimée");
        resultat.add(colonne(0, rubrique, espace(4), grandeDuree, resume, espace(16), stats, espace(18),
                separateur(), espace(14), Theme.rubrique("Étapes"), espace(8), frise));
        resultat.setVisible(false);

        add(colonne(16, trajet, preferences, calculer, alerte, resultat), BorderLayout.NORTH);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Itinéraire";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Trouvez le meilleur chemin entre deux points du domaine";
    }

    // Lance le calcul.
    // Entrée : notifier = true pour afficher une notification
    // Sortie : rien
    public void calculer(boolean notifier) {
        if (domaine() == null) {
            return;
        }
        Criteres c = preferences.criteres();
        if (c == null) {
            alerte.afficher(Toast.Type.ALERTE, "Préférences incomplètes",
                    "Sélectionnez au moins un niveau de piste et un type de remontée.");
            resultat.setVisible(false);
            return;
        }
        if (limite.isActif()) {
            c.setDureeMax(dureeMax.getValeur() * 60);
        }
        Point dep = depart.getChoix();
        Point arr = arrivee.getChoix();
        calcule = true;
        Optional<Trajet> t = dijkstra.plusCourtChemin(domaine(), dep, arr, c);
        if (t.isPresent()) {
            dernier = t.get();
            alerte.masquer();
            grandeDuree.setText(Theme.duree(dernier.getDureeTotale()));
            resume.setText(dep.getNom() + "  →  " + arr.getNom());
            stDistance.setValeur(Theme.distance(dernier.getDistanceTotale()));
            stDescentes.setValeur(String.valueOf(dernier.getNbDescentes()));
            stRemontees.setValeur(String.valueOf(dernier.getNbRemontees()));
            frise.setTrajet(dep, dernier.getEtapes());
            resultat.setVisible(true);
            if (notifier) {
                app.notifier("Itinéraire calculé : " + Theme.duree(dernier.getDureeTotale()) + " · "
                        + Theme.distance(dernier.getDistanceTotale()), Toast.Type.SUCCES);
            }
        } else {
            dernier = null;
            resultat.setVisible(false);
            alerte.afficher(Toast.Type.ERREUR, "Aucun itinéraire de " + dep.getNom() + " vers " + arr.getNom(),
                    "Critère bloquant : " + dijkstra.diagnostiquer(domaine(), dep, arr, c));
        }
        revalidate();
        repaint();
        majCarte();
    }

    // Met à jour la carte : départ, arrivée et trajet trouvé.
    // Entrée : rien
    // Sortie : rien
    private void majCarte() {
        if (!visible()) {
            return;
        }
        carte().setDepartArrivee(depart.getChoix(), arrivee.getChoix());
        carte().setTrajet(dernier != null ? dernier.getEtapes() : new ArrayList<>(), true);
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
        if (prochainDepart) {
            depart.setSelectedItem(p);
            app.notifier("Départ : " + p.getNom() + " — cliquez maintenant sur l'arrivée", Toast.Type.INFO);
        } else {
            arrivee.setSelectedItem(p);
            calculer(true);
        }
        prochainDepart = !prochainDepart;
    }

    // Appelée lors d'un clic sur une piste ou une remontée de la carte.
    // Entrée : t = tronçon cliqué
    // Sortie : rien
    @Override
    public void tronconClique(Troncon t) {
        carte().setSelection(Collections.singletonList(t));
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        DefaultComboBoxModel<Point> m1 = new DefaultComboBoxModel<>();
        DefaultComboBoxModel<Point> m2 = new DefaultComboBoxModel<>();
        if (domaine() != null) {
            for (Point p : domaine().getPoints()) {
                m1.addElement(p);
                m2.addElement(p);
            }
        }
        depart.setModel(m1);
        arrivee.setModel(m2);
        if (app.getPointBorne() != null) {
            depart.setSelectedItem(app.getPointBorne());
        }
        if (m2.getSize() > 1) {
            arrivee.setSelectedIndex(m2.getSize() - 1);
        }
        dernier = null;
        calcule = false;
        resultat.setVisible(false);
        alerte.masquer();
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        if (calcule) {
            calculer(false);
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

    // Choisit départ et arrivée (démonstrations, tests).
    // Entrée : dep = départ
    // Entrée : arr = arrivée
    // Sortie : rien (le choix, entre 0 (retour) et n)
    public void choisir(Point dep, Point arr) {
        depart.setSelectedItem(dep);
        arrivee.setSelectedItem(arr);
    }
}
