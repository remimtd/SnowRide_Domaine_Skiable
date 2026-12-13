package snowride.app.pages;

import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Alerte;
import snowride.app.ui.Bouton;
import snowride.app.ui.Carte;
import snowride.app.ui.Icone;
import snowride.app.ui.Stat;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;
import snowride.modele.domaine.Zone;
import snowride.modele.resultats.ResultatAccessibilite;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// Page « Impact d'une fermeture » (UC4, gestionnaire) : sélection de plusieurs tronçons
// et simulation de leur fermeture (BFS depuis les entrées), sans modifier l'état réel.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageImpact extends Page {
    private static final long serialVersionUID = 1L;
    private final JPanel liste = new JPanel();
    private final transient Map<Troncon, LigneElement> lignes = new LinkedHashMap<>();
    private final transient Set<Troncon> choisis = new LinkedHashSet<>();
    private final Carte resultat = new Carte();
    private final Stat stInacc = new Stat(Icone.Forme.REPERE, Theme.DANGER, "inaccessibles");
    private final Stat stPieges = new Stat(Icone.Forme.IMPACT, Theme.ALERTE, "sans retour");
    private final Stat stInutil = new Stat(Icone.Forme.CROIX, Theme.TEXTE_2, "inutilisables");
    private final Alerte alerte = new Alerte();
    private final JLabel detail = Theme.label(" ", Theme.NORMAL, 12.5f, Theme.TEXTE_2);
    private final JLabel titreResultat = Theme.titre(" ");
    private final transient AnalyseAccessibilite accessibilite = new AnalyseAccessibilite();
    private transient ResultatAccessibilite dernier;

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageImpact(FenetreApp app) {
        super(app);
        liste.setOpaque(false);
        liste.setLayout(new BoxLayout(liste, BoxLayout.Y_AXIS));
        Carte selectionCarte = new Carte();
        JLabel aide = Theme.label("<html><div style='width:320px'>Cochez une ou plusieurs pistes ou remontées (ou cliquez-les sur la carte). "
                + "<b>L'état réel du domaine n'est pas modifié.</b></div></html>", Theme.NORMAL, 12, Theme.TEXTE_2);
        selectionCarte.add(colonne(0, Theme.titre("Fermetures à simuler"), espace(6), aide));
        Carte listeCarte = new Carte();
        listeCarte.add(colonne(0, Theme.rubrique("Pistes et remontées"), espace(6), liste));

        Bouton simuler = grandBouton("Simuler la fermeture", Icone.Forme.IMPACT);
        simuler.addActionListener(e -> simuler());
        Bouton actuel = new Bouton("Accessibilité actuelle", Icone.Forme.REPERE, Bouton.Style.SECONDAIRE);
        actuel.addActionListener(e -> actuel());
        Bouton vider = new Bouton("Réinitialiser", null, Bouton.Style.FANTOME);
        vider.addActionListener(e -> vider());
        JPanel autres = new JPanel(new GridLayout(1, 2, 10, 0));
        autres.setOpaque(false);
        autres.add(actuel);
        autres.add(vider);
        autres.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JPanel stats = new JPanel(new GridLayout(1, 3, 6, 0));
        stats.setOpaque(false);
        stats.add(stInacc);
        stats.add(stPieges);
        stats.add(stInutil);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        resultat.add(colonne(0, titreResultat, espace(14), stats, espace(14), alerte, espace(10), detail));
        resultat.setVisible(false);
        add(colonne(14, selectionCarte, simuler, autres, resultat, listeCarte), BorderLayout.NORTH);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Impact d'une fermeture";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Simulez des fermetures et mesurez les zones isolées";
    }

    // UC4 : simule la fermeture des tronçons cochés et affiche les points touchés (sans rien fermer pour de vrai).
    // Entrée : rien
    // Sortie : rien
    private void simuler() {
        if (choisis.isEmpty()) {
            app.notifier("Sélectionnez au moins une piste ou une remontée", Toast.Type.ALERTE);
            return;
        }
        dernier = accessibilite.simulerFermeture(domaine(), new ArrayList<>(choisis));
        List<String> ids = new ArrayList<>();
        for (Troncon t : choisis) {
            ids.add(t.getId());
        }
        titreResultat.setText("Simulation : " + String.join(", ", ids));
        afficherResultat();
    }

    // Affiche l'accessibilité actuelle du domaine (avec les vraies fermetures).
    // Entrée : rien
    // Sortie : rien
    private void actuel() {
        dernier = accessibilite.analyser(domaine());
        titreResultat.setText("Accessibilité actuelle");
        afficherResultat();
    }

    // Vide la frise.
    // Entrée : rien
    // Sortie : rien
    private void vider() {
        choisis.clear();
        lignes.values().forEach(l -> {
            l.setSelectionnee(false);
            l.repaint();
        });
        dernier = null;
        resultat.setVisible(false);
        afficher();
    }

    // Affiche le dernier résultat d'accessibilité (chiffres, alerte et points en couleur sur la carte).
    // Entrée : rien
    // Sortie : rien
    private void afficherResultat() {
        stInacc.setValeur(String.valueOf(dernier.getInaccessibles().size()));
        stPieges.setValeur(String.valueOf(dernier.getPieges().size()));
        stInutil.setValeur(String.valueOf(dernier.getInutilisables().size()));
        if (!dernier.aUnImpact()) {
            alerte.afficher(Toast.Type.SUCCES, "Aucun impact", "Tous les points restent accessibles depuis les entrées.");
            detail.setText(" ");
        } else {
            List<String> p = new ArrayList<>();
            for (Point x : dernier.getInaccessibles()) {
                p.add(x.getNom());
            }
            for (Point x : dernier.getPieges()) {
                p.add(x.getNom() + " (sans retour)");
            }
            alerte.afficher(Toast.Type.ERREUR, "Zone isolée", String.join(", ", p));
            List<String> z = new ArrayList<>();
            for (Zone zo : dernier.getZonesTouchees()) {
                z.add(zo.getNom());
            }
            List<String> u = new ArrayList<>();
            for (Troncon t : dernier.getInutilisables()) {
                u.add(t.getId());
            }
            detail.setText("<html>Zones touchées : <b>" + String.join(", ", z) + "</b>"
                    + (u.isEmpty() ? "" : "<br>Devenus inutilisables : " + String.join(", ", u)) + "</html>");
        }
        resultat.setVisible(true);
        revalidate();
        repaint();
        afficher();
    }

    // Ouvre ou ferme un élément (avec confirmation si la fermeture isole des points).
    // Entrée : t = élément
    // Sortie : rien
    private void basculer(Troncon t) {
        if (!choisis.remove(t)) {
            choisis.add(t);
        }
        LigneElement l = lignes.get(t);
        if (l != null) {
            l.setSelectionnee(choisis.contains(t));
            l.repaint();
        }
        if (visible()) {
            carte().setBarres(choisis);
        }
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
        carte().setBarres(choisis);
        if (dernier != null) {
            carte().marquer(dernier.getInaccessibles(), dernier.getPieges());
        }
    }

    // Appelée lors d'un clic sur une piste ou une remontée de la carte.
    // Entrée : t = tronçon cliqué
    // Sortie : rien
    @Override
    public void tronconClique(Troncon t) {
        basculer(t);
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        liste.removeAll();
        lignes.clear();
        choisis.clear();
        dernier = null;
        resultat.setVisible(false);
        if (domaine() == null) {
            return;
        }
        for (Troncon t : domaine().getTroncons()) {
            Coche c = new Coche(t);
            LigneElement l = new LigneElement(t, c, () -> basculer(t));
            lignes.put(t, l);
            liste.add(l);
        }
        liste.revalidate();
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        lignes.values().forEach(LigneElement::majTextes);
    }

    // Case à cocher dessinée, liée à la sélection.
    private final class Coche extends JComponent {
        private static final long serialVersionUID = 1L;
        private final transient Troncon troncon;

        // Crée une case à cocher pour un tronçon.
        // Entrée : t = le tronçon
        // Sortie : rien (constructeur : il crée l'objet)
        Coche(Troncon t) {
            this.troncon = t;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                // Appelée quand on clique avec la souris.
                // Entrée : e = l'événement souris (position, bouton...)
                // Sortie : rien
                @Override
                public void mouseClicked(MouseEvent e) {
                    basculer(troncon);
                }
            });
        }

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(22, 22);
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            boolean on = choisis.contains(troncon);
            RoundRectangle2D.Float f = new RoundRectangle2D.Float(1, 1, 20, 20, 7, 7);
            g.setColor(on ? Theme.DANGER : Color.WHITE);
            g.fill(f);
            g.setColor(on ? Theme.DANGER : Theme.BORDURE_FORTE);
            g.draw(f);
            if (on) {
                new Icone(Icone.Forme.COCHE, 16, Color.WHITE).paintIcon(this, g, 3, 3);
            }
            g.dispose();
        }
    }
}
