package snowride.app.pages;

import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Bouton;
import snowride.app.ui.Carte;
import snowride.app.ui.Compteur;
import snowride.app.ui.Icone;
import snowride.app.ui.Selecteur;
import snowride.app.ui.Stat;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.modele.algorithmes.AnalyseSaturation;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.IndicateurSaturation;

import javax.swing.DefaultComboBoxModel;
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
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Page « Saturation » (nouveau besoin client) : charge estimée de chaque remontée
// (centralité × fréquentation), flot maximal et coupe minimale (goulots), simulation
// d'une nouvelle capacité.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageSaturation extends Page {
    private static final long serialVersionUID = 1L;
    private final Stat stFlot = new Stat(Icone.Forme.ECLAIR, Theme.PRIMAIRE, "flot max / h");
    private final Stat stGoulot = new Stat(Icone.Forme.IMPACT, Theme.ALERTE, "goulot(s)");
    private final Stat stFreq = new Stat(Icone.Forme.UTILISATEUR, Theme.SUCCES, "skieurs / h");
    private final Histogramme histo = new Histogramme();
    private final JLabel legende = Theme.label(" ", Theme.NORMAL, 12, Theme.TEXTE_3);
    private final Selecteur<Remontee> remontee = new Selecteur<>();
    private final Compteur capacite = new Compteur(2000, 0, 10000, 100, "p/h");
    private final transient AnalyseSaturation analyse = new AnalyseSaturation();
    private transient List<IndicateurSaturation> indicateurs = new ArrayList<>();
    private transient List<Troncon> goulots = new ArrayList<>();

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageSaturation(FenetreApp app) {
        super(app);
        JPanel stats = new JPanel(new GridLayout(1, 3, 6, 0));
        stats.setOpaque(false);
        stats.add(stFlot);
        stats.add(stGoulot);
        stats.add(stFreq);
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        Carte synthese = new Carte();
        synthese.add(colonne(0, Theme.titre("Synthèse"), espace(4),
                Theme.label("Flot de l'entrée vers le point le plus haut", Theme.NORMAL, 12, Theme.TEXTE_3),
                espace(14), stats));

        Carte charge = new Carte();
        charge.add(colonne(0, Theme.titre("Charge des remontées"), espace(4),
                Theme.label("Demande estimée / capacité horaire", Theme.NORMAL, 12, Theme.TEXTE_3), espace(14), histo,
                espace(8), legende));

        remontee.setLibelles(r -> r.getNom(), r -> r.getId());
        remontee.setIcone(Icone.Forme.MONTEE);
        remontee.addActionListener(e -> {
            Remontee r = remontee.getChoix();
            if (r != null) {
                capacite.setValeur(r.getCapacite());
            }
        });
        Bouton simuler = new Bouton("Simuler", Icone.Forme.ECLAIR, Bouton.Style.PRIMAIRE);
        simuler.addActionListener(e -> simuler());
        Bouton reinit = new Bouton("Réinitialiser", null, Bouton.Style.SECONDAIRE);
        reinit.addActionListener(e -> calculer(false));
        JPanel actions = new JPanel(new GridLayout(1, 2, 10, 0));
        actions.setOpaque(false);
        actions.add(simuler);
        actions.add(reinit);
        actions.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        JPanel lc = new JPanel(new BorderLayout());
        lc.setOpaque(false);
        lc.add(Theme.label("Nouvelle capacité", Theme.MOYEN, 13, Theme.TEXTE), BorderLayout.WEST);
        lc.add(capacite, BorderLayout.EAST);
        lc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        Carte simulation = new Carte();
        simulation.add(colonne(0, Theme.titre("Simuler une amélioration"), espace(4),
                Theme.label("La capacité réelle n'est pas modifiée", Theme.NORMAL, 12, Theme.TEXTE_3), espace(14),
                champ("Remontée", remontee), espace(14), lc, espace(16), actions));
        add(colonne(16, synthese, charge, simulation), BorderLayout.NORTH);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Saturation des remontées";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Capacités, flot maximal et goulots d'étranglement";
    }

    // Lance le calcul.
    // Entrée : simulation = true pour afficher une notification
    // Sortie : rien
    private void calculer(boolean simulation) {
        if (domaine() == null) {
            return;
        }
        if (!simulation) {
            indicateurs = analyse.indicateurs(domaine());
        }
        double flot = analyse.getDernierFlotValeur();
        stFlot.setValeur(analyse.getDernierFlot() == null ? "—" : Double.isInfinite(flot) ? "∞" : String.valueOf(Math.round(flot)));
        goulots = new ArrayList<>();
        List<String> ids = new ArrayList<>();
        for (IndicateurSaturation i : indicateurs) {
            if (i.estGoulot() && i.getRemontee().estOuvert()) {
                goulots.add((Troncon) domaine().getElement(i.getRemontee().getId()));
                ids.add(i.getRemontee().getId());
            }
        }
        stGoulot.setValeur(ids.isEmpty() ? "Aucun" : String.join(", ", ids));
        stFreq.setValeur(String.valueOf(domaine().getParametres().getFrequentation()));
        legende.setText(simulation ? "Simulation : " + remontee.getChoix().getId() + " à " + capacite.getValeur()
                + " pers/h" : "Goulot = remontée de la coupe minimale ou chargée à plus de 100 %");
        histo.setDonnees(indicateurs);
        afficher();
    }

    // Simule une autre capacité pour la remontée choisie et recalcule les indicateurs.
    // Entrée : rien
    // Sortie : rien
    private void simuler() {
        Remontee r = remontee.getChoix();
        if (r == null) {
            return;
        }
        indicateurs = analyse.simulerCapacite(domaine(), r, capacite.getValeur());
        calculer(true);
        app.notifier("Simulation : " + r.getNom() + " à " + capacite.getValeur() + " pers/h", Toast.Type.INFO);
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        if (visible()) {
            carte().effacer();
            carte().setTrajet(goulots, false);
        }
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        DefaultComboBoxModel<Remontee> m = new DefaultComboBoxModel<>();
        if (domaine() != null) {
            for (Remontee r : domaine().getRemontees()) {
                m.addElement(r);
            }
        }
        remontee.setModel(m);
        if (m.getSize() > 0) {
            capacite.setValeur(m.getElementAt(0).getCapacite());
        }
        calculer(false);
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        calculer(false);
    }

    // Histogramme horizontal : une barre par remontée.
    private static final class Histogramme extends JComponent {
        private static final long serialVersionUID = 1L;
        private transient List<IndicateurSaturation> donnees = new ArrayList<>();

        // Crée l'histogramme vide (les données arrivent avec setDonnees).
        // Entrée : rien
        // Sortie : rien (constructeur : il crée l'objet)
        Histogramme() {
            setAlignmentX(LEFT_ALIGNMENT);
        }

        // Change les données de l'histogramme et le redessine.
        // Entrée : d = les indicateurs de chaque remontée
        // Sortie : rien
        void setDonnees(List<IndicateurSaturation> d) {
            donnees = new ArrayList<>(d);
            revalidate();
            repaint();
        }

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(360, Math.max(40, donnees.size() * 46));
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
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            int w = getWidth();
            double max = 1.2;
            for (IndicateurSaturation i : donnees) {
                if (!Double.isInfinite(i.getTauxSaturation())) {
                    max = Math.max(max, i.getTauxSaturation() * 1.1);
                }
            }
            int bx = 0;
            int bw = w - 56;
            for (int k = 0; k < donnees.size(); k++) {
                IndicateurSaturation i = donnees.get(k);
                Remontee r = i.getRemontee();
                int y = k * 46;
                g.setFont(Theme.police(Theme.DEMI, 12.5f));
                g.setColor(r.estOuvert() ? Theme.TEXTE : Theme.TEXTE_3);
                g.drawString(r.getNom(), bx, y + 14);
                g.setFont(Theme.police(Theme.NORMAL, 11));
                g.setColor(Theme.TEXTE_3);
                FontMetrics fm = g.getFontMetrics(Theme.police(Theme.DEMI, 12.5f));
                g.drawString(r.getId() + " · " + Math.round(i.getDebitDemande()) + " / " + i.getCapacite() + " p/h",
                        bx + fm.stringWidth(r.getNom()) + 8, y + 14);
                double taux = Double.isInfinite(i.getTauxSaturation()) ? max : i.getTauxSaturation();
                Color c = !r.estOuvert() ? Theme.FERME : i.estSaturee() ? Theme.DANGER
                        : i.estDansCoupeMinimale() ? Theme.ALERTE : Theme.SUCCES;
                g.setColor(Theme.FOND);
                g.fill(new RoundRectangle2D.Float(bx, y + 22, bw, 10, 10, 10));
                g.setColor(c);
                g.fill(new RoundRectangle2D.Float(bx, y + 22, (float) Math.max(6, bw * Math.min(1, taux / max)), 10, 10, 10));
                float x100 = (float) (bx + bw / max);
                g.setColor(Theme.alpha(Theme.DANGER, 120));
                g.setStroke(new java.awt.BasicStroke(1.2f, java.awt.BasicStroke.CAP_ROUND,
                        java.awt.BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 3f}, 0f));
                g.draw(new Line2D.Float(x100, y + 18, x100, y + 36));
                g.setStroke(new java.awt.BasicStroke(1f));
                String p = r.estOuvert() ? Math.round(taux * 100) + " %" : "fermée";
                g.setFont(Theme.police(Theme.GRAS, 12));
                fm = g.getFontMetrics();
                g.setColor(c.darker());
                g.drawString(p, w - fm.stringWidth(p), y + 32);
            }
            g.dispose();
        }
    }
}
