package snowride.app.ui;

import javax.swing.JComponent;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;

// Interrupteur on/off animé. Un clic prévient les écouteurs sans changer l'état :
// c'est le contrôleur qui décide (par exemple après une confirmation) et appelle
// setActif().
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Interrupteur extends JComponent {
    private static final long serialVersionUID = 1L;
    private boolean actif;
    private float position;
    private final transient List<ActionListener> ecouteurs = new ArrayList<>();
    private final Timer animation;
    private Color couleurActive = Theme.SUCCES;

    // Crée l'interrupteur.
    // Entrée : actif = état initial
    // Sortie : rien (constructeur : il crée l'objet)
    public Interrupteur(boolean actif) {
        this.actif = actif;
        this.position = actif ? 1 : 0;
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        animation = new Timer(15, e -> {
            float cible = this.actif ? 1 : 0;
            position += (cible - position) * 0.35f;
            if (Math.abs(cible - position) < 0.02f) {
                position = cible;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
        addMouseListener(new MouseAdapter() {
            // Appelée quand on clique avec la souris.
            // Entrée : e = l'événement souris (position, bouton...)
            // Sortie : rien
            @Override
            public void mouseClicked(MouseEvent e) {
                if (isEnabled()) {
                    for (ActionListener l : ecouteurs) {
                        l.actionPerformed(new ActionEvent(Interrupteur.this, ActionEvent.ACTION_PERFORMED, "bascule"));
                    }
                }
            }
        });
    }

    // Ajoute un écouteur de clic.
    // Entrée : l = écouteur
    // Sortie : rien
    public void addActionListener(ActionListener l) {
        ecouteurs.add(l);
    }

    // Renvoie l'état.
    // Entrée : rien
    // Sortie : true si l'interrupteur est sur « on »
    public boolean isActif() {
        return actif;
    }

    // Modifie l'état (avec animation).
    // Entrée : actif = nouvel état
    // Sortie : rien
    public void setActif(boolean actif) {
        this.actif = actif;
        if (isShowing()) {
            animation.start();
        } else {
            position = actif ? 1 : 0;
            repaint();
        }
    }

    // Modifie la couleur de l'état actif.
    // Entrée : c = couleur
    // Sortie : rien
    public void setCouleurActive(Color c) {
        this.couleurActive = c;
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        return new Dimension(42, 24);
    }

    // Donne la taille maximale du composant (pour qu'il ne s'étire pas trop).
    // Entrée : rien
    // Sortie : la taille maximale
    @Override
    public Dimension getMaximumSize() {
        return getPreferredSize();
    }

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        int w = 42;
        int h = 24;
        int y = (getHeight() - h) / 2;
        Color off = Theme.BORDURE_FORTE;
        Color fond = new Color(
                (int) (off.getRed() + (couleurActive.getRed() - off.getRed()) * position),
                (int) (off.getGreen() + (couleurActive.getGreen() - off.getGreen()) * position),
                (int) (off.getBlue() + (couleurActive.getBlue() - off.getBlue()) * position));
        g.setColor(isEnabled() ? fond : Theme.BORDURE);
        g.fill(new RoundRectangle2D.Float(0, y, w, h, h, h));
        float x = 3 + position * (w - h);
        g.setColor(Theme.alpha(Theme.NUIT, 40));
        g.fill(new Ellipse2D.Float(x, y + 4, h - 6, h - 6));
        g.setColor(Color.WHITE);
        g.fill(new Ellipse2D.Float(x, y + 3, h - 6, h - 6));
        g.dispose();
    }
}
