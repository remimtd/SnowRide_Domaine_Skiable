package snowride.app.ui;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.ListCellRenderer;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.function.Function;

// Liste déroulante stylée (coins arrondis, chevron, éléments aérés).
// Entrée : <T> = type des éléments
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Selecteur<T> extends JComboBox<T> {
    private static final long serialVersionUID = 1L;
    private transient Function<T, String> libelle = String::valueOf;
    private transient Function<T, String> detail;
    private transient Icone icone;

    // Crée un sélecteur vide.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Selecteur() {
        setUI(new UI());
        setFont(Theme.police(Theme.MOYEN, 13));
        setForeground(Theme.TEXTE);
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setMaximumRowCount(10);
        setRenderer(new Rendu());
    }

    // Définit le texte affiché pour chaque élément.
    // Entrée : libelle = fonction élément → texte principal
    // Entrée : detail = fonction élément → texte secondaire (peut être null)
    // Sortie : rien
    public void setLibelles(Function<T, String> libelle, Function<T, String> detail) {
        this.libelle = libelle;
        this.detail = detail;
        repaint();
    }

    // Ajoute une icône à gauche du champ.
    // Entrée : forme = forme de l'icône
    // Sortie : rien
    public void setIcone(Icone.Forme forme) {
        this.icone = new Icone(forme, 16, Theme.TEXTE_3);
    }

    // Renvoie l'élément sélectionné, typé.
    // Entrée : rien
    // Sortie : l'élément (peut être null)
    @SuppressWarnings("unchecked")
    public T getChoix() {
        return (T) getSelectedItem();
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Math.max(160, super.getPreferredSize().width + 20), 40);
    }

    // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
    // Entrée : rien
    // Sortie : la taille maximale
    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, 40);
    }

    // Rendu des éléments (champ et liste).
    private final class Rendu implements ListCellRenderer<T> {
        private final JLabel l = new JLabel();

        // Prépare l'affichage d'une ligne de la liste déroulante.
        // Entrée : list = la liste
        // Entrée : v = la valeur de la ligne
        // Entrée : index = le numéro de ligne (-1 = valeur affichée dans le champ)
        // Entrée : sel = true si la ligne est sélectionnée
        // Entrée : f = true si elle a le focus
        // Sortie : le composant qui affiche la ligne
        @Override
        public Component getListCellRendererComponent(JList<? extends T> list, T v, int index, boolean sel, boolean f) {
            String txt = v == null ? "" : libelle.apply(v);
            String d = v == null || detail == null ? null : detail.apply(v);
            l.setText(d == null ? txt : "<html>" + txt + " <font color='#94a3b8'>" + d + "</font></html>");
            l.setFont(Theme.police(Theme.MOYEN, 13));
            l.setForeground(Theme.TEXTE);
            boolean champ = index < 0;
            l.setOpaque(!champ);
            l.setBackground(sel ? Theme.PRIMAIRE_CLAIR : Theme.SURFACE);
            l.setIcon(champ ? icone : null);
            l.setIconTextGap(9);
            l.setBorder(BorderFactory.createEmptyBorder(champ ? 0 : 9, champ ? 2 : 12, champ ? 0 : 9, 12));
            return l;
        }
    }

    // Apparence : fond arrondi, chevron, popup bordé.
    private final class UI extends BasicComboBoxUI {
        // Crée la petite flèche à droite de la liste déroulante.
        // Entrée : rien
        // Sortie : le bouton flèche
        @Override
        protected JButton createArrowButton() {
            JButton b = new JButton() {
                private static final long serialVersionUID = 1L;

                // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
                // Entrée : g0 = l'outil de dessin fourni par Swing
                // Sortie : rien
                @Override
                protected void paintComponent(Graphics g0) {
                    Graphics2D g = (Graphics2D) g0.create();
                    Theme.lisser(g);
                    g.setColor(Theme.TEXTE_3);
                    g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    int cx = getWidth() / 2 - 2;
                    int cy = getHeight() / 2;
                    Path2D.Float p = new Path2D.Float();
                    p.moveTo(cx - 4, cy - 2);
                    p.lineTo(cx, cy + 2);
                    p.lineTo(cx + 4, cy - 2);
                    g.draw(p);
                    g.dispose();
                }
            };
            b.setBorder(BorderFactory.createEmptyBorder());
            b.setContentAreaFilled(false);
            b.setFocusPainted(false);
            b.setOpaque(false);
            b.setPreferredSize(new Dimension(32, 32));
            return b;
        }

        // Dessine le fond arrondi de la liste déroulante.
        // Entrée : g0 = l'outil de dessin
        // Entrée : c = la liste déroulante
        // Sortie : rien
        @Override
        public void paint(Graphics g0, JComponent c) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            RoundRectangle2D.Float f = new RoundRectangle2D.Float(0.5f, 0.5f, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
            g.setColor(c.isEnabled() ? Theme.SURFACE : Theme.SURFACE_2);
            g.fill(f);
            g.setColor(comboBox.isPopupVisible() || comboBox.hasFocus() ? Theme.alpha(Theme.PRIMAIRE, 170) : Theme.BORDURE_FORTE);
            g.draw(f);
            g.dispose();
            super.paint(g0, c);
        }

        // Fond de la valeur choisie : rien à faire, il est déjà dessiné dans paint().
        // Entrée : g = l'outil de dessin fourni par Swing
        // Entrée : b = la zone
        // Entrée : focus = true si la liste a le focus
        // Sortie : rien
        @Override
        public void paintCurrentValueBackground(Graphics g, Rectangle b, boolean focus) {
            // fond déjà dessiné
        }

        // Zone où s'affiche la valeur choisie (décalée de 10 px pour la marge).
        // Entrée : rien
        // Sortie : la zone
        @Override
        protected Rectangle rectangleForCurrentValue() {
            Rectangle r = super.rectangleForCurrentValue();
            return new Rectangle(r.x + 10, r.y, r.width - 10, r.height);
        }

        // Crée la liste qui s'ouvre quand on clique (avec une bordure).
        // Entrée : rien
        // Sortie : la liste ouvrante
        @Override
        protected ComboPopup createPopup() {
            BasicComboPopup p = new BasicComboPopup(comboBox) {
                private static final long serialVersionUID = 1L;

                // Règle la bordure et le fond de la liste ouvrante.
                // Entrée : rien
                // Sortie : rien
                @Override
                protected void configurePopup() {
                    super.configurePopup();
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createLineBorder(Theme.BORDURE_FORTE),
                            BorderFactory.createEmptyBorder(4, 0, 4, 0)));
                    setBackground(Color.WHITE);
                }
            };
            p.getList().setSelectionBackground(Theme.PRIMAIRE_CLAIR);
            return p;
        }
    }
}
