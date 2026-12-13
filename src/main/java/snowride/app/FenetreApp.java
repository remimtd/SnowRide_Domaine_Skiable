package snowride.app;

import snowride.app.pages.PageAccueil;
import snowride.app.pages.PageAdministration;
import snowride.app.pages.PageDamage;
import snowride.app.pages.PageDomaine;
import snowride.app.pages.PageEtats;
import snowride.app.pages.PageImpact;
import snowride.app.pages.PageItineraire;
import snowride.app.pages.PageParcours;
import snowride.app.pages.PageSaturation;
import snowride.app.ui.Bouton;
import snowride.app.ui.Defilement;
import snowride.app.ui.Icone;
import snowride.app.ui.Selecteur;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.controleur.Application;
import snowride.modele.domaine.Borne;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.utilisateurs.Administrateur;
import snowride.modele.utilisateurs.Gestionnaire;
import snowride.modele.utilisateurs.Personnel;
import snowride.modele.utilisateurs.Usager;
import snowride.modele.utilisateurs.Utilisateur;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Fenêtre principale de l'application SnowRide : barre latérale, barre du haut,
// page courante et carte du domaine.
// Elle joue le rôle de contrôleur de l'interface : navigation, droits d'accès,
// transmission des clics de la carte à la page visible et diffusion des changements
// d'état (une fermeture est vue immédiatement par toutes les pages, comme par toutes
// les bornes). Le modèle est utilisé sans aucune modification.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class FenetreApp extends JFrame {
    private static final long serialVersionUID = 1L;

    // Indice de la page tableau de bord.
    public static final int ACCUEIL = 0;
    // Indice de la page itinéraire.
    public static final int ITINERAIRE = 1;
    // Indice de la page parcours.
    public static final int PARCOURS = 2;
    // Indice de la page de consultation.
    public static final int DOMAINE = 3;
    // Indice de la page de gestion des états.
    public static final int ETATS = 4;
    // Indice de la page d'impact.
    public static final int IMPACT = 5;
    // Indice de la page de saturation.
    public static final int SATURATION = 6;
    // Indice de la page de damage.
    public static final int DAMAGE = 7;
    // Indice de la page d'administration.
    public static final int ADMIN = 8;

    private final transient Application application;
    private transient Utilisateur utilisateur = new Usager();
    private final CarteDomaine carte = new CarteDomaine();
    private final transient List<Page> pages = new ArrayList<>();
    private transient Page courante;
    private int indiceCourant = -1;

    private final BarreLaterale barre;
    private final JPanel contenu = new JPanel(new BorderLayout(20, 0));
    private final JLabel lblTitre = Theme.label(" ", Theme.GRAS, 21, Theme.TEXTE);
    private final JLabel lblSousTitre = Theme.label(" ", Theme.NORMAL, 13, Theme.TEXTE_2);
    private final Selecteur<Borne> selBorne = new Selecteur<>();
    private final JPanel zoneBorne = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
    private final PuceUtilisateur puceUtilisateur = new PuceUtilisateur();
    private final Bouton btnConnexion = new Bouton("Connexion", Icone.Forme.UTILISATEUR, Bouton.Style.SECONDAIRE);
    private final JScrollPane defilementPage;
    private final JPanel cadreCarte;

    // Construit la fenêtre.
    // Entrée : application = application (domaines chargés, comptes, paramètres)
    // Sortie : rien (constructeur : il crée l'objet)
    public FenetreApp(Application application) {
        super("SnowRide — Gestion du domaine skiable");
        this.application = application;
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        getContentPane().setBackground(Theme.FOND);
        setLayout(new BorderLayout());

        pages.add(new PageAccueil(this));
        pages.add(new PageItineraire(this));
        pages.add(new PageParcours(this));
        pages.add(new PageDomaine(this));
        pages.add(new PageEtats(this));
        pages.add(new PageImpact(this));
        pages.add(new PageSaturation(this));
        pages.add(new PageDamage(this));
        pages.add(new PageAdministration(this));

        barre = new BarreLaterale(this::naviguer);
        barre.ajouterSection("Explorer");
        barre.ajouter("Tableau de bord", Icone.Forme.ACCUEIL, ACCUEIL);
        barre.ajouter("Itinéraire", Icone.Forme.ITINERAIRE, ITINERAIRE);
        barre.ajouter("Parcours de glisse", Icone.Forme.BOUCLE, PARCOURS);
        barre.ajouter("Pistes & remontées", Icone.Forme.LISTE, DOMAINE);
        barre.ajouterSection("Gestion");
        barre.ajouter("États du domaine", Icone.Forme.ETATS, ETATS);
        barre.ajouter("Impact fermeture", Icone.Forme.IMPACT, IMPACT);
        barre.ajouter("Saturation", Icone.Forme.SATURATION, SATURATION);
        barre.ajouter("Damage des pistes", Icone.Forme.DAMAGE, DAMAGE);
        barre.ajouterSection("Administration");
        barre.ajouter("Domaines", Icone.Forme.ADMIN, ADMIN);
        add(barre, BorderLayout.WEST);

        JPanel principal = new JPanel(new BorderLayout());
        principal.setBackground(Theme.FOND);
        principal.add(creerEntete(), BorderLayout.NORTH);
        contenu.setOpaque(false);
        contenu.setBorder(BorderFactory.createEmptyBorder(20, 24, 22, 24));
        principal.add(contenu, BorderLayout.CENTER);
        add(principal, BorderLayout.CENTER);

        defilementPage = Defilement.envelopper(null, false);
        defilementPage.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        defilementPage.setPreferredSize(new Dimension(456, 600));
        cadreCarte = new CadreCarte(carte);

        carte.setActions(p -> {
            if (courante != null) {
                courante.pointClique(p);
            }
        }, t -> {
            if (courante != null) {
                courante.tronconClique(t);
            }
        });
        selBorne.setLibelles(b -> "Borne " + b.getId(), b -> b.getPoint().getNom());
        selBorne.setIcone(Icone.Forme.REPERE);
        selBorne.addActionListener(e -> {
            Point p = getPointBorne();
            for (Page pg : pages) {
                pg.borneChangee(p);
            }
        });
        btnConnexion.addActionListener(e -> basculerConnexion());

        domaineChange();
        majDroits();
        naviguer(ACCUEIL);
        setSize(1440, 880);
        setMinimumSize(new Dimension(1180, 720));
        setLocationRelativeTo(null);
    }

    // Crée la barre du haut de la fenêtre (titre de la page, choix de la borne, bouton de connexion).
    // Entrée : rien
    // Sortie : la barre du haut
    private JComponent creerEntete() {
        JPanel e = new JPanel(new BorderLayout()) {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                g.setColor(Theme.BORDURE);
                g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            }
        };
        e.setBackground(Theme.SURFACE);
        e.setBorder(BorderFactory.createEmptyBorder(16, 26, 16, 24));
        JPanel titres = new JPanel();
        titres.setOpaque(false);
        titres.setLayout(new BoxLayout(titres, BoxLayout.Y_AXIS));
        titres.add(lblTitre);
        titres.add(Box.createRigidArea(new Dimension(0, 3)));
        titres.add(lblSousTitre);
        e.add(titres, BorderLayout.WEST);

        JPanel droite = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 2));
        droite.setOpaque(false);
        zoneBorne.setOpaque(false);
        selBorne.setPreferredSize(new Dimension(230, 40));
        zoneBorne.add(selBorne);
        droite.add(zoneBorne);
        droite.add(puceUtilisateur);
        droite.add(btnConnexion);
        e.add(droite, BorderLayout.EAST);
        return e;
    }

    // ============================================================ navigation

    // Affiche une page (demande une connexion si la page est réservée au personnel).
    // Entrée : indice = indice de la page
    // Sortie : rien
    public void naviguer(int indice) {
        if (!autorise(indice)) {
            boolean admin = indice == ADMIN;
            Toast.afficher(this, "Accès réservé " + (admin ? "à l'administrateur" : "au gestionnaire")
                    + " : connectez-vous.", Toast.Type.INFO);
            Personnel p = new DialogueConnexion(this, application).demander();
            if (p == null) {
                return;
            }
            utilisateur = p;
            majDroits();
            if (!autorise(indice)) {
                Toast.afficher(this, "Le compte « " + p.getIdentifiant() + " » n'a pas accès à cette page.",
                        Toast.Type.ERREUR);
                return;
            }
            Toast.afficher(this, "Bienvenue " + p.getIdentifiant() + " — connecté en tant que "
                    + p.getRole().toLowerCase(), Toast.Type.SUCCES);
        }
        indiceCourant = indice;
        courante = pages.get(indice);
        barre.setActif(indice);
        lblTitre.setText(courante.titre());
        lblSousTitre.setText(courante.sousTitre());
        contenu.removeAll();
        carte.effacer();
        if (courante.avecCarte()) {
            JPanel enveloppe = new ColonneDefilante();
            enveloppe.setBorder(BorderFactory.createEmptyBorder(0, 0, 4, 14));
            enveloppe.add(courante, BorderLayout.NORTH);
            defilementPage.setViewportView(enveloppe);
            defilementPage.getVerticalScrollBar().setValue(0);
            contenu.add(defilementPage, BorderLayout.WEST);
            contenu.add(cadreCarte, BorderLayout.CENTER);
        } else {
            contenu.add(courante, BorderLayout.CENTER);
        }
        contenu.revalidate();
        contenu.repaint();
        courante.afficher();
    }

    // Dit si on a le droit d'emprunter un tronçon avec ces critères.
    // Entrée : indice = le tronçon à tester
    // Sortie : true s'il est ouvert et compatible avec les niveaux / types autorisés
    private boolean autorise(int indice) {
        if (indice >= ETATS && indice <= DAMAGE) {
            return utilisateur instanceof Gestionnaire;
        }
        return indice != ADMIN || utilisateur instanceof Administrateur;
    }

    // Bouton connexion : si quelqu'un est connecté on le déconnecte, sinon on ouvre la boîte de connexion.
    // Entrée : rien
    // Sortie : rien
    private void basculerConnexion() {
        if (utilisateur instanceof Personnel) {
            utilisateur = new Usager();
            majDroits();
            Toast.afficher(this, "Déconnecté — retour au mode borne usager.", Toast.Type.INFO);
            if (!autorise(indiceCourant)) {
                naviguer(ACCUEIL);
            }
            return;
        }
        Personnel p = new DialogueConnexion(this, application).demander();
        if (p != null) {
            utilisateur = p;
            majDroits();
            Toast.afficher(this, "Bienvenue " + p.getIdentifiant() + " — connecté en tant que "
                    + p.getRole().toLowerCase(), Toast.Type.SUCCES);
            naviguer(p instanceof Administrateur ? ADMIN : ETATS);
        }
    }

    // Verrouille ou déverrouille les pages du menu selon le rôle de l'utilisateur connecté.
    // Entrée : rien
    // Sortie : rien
    private void majDroits() {
        boolean gest = utilisateur instanceof Gestionnaire;
        boolean admin = utilisateur instanceof Administrateur;
        for (int i = ETATS; i <= DAMAGE; i++) {
            barre.setVerrouillee(i, !gest);
        }
        barre.setVerrouillee(ADMIN, !admin);
        boolean usager = !(utilisateur instanceof Personnel);
        zoneBorne.setVisible(usager && selBorne.getItemCount() > 0);
        puceUtilisateur.repaint();
        btnConnexion.setText(usager ? "Connexion" : "Déconnexion");
        btnConnexion.revalidate();
        for (Page p : pages) {
            p.utilisateurChange();
        }
    }

    // ===================================================== services aux pages

    // À appeler quand le domaine actif change.
    // Entrée : rien
    // Sortie : rien
    public void domaineChange() {
        DomaineSkiable d = getDomaine();
        DefaultComboBoxModel<Borne> m = new DefaultComboBoxModel<>();
        if (d != null) {
            for (Borne b : d.getBornes()) {
                m.addElement(b);
            }
        }
        selBorne.setModel(m);
        zoneBorne.setVisible(!(utilisateur instanceof Personnel) && m.getSize() > 0);
        carte.setDomaine(d);
        barre.setPied(d == null ? "Aucun domaine" : "<html><font color='#cbd5e1'><b>" + d.getNom()
                + "</b></font><br>" + d.getPoints().size() + " points · " + d.getPistes().size() + " pistes · "
                + d.getRemontees().size() + " remontées</html>");
        for (Page p : pages) {
            p.domaineChange();
        }
        if (courante != null) {
            carte.effacer();
            courante.afficher();
        }
    }

    // À appeler après une ouverture / fermeture : toutes les pages se mettent à jour.
    // Entrée : rien
    // Sortie : rien
    public void etatModifie() {
        for (Page p : pages) {
            p.etatChange();
        }
        carte.repaint();
    }

    // Affiche une notification.
    // Entrée : message = texte
    // Entrée : type = le type
    // Sortie : rien
    public void notifier(String message, Toast.Type type) {
        Toast.afficher(this, message, type);
    }

    // Renvoie le domaine actif.
    // Entrée : rien
    // Sortie : le domaine (peut être null)
    public DomaineSkiable getDomaine() {
        return application.getDomaineActif();
    }

    // Renvoie l'application (domaines, comptes, paramètres).
    // Entrée : rien
    // Sortie : l'application
    public Application getApplication() {
        return application;
    }

    // Renvoie la carte partagée par les pages.
    // Entrée : rien
    // Sortie : la carte
    public CarteDomaine getCarte() {
        return carte;
    }

    // Renvoie le cadre arrondi contenant la carte (pour l'intégrer dans une page pleine largeur).
    // Entrée : rien
    // Sortie : le cadre de la carte
    public JPanel getCadreCarte() {
        return cadreCarte;
    }

    // Renvoie la page affichée.
    // Entrée : rien
    // Sortie : la page courante
    public Page getPageCourante() {
        return courante;
    }

    // Renvoie une page par son indice.
    // Entrée : i = indice
    // Sortie : la page
    public Page getPage(int i) {
        return pages.get(i);
    }

    // Renvoie le point de la borne choisie.
    // Entrée : rien
    // Sortie : le point, ou null
    public Point getPointBorne() {
        Borne b = selBorne.getChoix();
        return b == null ? null : b.getPoint();
    }

    // Renvoie l'utilisateur connecté.
    // Entrée : rien
    // Sortie : l'utilisateur
    public Utilisateur getUtilisateur() {
        return utilisateur;
    }

    // Change l'utilisateur connecté (utilisé pour les démonstrations et les tests).
    // Entrée : u = nouvel utilisateur
    // Sortie : rien
    public void setUtilisateur(Utilisateur u) {
        this.utilisateur = u;
        majDroits();
    }

    // ======================================================== composants internes

    // Pastille utilisateur : avatar rond avec initiale, nom et rôle.
    private final class PuceUtilisateur extends JComponent {
        private static final long serialVersionUID = 1L;

        // Donne la taille idéale du composant (utilisée par le layout pour le placer).
        // Entrée : rien
        // Sortie : la taille idéale (largeur, hauteur)
        @Override
        public Dimension getPreferredSize() {
            return new Dimension(170, 40);
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            boolean pers = utilisateur instanceof Personnel;
            Color c = utilisateur instanceof Administrateur ? new Color(124, 58, 237)
                    : pers ? Theme.SUCCES : Theme.PRIMAIRE;
            g.setColor(Theme.eclaircir(c, 0.85));
            g.fill(new Ellipse2D.Float(0, 2, 36, 36));
            String ini = pers ? utilisateur.getNom().substring(0, 1).toUpperCase() : "";
            if (pers) {
                g.setFont(Theme.police(Theme.GRAS, 15));
                FontMetrics fm = g.getFontMetrics();
                g.setColor(c);
                g.drawString(ini, 18 - fm.stringWidth(ini) / 2f, 26);
            } else {
                new Icone(Icone.Forme.UTILISATEUR, 18, c).paintIcon(this, g, 9, 11);
            }
            g.setFont(Theme.police(Theme.DEMI, 13));
            g.setColor(Theme.TEXTE);
            g.drawString(pers ? utilisateur.getNom() : "Usager", 46, 18);
            g.setFont(Theme.police(Theme.NORMAL, 11.5f));
            g.setColor(Theme.TEXTE_3);
            String role = utilisateur instanceof Administrateur ? "Administrateur"
                    : utilisateur instanceof Gestionnaire ? "Gestionnaire" : "Borne interactive";
            g.drawString(role, 46, 34);
            g.dispose();
        }
    }

    // Colonne qui s'adapte à la largeur de la zone défilante (pas de débordement horizontal).
    private static final class ColonneDefilante extends JPanel implements javax.swing.Scrollable {
        private static final long serialVersionUID = 1L;

        // Crée la colonne de gauche des pages (elle défile verticalement mais pas horizontalement).
        // Entrée : rien
        // Sortie : rien (constructeur : il crée l'objet)
        ColonneDefilante() {
            super(new BorderLayout());
            setOpaque(false);
        }

        // Taille idéale de la zone visible quand le panneau défile.
        // Entrée : rien
        // Sortie : la taille idéale
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        // De combien on défile avec un petit cran (molette, flèches).
        // Entrée : r = la zone visible
        // Entrée : o = le sens du défilement
        // Entrée : d = la direction
        // Sortie : le nombre de pixels
        @Override
        public int getScrollableUnitIncrement(java.awt.Rectangle r, int o, int d) {
            return 18;
        }

        // De combien on défile d'un coup (page suivante).
        // Entrée : r = la zone visible
        // Entrée : o = le sens du défilement
        // Entrée : d = la direction
        // Sortie : le nombre de pixels
        @Override
        public int getScrollableBlockIncrement(java.awt.Rectangle r, int o, int d) {
            return 240;
        }

        // Dit si le panneau prend toute la largeur visible (pas de défilement horizontal).
        // Entrée : rien
        // Sortie : true pour suivre la largeur
        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        // Dit si le panneau prend toute la hauteur visible.
        // Entrée : rien
        // Sortie : false : on veut pouvoir défiler verticalement
        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    // Cadre arrondi contenant la carte (découpe des coins + ombre).
    private static final class CadreCarte extends JPanel {
        private static final long serialVersionUID = 1L;

        // Crée le cadre arrondi qui entoure la carte.
        // Entrée : carte = la carte à mettre dans le cadre
        // Sortie : rien (constructeur : il crée l'objet)
        CadreCarte(JComponent carte) {
            super(new BorderLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(1, 1, 3, 1));
            add(carte, BorderLayout.CENTER);
        }

        // Forme du cadre (rectangle aux coins arrondis).
        // Entrée : rien
        // Sortie : la forme du cadre
        private Shape forme() {
            return new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 4, 16, 16);
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            g.setColor(Theme.alpha(Theme.NUIT, 14));
            g.fill(new RoundRectangle2D.Float(1, 3, getWidth() - 2, getHeight() - 4, 16, 16));
            g.dispose();
        }

        // Dessine les composants enfants puis ajoute un dessin par-dessus.
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintChildren(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            g.clip(forme());
            super.paintChildren(g);
            g.dispose();
            Graphics2D b = (Graphics2D) g0.create();
            Theme.lisser(b);
            b.setColor(Theme.BORDURE);
            b.setStroke(new BasicStroke(1f));
            b.draw(forme());
            b.dispose();
        }
    }
}
