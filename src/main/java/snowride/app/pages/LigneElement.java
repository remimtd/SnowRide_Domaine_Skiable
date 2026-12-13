package snowride.app.pages;

import snowride.app.ui.Icone;
import snowride.app.ui.Theme;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Troncon;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;

// Ligne de liste représentant un élément du domaine : pastille colorée, nom, détails,
// et un composant à droite (interrupteur, coche...). Survol et sélection mis en évidence.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class LigneElement extends JPanel {
    private static final long serialVersionUID = 1L;
    private final transient ElementDomaine element;
    private final JLabel titre = new JLabel();
    private final JLabel detail = new JLabel();
    private boolean survol;
    private boolean selectionnee;

    // Crée la ligne.
    // Entrée : e = élément représenté
    // Entrée : droite = composant affiché à droite (peut être null)
    // Entrée : clic = action au clic sur la ligne (peut être null)
    // Sortie : rien (constructeur : il crée l'objet)
    public LigneElement(ElementDomaine e, JComponent droite, Runnable clic) {
        super(new BorderLayout(12, 0));
        this.element = e;
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
        setAlignmentX(LEFT_ALIGNMENT);
        JComponent tuile = new JComponent() {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g0 = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.lisser(g);
                Color c = couleur();
                g.setColor(Theme.eclaircir(c, element.estOuvert() ? 0.85 : 0.6));
                g.fill(new RoundRectangle2D.Float(0, 0, 34, 34, 10, 10));
                new Icone(forme(), 17, element.estOuvert() ? c : Theme.TEXTE_3).paintIcon(this, g, 8, 8);
                g.dispose();
            }

            // Donne la taille idéale du composant (utilisée par le layout pour le placer).
            // Entrée : rien
            // Sortie : la taille idéale (largeur, hauteur)
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(34, 34);
            }
        };
        add(tuile, BorderLayout.WEST);
        JPanel textes = new JPanel(new BorderLayout(0, 1));
        textes.setOpaque(false);
        titre.setFont(Theme.police(Theme.DEMI, 13));
        detail.setFont(Theme.police(Theme.NORMAL, 11.5f));
        detail.setForeground(Theme.TEXTE_3);
        textes.add(titre, BorderLayout.NORTH);
        textes.add(detail, BorderLayout.SOUTH);
        add(textes, BorderLayout.CENTER);
        if (droite != null) {
            JPanel d = new JPanel(new java.awt.GridBagLayout());
            d.setOpaque(false);
            d.add(droite);
            add(d, BorderLayout.EAST);
        }
        majTextes();
        if (clic != null) {
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }
        MouseAdapter m = new MouseAdapter() {
            // Appelée quand on clique avec la souris.
            // Entrée : ev = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mouseClicked(MouseEvent ev) {
                if (clic != null) {
                    clic.run();
                }
            }

            // Appelée quand la souris entre sur le composant (effet de survol).
            // Entrée : ev = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mouseEntered(MouseEvent ev) {
                survol = true;
                repaint();
            }

            // Appelée quand la souris sort du composant (on enlève le survol).
            // Entrée : ev = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mouseExited(MouseEvent ev) {
                survol = false;
                repaint();
            }
        };
        addMouseListener(m);
    }

    // Couleur de l'élément (couleur du niveau pour une piste, bleu pour une remontée, violet pour un service).
    // Entrée : rien
    // Sortie : la couleur
    private Color couleur() {
        if (element instanceof Piste) {
            return Theme.couleur(((Piste) element).getNiveau());
        }
        return element instanceof Remontee ? Theme.REMONTEE : new Color(124, 58, 237);
    }

    // Icône de l'élément (descente, montée ou repère).
    // Entrée : rien
    // Sortie : la forme de l'icône
    private Icone.Forme forme() {
        if (element instanceof Piste) {
            return Icone.Forme.DESCENTE;
        }
        return element instanceof Remontee ? Icone.Forme.MONTEE : Icone.Forme.REPERE;
    }

    // Met à jour les textes (après un changement d'état).
    // Entrée : rien
    // Sortie : rien
    public void majTextes() {
        titre.setText("<html>" + element.getNom() + " <font color='#94a3b8'>" + element.getId() + "</font></html>");
        titre.setForeground(element.estOuvert() ? Theme.TEXTE : Theme.TEXTE_3);
        String d;
        if (element instanceof Troncon) {
            Troncon t = (Troncon) element;
            String type = t instanceof Piste ? ((Piste) t).getNiveau().name().charAt(0)
                    + ((Piste) t).getNiveau().name().substring(1).toLowerCase() : Theme.nom(((Remontee) t).getType());
            d = type + " · " + t.getOrigine().getId() + " → " + t.getDestination().getId() + " · "
                    + Theme.distance(t.getLongueur()) + " · " + Theme.duree(t.getDuree());
        } else {
            Service s = (Service) element;
            d = s.getType().name().replace('_', ' ').toLowerCase() + " · " + s.getPoint().getNom();
        }
        detail.setText(element.estOuvert() ? d : d + " · fermé");
        repaint();
    }

    // Renvoie l'élément représenté.
    // Entrée : rien
    // Sortie : l'élément
    public ElementDomaine getElement() {
        return element;
    }

    // Met la ligne en évidence.
    // Entrée : s = true pour sélectionner
    // Sortie : rien
    public void setSelectionnee(boolean s) {
        selectionnee = s;
        repaint();
    }

    // Indique si la ligne est sélectionnée.
    // Entrée : rien
    // Sortie : true si sélectionnée
    public boolean estSelectionnee() {
        return selectionnee;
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
        if (survol || selectionnee) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.lisser(g);
            g.setColor(selectionnee ? Theme.PRIMAIRE_CLAIR : Theme.SURFACE_2);
            g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 10, 10));
            g.dispose();
        }
        super.paintComponent(g0);
    }
}
