package snowride.app.ui;

import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JRootPane;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Color;
import java.awt.Component;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

// Notification éphémère affichée en bas à droite de la fenêtre (disparaît seule).
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class Toast extends JComponent {
    private static final long serialVersionUID = 1L;

    // Type de notification.
    public enum Type {
        // Information.
        INFO,
        // Succès.
        SUCCES,
        // Avertissement.
        ALERTE,
        // Erreur.
        ERREUR
    }

    private final String message;
    private final Type type;
    private float opacite = 0f;

    // Crée la notification (privé : on passe par afficher()).
    // Entrée : message = le texte
    // Entrée : type = le type (succès, info, alerte, erreur)
    // Sortie : rien (constructeur : il crée l'objet)
    private Toast(String message, Type type) {
        this.message = message;
        this.type = type;
        setFont(Theme.police(Theme.MOYEN, 13));
    }

    // Affiche une notification.
    // Entrée : parent = composant de la fenêtre concernée
    // Entrée : message = texte
    // Entrée : type = le type
    // Sortie : rien
    public static void afficher(Component parent, String message, Type type) {
        JRootPane racine = SwingUtilities.getRootPane(parent);
        if (racine == null) {
            return;
        }
        JLayeredPane calques = racine.getLayeredPane();
        for (Component c : calques.getComponentsInLayer(JLayeredPane.POPUP_LAYER)) {
            if (c instanceof Toast) {
                calques.remove(c);
            }
        }
        Toast t = new Toast(message, type);
        FontMetrics fm = t.getFontMetrics(t.getFont());
        int w = Math.min(560, fm.stringWidth(message) + 70);
        int h = 50;
        t.setBounds(calques.getWidth() - w - 24, calques.getHeight() - h - 24, w, h);
        calques.add(t, JLayeredPane.POPUP_LAYER);
        calques.repaint();
        Timer apparition = new Timer(16, null);
        long debut = System.currentTimeMillis();
        apparition.addActionListener(e -> {
            long dt = System.currentTimeMillis() - debut;
            if (dt < 180) {
                t.opacite = dt / 180f;
            } else if (dt < 3200) {
                t.opacite = 1f;
            } else if (dt < 3500) {
                t.opacite = 1f - (dt - 3200) / 300f;
            } else {
                apparition.stop();
                calques.remove(t);
                calques.repaint();
                return;
            }
            t.repaint();
        });
        apparition.start();
    }

    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
    // Entrée : g0 = l'outil de dessin fourni par Swing
    // Sortie : rien
    @Override
    protected void paintComponent(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        g.setComposite(java.awt.AlphaComposite.getInstance(java.awt.AlphaComposite.SRC_OVER, Math.max(0, opacite)));
        int w = getWidth();
        int h = getHeight();
        g.setColor(Theme.alpha(Color.BLACK, 40));
        g.fill(new RoundRectangle2D.Float(2, 4, w - 4, h - 5, 12, 12));
        g.setColor(Theme.NUIT);
        g.fill(new RoundRectangle2D.Float(0, 0, w - 2, h - 4, 12, 12));
        Color c = type == Type.SUCCES ? new Color(74, 222, 128) : type == Type.ALERTE ? new Color(251, 191, 36)
                : type == Type.ERREUR ? new Color(248, 113, 113) : Theme.CIEL;
        g.setColor(c);
        g.fill(new Ellipse2D.Float(18, (h - 4) / 2f - 5, 10, 10));
        g.setColor(Color.WHITE);
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        String txt = message;
        while (fm.stringWidth(txt) > w - 60 && txt.length() > 4) {
            txt = txt.substring(0, txt.length() - 2);
        }
        if (!txt.equals(message)) {
            txt += "…";
        }
        g.drawString(txt, 40, (h - 4 + fm.getAscent() - fm.getDescent()) / 2f);
        g.dispose();
    }
}
