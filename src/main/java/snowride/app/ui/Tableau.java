package snowride.app.ui;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.RoundRectangle2D;

// Mise en forme des tableaux : en-tête discret, lignes aérées, survol, pastilles d'état.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class Tableau {

    // Constructeur privé : la classe ne contient que des méthodes statiques.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    private Tableau() {
    }

    // Applique le style SnowRide à un tableau.
    // Entrée : t = tableau
    // Sortie : rien
    public static void styliser(JTable t) {
        t.setRowHeight(46);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setSelectionBackground(Theme.PRIMAIRE_CLAIR);
        t.setSelectionForeground(Theme.TEXTE);
        t.setFont(Theme.police(Theme.NORMAL, 13));
        t.setForeground(Theme.TEXTE);
        t.setBackground(Theme.SURFACE);
        t.setFillsViewportHeight(true);
        t.setFocusable(false);
        t.setDefaultRenderer(Object.class, new RenduTexte());
        t.setDefaultRenderer(Integer.class, new RenduTexte());
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(10, 38));
        h.setDefaultRenderer(new RenduEntete());
        h.setBackground(Theme.SURFACE);
        h.setBorder(BorderFactory.createEmptyBorder());
        MouseAdapter survol = new MouseAdapter() {
            // Appelée quand la souris bouge sur le composant.
            // Entrée : e = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mouseMoved(MouseEvent e) {
                int r = t.rowAtPoint(e.getPoint());
                if (!Integer.valueOf(r).equals(t.getClientProperty("survol"))) {
                    t.putClientProperty("survol", r);
                    t.repaint();
                }
            }

            // Appelée quand la souris sort du composant (on enlève le survol).
            // Entrée : e = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mouseExited(MouseEvent e) {
                t.putClientProperty("survol", -1);
                t.repaint();
            }
        };
        t.addMouseMotionListener(survol);
        t.addMouseListener(survol);
    }

    // Fixe les largeurs préférées des colonnes.
    // Entrée : t = tableau
    // Entrée : largeurs = largeurs en pixels
    // Sortie : rien
    public static void largeurs(JTable t, int... largeurs) {
        for (int i = 0; i < largeurs.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(largeurs[i]);
        }
    }

    // Couleur de fond d'une ligne (bleu clair si sélectionnée, gris si survolée).
    // Entrée : t = le tableau
    // Entrée : ligne = le numéro de ligne
    // Entrée : sel = true si la ligne est sélectionnée
    // Sortie : la couleur de fond
    private static Color fondLigne(JTable t, int ligne, boolean sel) {
        if (sel) {
            return Theme.PRIMAIRE_CLAIR;
        }
        Object s = t.getClientProperty("survol");
        return s instanceof Integer && (Integer) s == ligne ? Theme.SURFACE_2 : Theme.SURFACE;
    }

    // Cellule texte avec marges et séparateur de ligne.
    public static class RenduTexte extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        // Crée le rendu.
        // Entrée : rien
        // Sortie : rien (constructeur : il crée l'objet)
        public RenduTexte() {
        }

        // Prépare l'affichage d'une case du tableau (couleurs, texte...).
        // Entrée : t = le tableau
        // Entrée : v = la valeur de la case
        // Entrée : sel = true si la ligne est sélectionnée
        // Entrée : f = true si la case a le focus
        // Entrée : l = le numéro de ligne
        // Entrée : c = le numéro de colonne
        // Sortie : le composant qui dessine la case
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int l, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, l, c);
            setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 10));
            setBackground(fondLigne(t, l, sel));
            setForeground(c == 0 ? Theme.TEXTE : Theme.TEXTE_2);
            setFont(Theme.police(c == 0 ? Theme.DEMI : Theme.NORMAL, 13));
            return this;
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(Theme.BORDURE);
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
        }
    }

    // En-tête : petites majuscules grises.
    private static final class RenduEntete extends DefaultTableCellRenderer {
        private static final long serialVersionUID = 1L;

        // Prépare l'affichage d'une case du tableau (couleurs, texte...).
        // Entrée : t = le tableau
        // Entrée : v = la valeur de la case
        // Entrée : sel = true si la ligne est sélectionnée
        // Entrée : f = true si la case a le focus
        // Entrée : l = le numéro de ligne
        // Entrée : c = le numéro de colonne
        // Sortie : le composant qui dessine la case
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int l, int c) {
            JLabel lab = (JLabel) super.getTableCellRendererComponent(t, v, false, false, l, c);
            lab.setText(String.valueOf(v).toUpperCase());
            lab.setFont(Theme.police(Theme.DEMI, 10.5f));
            lab.setForeground(Theme.TEXTE_3);
            lab.setBackground(Theme.SURFACE_2);
            lab.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 10));
            return lab;
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            g.setColor(Theme.BORDURE);
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
        }
    }

    // Cellule « pastille » : texte dans un badge coloré (état, diagnostic...).
    public static class RenduPastille extends JComponent implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private String texte = "";
        private Color fond = Theme.SURFACE;
        private Color teinte = Theme.TEXTE;
        private Color ligne = Theme.SURFACE;

        // Crée le rendu.
        // Entrée : rien
        // Sortie : rien (constructeur : il crée l'objet)
        public RenduPastille() {
        }

        // Choisit les couleurs selon la valeur (à redéfinir si besoin).
        // Entrée : v = valeur de la cellule
        // Sortie : {couleur de fond, couleur du texte}
        protected Color[] couleurs(Object v) {
            String s = String.valueOf(v);
            if (s.equals("OUVERT") || s.equals("OK")) {
                return new Color[]{Theme.SUCCES_CLAIR, Theme.SUCCES};
            }
            if (s.equals("FERME") || s.startsWith("SATUR") || s.startsWith("Fermée")) {
                return new Color[]{Theme.DANGER_CLAIR, Theme.DANGER};
            }
            if (s.startsWith("GOULOT")) {
                return new Color[]{Theme.ALERTE_CLAIR, Theme.ALERTE};
            }
            return new Color[]{Theme.FOND, Theme.TEXTE_2};
        }

        // Texte affiché (à redéfinir si besoin).
        // Entrée : v = valeur
        // Sortie : le texte
        protected String libelle(Object v) {
            String s = String.valueOf(v);
            return s.equals("OUVERT") ? "Ouvert" : s.equals("FERME") ? "Fermé" : s;
        }

        // Prépare l'affichage d'une case du tableau (couleurs, texte...).
        // Entrée : t = le tableau
        // Entrée : v = la valeur de la case
        // Entrée : sel = true si la ligne est sélectionnée
        // Entrée : f = true si la case a le focus
        // Entrée : l = le numéro de ligne
        // Entrée : c = le numéro de colonne
        // Sortie : le composant qui dessine la case
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int l, int c) {
            texte = libelle(v);
            Color[] cs = couleurs(v);
            fond = cs[0];
            teinte = cs[1];
            ligne = fondLigne(t, l, sel);
            return this;
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            g.setColor(ligne);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Theme.BORDURE);
            g.draw(new Line2D.Float(0, getHeight() - 1, getWidth(), getHeight() - 1));
            if (!texte.isEmpty()) {
                g.setFont(Theme.police(Theme.DEMI, 11.5f));
                int w = g.getFontMetrics().stringWidth(texte) + 26;
                float y = getHeight() / 2f;
                g.setColor(fond);
                g.fill(new RoundRectangle2D.Float(14, y - 11, w, 22, 22, 22));
                g.setColor(teinte);
                g.fill(new Ellipse2D.Float(22, y - 3, 6, 6));
                g.drawString(texte, 33, y + g.getFontMetrics().getAscent() / 2f - 1.5f);
            }
            g.dispose();
        }
    }

    // Cellule « niveau » : pastille ronde de couleur suivie du texte.
    public static class RenduCouleur extends JComponent implements TableCellRenderer {
        private static final long serialVersionUID = 1L;
        private String texte = "";
        private Color couleur;
        private Color ligne = Theme.SURFACE;
        private final java.util.function.Function<Object, Color> choixCouleur;

        // Crée le rendu.
        // Entrée : choixCouleur = fonction valeur → couleur de la pastille (null = aucune)
        // Sortie : rien (constructeur : il crée l'objet)
        public RenduCouleur(java.util.function.Function<Object, Color> choixCouleur) {
            this.choixCouleur = choixCouleur;
        }

        // Prépare l'affichage d'une case du tableau (couleurs, texte...).
        // Entrée : t = le tableau
        // Entrée : v = la valeur de la case
        // Entrée : sel = true si la ligne est sélectionnée
        // Entrée : f = true si la case a le focus
        // Entrée : l = le numéro de ligne
        // Entrée : c = le numéro de colonne
        // Sortie : le composant qui dessine la case
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int l, int c) {
            texte = v == null ? "" : String.valueOf(v);
            couleur = choixCouleur.apply(v);
            ligne = fondLigne(t, l, sel);
            return this;
        }

        // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
        // Entrée : g0 = l'outil de dessin fourni par Swing
        // Sortie : rien
        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            g.setColor(ligne);
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Theme.BORDURE);
            g.draw(new Line2D.Float(0, getHeight() - 1, getWidth(), getHeight() - 1));
            int x = 16;
            if (couleur != null) {
                g.setColor(couleur);
                g.fill(new RoundRectangle2D.Float(x, getHeight() / 2f - 5, 10, 10, 4, 4));
                x += 18;
            }
            g.setFont(Theme.police(Theme.MOYEN, 13));
            g.setColor(Theme.TEXTE_2);
            g.drawString(texte, x, getHeight() / 2f + g.getFontMetrics().getAscent() / 2f - 1.5f);
            g.dispose();
        }
    }
}
