package snowride.app.pages;

import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Alerte;
import snowride.app.ui.Bouton;
import snowride.app.ui.Carte;
import snowride.app.ui.Chronologie;
import snowride.app.ui.Icone;
import snowride.app.ui.Puce;
import snowride.app.ui.Selecteur;
import snowride.app.ui.Stat;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.modele.algorithmes.PostierChinois;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.CircuitDamage;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Page « Damage des pistes » (extension, gestionnaire) : choix du garage et des pistes,
// tournée calculée par plus proche voisin + Dijkstra, circuit affiché sur la carte.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageDamage extends Page {
    private static final long serialVersionUID = 1L;
    private final Selecteur<Point> garage = new Selecteur<>();
    private final JPanel grille = new JPanel(new GridLayout(0, 3, 8, 8));
    private final transient Map<Piste, Puce> puces = new LinkedHashMap<>();
    private final Carte resultat = new Carte();
    private final Stat stDuree = new Stat(Icone.Forme.HORLOGE, Theme.PRIMAIRE, "durée");
    private final Stat stDistance = new Stat(Icone.Forme.REGLE, Theme.SUCCES, "distance");
    private final Stat stPistes = new Stat(Icone.Forme.DESCENTE, new java.awt.Color(124, 58, 237), "pistes damées");
    private final JLabel ordre = Theme.label(" ", Theme.NORMAL, 12.5f, Theme.TEXTE_2);
    private final Chronologie frise = new Chronologie();
    private final Alerte alerte = new Alerte();
    private final transient PostierChinois postier = new PostierChinois();
    private transient CircuitDamage dernier;

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageDamage(FenetreApp app) {
        super(app);
        garage.setLibelles(Point::getNom, p -> p.getId());
        garage.setIcone(Icone.Forme.DAMAGE);
        garage.addActionListener(e -> afficher());
        grille.setOpaque(false);
        Bouton tout = new Bouton("Tout", null, Bouton.Style.FANTOME, 30);
        Bouton rien = new Bouton("Aucune", null, Bouton.Style.FANTOME, 30);
        tout.addActionListener(e -> puces.values().forEach(p -> p.setSelected(true)));
        rien.addActionListener(e -> puces.values().forEach(p -> p.setSelected(false)));
        JPanel entetePistes = new JPanel(new BorderLayout());
        entetePistes.setOpaque(false);
        entetePistes.add(Theme.rubrique("Pistes à damer"), BorderLayout.WEST);
        JPanel tr = new JPanel(new FlowLayout(FlowLayout.RIGHT, 2, 0));
        tr.setOpaque(false);
        tr.add(tout);
        tr.add(rien);
        entetePistes.add(tr, BorderLayout.EAST);
        entetePistes.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        Carte config = new Carte();
        config.add(colonne(0, Theme.titre("Tournée d'entretien"), espace(4),
                Theme.label("Les dameuses peuvent emprunter les pistes fermées", Theme.NORMAL, 12, Theme.TEXTE_3),
                espace(14), champ("Garage des dameuses", garage), espace(16), entetePistes, espace(8), grille));

        Bouton planifier = grandBouton("Planifier la tournée", Icone.Forme.DAMAGE);
        planifier.addActionListener(e -> planifier());

        JPanel stats = new JPanel(new GridLayout(1, 3, 6, 0));
        stats.setOpaque(false);
        stats.add(stDuree);
        stats.add(stDistance);
        stats.add(stPistes);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        JLabel note = Theme.label("Heuristique du plus proche voisin + Dijkstra (non forcément optimale)",
                Theme.NORMAL, 11.5f, Theme.TEXTE_3);
        resultat.add(colonne(0, Theme.titre("Tournée proposée"), espace(14), stats, espace(14), ordre, espace(4), note,
                espace(14), separateur(), espace(14), Theme.rubrique("Circuit complet"), espace(8), frise));
        resultat.setVisible(false);
        add(colonne(16, config, planifier, alerte, resultat), BorderLayout.NORTH);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Damage des pistes";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Planifiez la tournée des dameuses";
    }

    // Récupère les pistes cochées et calcule la tournée de la dameuse (PostierChinois).
    // Entrée : rien
    // Sortie : rien
    private void planifier() {
        List<Piste> choix = new ArrayList<>();
        puces.forEach((p, c) -> {
            if (c.isSelected()) {
                choix.add(p);
            }
        });
        if (choix.isEmpty()) {
            app.notifier("Sélectionnez au moins une piste à damer", Toast.Type.ALERTE);
            return;
        }
        try {
            dernier = postier.calculerCircuit(domaine(), garage.getChoix(), choix);
            alerte.masquer();
            stDuree.setValeur(Theme.duree(dernier.getDureeTotale()));
            stDistance.setValeur(Theme.distance(dernier.getDistanceTotale()));
            stPistes.setValeur(String.valueOf(dernier.getOrdre().size()));
            List<String> ids = new ArrayList<>();
            for (Piste p : dernier.getOrdre()) {
                ids.add(p.getId());
            }
            ordre.setText("<html>Ordre de damage : <b>" + String.join("  →  ", ids) + "</b></html>");
            frise.setTrajet(dernier.getGarage(), dernier.getEtapes());
            resultat.setVisible(true);
            app.notifier("Tournée planifiée : " + Theme.duree(dernier.getDureeTotale()), Toast.Type.SUCCES);
        } catch (IllegalStateException ex) {
            dernier = null;
            resultat.setVisible(false);
            alerte.afficher(Toast.Type.ERREUR, "Tournée impossible", ex.getMessage());
        }
        revalidate();
        repaint();
        afficher();
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        if (!visible()) {
            return;
        }
        carte().effacer();
        carte().setDepartArrivee(garage.getChoix(), null);
        if (dernier != null) {
            carte().setTrajet(dernier.getEtapes(), true);
        }
    }

    // Appelée lors d'un clic sur un point de la carte.
    // Entrée : p = point cliqué
    // Sortie : rien
    @Override
    public void pointClique(Point p) {
        garage.setSelectedItem(p);
    }

    // Appelée lors d'un clic sur une piste ou une remontée de la carte.
    // Entrée : t = tronçon cliqué
    // Sortie : rien
    @Override
    public void tronconClique(Troncon t) {
        Puce p = puces.get(t);
        if (p != null) {
            p.setSelected(!p.isSelected());
        }
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        grille.removeAll();
        puces.clear();
        dernier = null;
        resultat.setVisible(false);
        DefaultComboBoxModel<Point> m = new DefaultComboBoxModel<>();
        if (domaine() != null) {
            for (Point p : domaine().getPoints()) {
                m.addElement(p);
            }
            for (Piste p : domaine().getPistes()) {
                Puce c = new Puce(p.getId(), Theme.couleur(p.getNiveau()), true);
                c.setToolTipText(p.getNom());
                puces.put(p, c);
                grille.add(c);
            }
        }
        garage.setModel(m);
        if (domaine() != null && !domaine().getEntrees().isEmpty()) {
            garage.setSelectedItem(domaine().getEntrees().get(0));
        }
        grille.setMaximumSize(new Dimension(Integer.MAX_VALUE, grille.getPreferredSize().height));
        grille.revalidate();
    }

    // Sélectionne uniquement certaines pistes (démonstrations).
    // Entrée : ids = identifiants des pistes à garder
    // Sortie : rien
    public void pistesSeulement(String... ids) {
        List<String> l = java.util.Arrays.asList(ids);
        puces.forEach((p, c) -> c.setSelected(l.contains(p.getId())));
    }
}
