package snowride.app;

import snowride.app.ui.Theme;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;

// Page de l'application (un écran accessible depuis la barre latérale).
// Chaque page reçoit les événements utiles (clic sur la carte, changement d'état du
// domaine...) de la FenetreApp, qui joue le rôle de contrôleur principal.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public abstract class Page extends JPanel {
    private static final long serialVersionUID = 1L;

    // Fenêtre principale.
    protected final transient FenetreApp app;

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    protected Page(FenetreApp app) {
        super(new BorderLayout());
        this.app = app;
        setOpaque(false);
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    public abstract String titre();

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    public abstract String sousTitre();

    // Indique si la page s'affiche à côté de la carte.
    // Entrée : rien
    // Sortie : true si la carte est visible avec cette page
    public boolean avecCarte() {
        return true;
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    public void afficher() {
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    public void domaineChange() {
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    public void etatChange() {
    }

    // Appelée quand l'utilisateur connecté change.
    // Entrée : rien
    // Sortie : rien
    public void utilisateurChange() {
    }

    // Appelée lors d'un clic sur un point de la carte.
    // Entrée : p = point cliqué
    // Sortie : rien
    public void pointClique(Point p) {
    }

    // Appelée lors d'un clic sur une piste ou une remontée de la carte.
    // Entrée : t = tronçon cliqué
    // Sortie : rien
    public void tronconClique(Troncon t) {
    }

    // Appelée quand l'usager change de borne.
    // Entrée : p = point de la borne (peut être null)
    // Sortie : rien
    public void borneChangee(Point p) {
    }

    // ------------------------------------------------------------- utilitaires

    // Renvoie le domaine actif.
    // Entrée : rien
    // Sortie : le domaine (peut être null)
    protected DomaineSkiable domaine() {
        return app.getDomaine();
    }

    // Renvoie la carte partagée.
    // Entrée : rien
    // Sortie : la carte
    protected CarteDomaine carte() {
        return app.getCarte();
    }

    // Indique si la page est celle affichée.
    // Entrée : rien
    // Sortie : true si la page est visible
    protected boolean visible() {
        return app.getPageCourante() == this;
    }

    // Crée une colonne verticale (les composants sont alignés à gauche).
    // Entrée : espacement = espace entre les composants
    // Entrée : elements = composants
    // Sortie : la colonne
    protected static JPanel colonne(int espacement, JComponent... elements) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < elements.length; i++) {
            elements[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(elements[i]);
            if (i < elements.length - 1) {
                p.add(Box.createRigidArea(new Dimension(0, espacement)));
            }
        }
        return p;
    }

    // Crée une ligne horizontale de composants.
    // Entrée : espacement = espace entre les composants
    // Entrée : elements = composants
    // Sortie : la ligne
    protected static JPanel ligne(int espacement, JComponent... elements) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, espacement, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setBorder(BorderFactory.createEmptyBorder(0, -espacement, 0, 0));
        for (JComponent e : elements) {
            p.add(e);
        }
        return p;
    }

    // Crée un espace vertical.
    // Entrée : h = hauteur en pixels
    // Sortie : l'espace
    protected static JPanel espace(int h) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(1, h));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        return p;
    }

    // Crée un trait de séparation horizontal.
    // Entrée : rien
    // Sortie : le séparateur
    protected static JPanel separateur() {
        JPanel p = new JPanel() {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(java.awt.Graphics g) {
                g.setColor(Theme.BORDURE);
                g.drawLine(0, 0, getWidth(), 0);
            }
        };
        p.setOpaque(false);
        p.setPreferredSize(new Dimension(1, 1));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        return p;
    }

    // Crée un bouton principal occupant toute la largeur.
    // Entrée : texte = le texte
    // Entrée : forme = icône
    // Sortie : le bouton
    protected static snowride.app.ui.Bouton grandBouton(String texte, snowride.app.ui.Icone.Forme forme) {
        return new snowride.app.ui.Bouton(texte, forme, snowride.app.ui.Bouton.Style.PRIMAIRE, 44) {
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
    }

    // Crée un champ de formulaire : petite rubrique au-dessus du composant.
    // Entrée : rubrique = libellé
    // Entrée : c = composant
    // Sortie : le bloc
    protected static JPanel champ(String rubrique, JComponent c) {
        JLabel l = Theme.rubrique(rubrique);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 0));
        JPanel p = colonne(0, l, c);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }
}
