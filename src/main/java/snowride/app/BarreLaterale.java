package snowride.app;

import snowride.app.ui.Icone;
import snowride.app.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

// Barre latérale de navigation (fond sombre, sections, élément actif mis en évidence).
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class BarreLaterale extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JPanel menu = new JPanel();
    private final transient List<Element> elements = new ArrayList<>();
    private final transient Consumer<Integer> navigation;
    private final JLabel pied = new JLabel();

    // Crée la barre.
    // Entrée : navigation = action appelée avec l'indice de la page choisie
    // Sortie : rien (constructeur : il crée l'objet)
    public BarreLaterale(Consumer<Integer> navigation) {
        super(new BorderLayout());
        this.navigation = navigation;
        setBackground(Theme.NUIT);
        setPreferredSize(new Dimension(240, 100));
        add(creerMarque(), BorderLayout.NORTH);
        menu.setOpaque(false);
        menu.setLayout(new BoxLayout(menu, BoxLayout.Y_AXIS));
        menu.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        add(menu, BorderLayout.CENTER);
        pied.setFont(Theme.police(Theme.NORMAL, 11));
        pied.setForeground(new Color(100, 116, 139));
        pied.setBorder(BorderFactory.createEmptyBorder(12, 22, 18, 12));
        add(pied, BorderLayout.SOUTH);
    }

    // Crée le logo SnowRide en haut de la barre (dessiné à la main avec un dégradé).
    // Entrée : rien
    // Sortie : le composant du logo
    private JComponent creerMarque() {
        JComponent m = new JComponent() {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g0 = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.lisser(g);
                g.setPaint(new GradientPaint(22, 24, Theme.CIEL, 58, 60, Theme.PRIMAIRE));
                g.fill(new RoundRectangle2D.Float(22, 24, 38, 38, 12, 12));
                new Icone(Icone.Forme.FLOCON, 24, Color.WHITE).paintIcon(this, g, 29, 31);
                g.setFont(Theme.police(Theme.GRAS, 18));
                g.setColor(Color.WHITE);
                g.drawString("SnowRide", 72, 41);
                g.setFont(Theme.police(Theme.NORMAL, 11.5f));
                g.setColor(new Color(148, 163, 184));
                g.drawString("Gestion du domaine skiable", 72, 58);
                g.setColor(new Color(255, 255, 255, 18));
                g.setStroke(new BasicStroke(1f));
                g.drawLine(20, 84, getWidth() - 20, 84);
                g.dispose();
            }
        };
        m.setPreferredSize(new Dimension(240, 92));
        return m;
    }

    // Ajoute un titre de section.
    // Entrée : titre = le titre
    // Sortie : rien
    public void ajouterSection(String titre) {
        JLabel l = new JLabel(titre.toUpperCase());
        l.setFont(Theme.police(Theme.DEMI, 10.5f));
        l.setForeground(new Color(100, 116, 139));
        l.setBorder(BorderFactory.createEmptyBorder(menu.getComponentCount() == 0 ? 6 : 20, 12, 8, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        menu.add(l);
    }

    // Ajoute un élément de navigation.
    // Entrée : libelle = libellé
    // Entrée : forme = icône
    // Entrée : page = indice de la page
    // Sortie : rien
    public void ajouter(String libelle, Icone.Forme forme, int page) {
        Element e = new Element(libelle, forme, page);
        elements.add(e);
        menu.add(e);
        menu.add(Box.createRigidArea(new Dimension(0, 2)));
    }

    // Met en évidence la page active.
    // Entrée : page = indice de la page
    // Sortie : rien
    public void setActif(int page) {
        for (Element e : elements) {
            e.actif = e.page == page;
            e.repaint();
        }
    }

    // Verrouille ou déverrouille une page (cadenas affiché).
    // Entrée : page = indice de la page
    // Entrée : verrouillee = true pour verrouiller
    // Sortie : rien
    public void setVerrouillee(int page, boolean verrouillee) {
        for (Element e : elements) {
            if (e.page == page) {
                e.verrou = verrouillee;
                e.repaint();
            }
        }
    }

    // Modifie le texte du pied de la barre.
    // Entrée : texte = texte (HTML possible)
    // Sortie : rien
    public void setPied(String texte) {
        pied.setText(texte);
    }

    // Élément cliquable de la barre.
    private final class Element extends JComponent {
        private static final long serialVersionUID = 1L;
        private final String libelle;
        private final transient Icone icone;
        private final int page;
        private boolean actif;
        private boolean verrou;
        private boolean survol;

        // Crée une entrée du menu de gauche.
        // Entrée : libelle = le texte affiché
        // Entrée : forme = l'icône
        // Entrée : page = le numéro de la page ouverte quand on clique
        // Sortie : rien (constructeur : il crée l'objet)
        Element(String libelle, Icone.Forme forme, int page) {
            this.libelle = libelle;
            this.icone = new Icone(forme, 18, Color.WHITE);
            this.page = page;
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                // Appelée quand on clique avec la souris.
                // Entrée : e = l'événement souris (position, bouton...)
                // Sortie : rien
                @Override
                public void mouseClicked(MouseEvent e) {
                    navigation.accept(page);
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
            return new Dimension(216, 40);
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
            if (actif || survol) {
                g.setColor(actif ? Theme.NUIT_CLAIR : new Color(255, 255, 255, 10));
                g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
            }
            if (actif) {
                g.setColor(Theme.CIEL);
                g.fill(new RoundRectangle2D.Float(0, 10, 3.5f, getHeight() - 20, 4, 4));
            }
            Color c = actif ? Color.WHITE : verrou ? new Color(100, 116, 139) : new Color(203, 213, 225);
            icone.setCouleur(actif ? Theme.CIEL : c);
            icone.paintIcon(this, g, 14, 11);
            g.setFont(Theme.police(actif ? Theme.DEMI : Theme.MOYEN, 13.5f));
            g.setColor(c);
            g.drawString(libelle, 44, 25);
            if (verrou) {
                new Icone(Icone.Forme.CADENAS, 14, new Color(100, 116, 139)).paintIcon(this, g, getWidth() - 26, 13);
            }
            g.dispose();
        }
    }
}
