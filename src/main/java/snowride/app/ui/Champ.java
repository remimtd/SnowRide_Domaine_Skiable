package snowride.app.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.border.AbstractBorder;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.geom.RoundRectangle2D;

// Champs de saisie stylés (texte et mot de passe) avec texte d'aide et icône facultative.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class Champ {

    // Constructeur privé : la classe ne contient que des méthodes statiques.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    private Champ() {
    }

    // Crée un champ texte.
    // Entrée : aide = texte affiché tant que le champ est vide
    // Entrée : forme = icône à gauche (peut être null)
    // Sortie : le champ
    public static JTextField texte(String aide, Icone.Forme forme) {
        JTextField f = new JTextField() {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g) {
                peindre(this, g, aide, forme, getText().isEmpty());
                super.paintComponent(g);
            }

            // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
            // Entrée : rien
            // Sortie : la taille maximale
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, 40);
            }
        };
        configurer(f, forme);
        return f;
    }

    // Crée un champ mot de passe.
    // Entrée : aide = texte d'aide
    // Sortie : le champ
    public static JPasswordField motDePasse(String aide) {
        JPasswordField f = new JPasswordField() {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g) {
                peindre(this, g, aide, Icone.Forme.CADENAS, getPassword().length == 0);
                super.paintComponent(g);
            }

            // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
            // Entrée : rien
            // Sortie : la taille maximale
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, 40);
            }
        };
        configurer(f, Icone.Forme.CADENAS);
        return f;
    }

    // Applique le style commun à un champ (police, bordure, taille).
    // Entrée : f = le champ
    // Entrée : forme = l'icône (peut être null)
    // Sortie : rien
    private static void configurer(JTextField f, Icone.Forme forme) {
        f.setOpaque(false);
        f.setFont(Theme.police(Theme.NORMAL, 13.5f));
        f.setForeground(Theme.TEXTE);
        f.setSelectionColor(Theme.PRIMAIRE_CLAIR);
        f.setBorder(new Bord(forme != null));
        f.setPreferredSize(new Dimension(220, 40));
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            // Appelée quand le champ reçoit le focus : on le redessine (bordure bleue).
            // Entrée : e = l'événement de focus
            // Sortie : rien
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                f.repaint();
            }

            // Appelée quand le champ perd le focus : on le redessine.
            // Entrée : e = l'événement de focus
            // Sortie : rien
            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                f.repaint();
            }
        });
    }

    // Dessine le fond arrondi du champ, son icône et le texte d'aide quand il est vide.
    // Entrée : c = le champ
    // Entrée : g0 = l'outil de dessin
    // Entrée : aide = le texte d'aide
    // Entrée : forme = l'icône (peut être null)
    // Entrée : vide = true si le champ est vide
    // Sortie : rien
    private static void peindre(JComponent c, Graphics g0, String aide, Icone.Forme forme, boolean vide) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        RoundRectangle2D.Float r = new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
        g.setColor(Theme.SURFACE);
        g.fill(r);
        if (c.hasFocus()) {
            g.setColor(Theme.alpha(Theme.PRIMAIRE, 40));
            g.setStroke(new java.awt.BasicStroke(3f));
            g.draw(r);
        }
        g.setStroke(new java.awt.BasicStroke(1f));
        g.setColor(c.hasFocus() ? Theme.PRIMAIRE : Theme.BORDURE_FORTE);
        g.draw(r);
        int x = 12;
        if (forme != null) {
            new Icone(forme, 16, Theme.TEXTE_3).paintIcon(c, g, 12, (c.getHeight() - 16) / 2);
            x = 38;
        }
        if (vide && aide != null) {
            g.setFont(Theme.police(Theme.NORMAL, 13.5f));
            g.setColor(Theme.TEXTE_3);
            g.drawString(aide, x, (c.getHeight() + g.getFontMetrics().getAscent() - g.getFontMetrics().getDescent()) / 2f);
        }
        g.dispose();
    }

    // Bordure vide qui réserve la place de l'icône.
    private static final class Bord extends AbstractBorder {
        private static final long serialVersionUID = 1L;
        private final boolean icone;

        // Crée la bordure (marge à gauche plus grande s'il y a une icône).
        // Entrée : icone = true s'il y a une icône
        // Sortie : rien (constructeur : il crée l'objet)
        Bord(boolean icone) {
            this.icone = icone;
        }

        // Donne les marges de la bordure.
        // Entrée : c = le composant concerné
        // Sortie : les marges (haut, gauche, bas, droite)
        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(0, icone ? 38 : 12, 0, 12);
        }

        // Donne les marges de la bordure.
        // Entrée : c = le composant concerné
        // Entrée : i = les marges à remplir
        // Sortie : les marges (haut, gauche, bas, droite)
        @Override
        public Insets getBorderInsets(Component c, Insets i) {
            Insets n = getBorderInsets(c);
            i.set(n.top, n.left, n.bottom, n.right);
            return i;
        }
    }

    // Crée un espace vide (utile dans les dispositions verticales).
    // Entrée : h = hauteur
    // Sortie : le composant
    public static JComponent espace(int h) {
        JComponent c = new JComponent() {
            private static final long serialVersionUID = 1L;
        };
        c.setBorder(BorderFactory.createEmptyBorder(h, 0, 0, 0));
        c.setPreferredSize(new Dimension(1, h));
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, h));
        c.setAlignmentX(0f);
        return c;
    }
}
