package snowride.app;

import snowride.app.ui.Bouton;
import snowride.app.ui.Icone;
import snowride.app.ui.Theme;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;

// Boîte de dialogue stylée : confirmation (deux boutons) ou simple message.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class Confirmation extends JDialog {
    private static final long serialVersionUID = 1L;
    private boolean accepte;

    // Crée la boîte de dialogue (privé : on passe par les méthodes statiques pour l'ouvrir).
    // Entrée : parent = la fenêtre au-dessus de laquelle s'ouvre la boîte
    // Entrée : titre = le titre
    // Entrée : html = le message (peut contenir du HTML simple)
    // Entrée : libelleOk = le texte du bouton de validation
    // Entrée : danger = true pour une action dangereuse (bouton rouge)
    // Entrée : annulable = true pour afficher le bouton Annuler
    // Sortie : rien (constructeur : il crée l'objet)
    private Confirmation(JFrame parent, String titre, String html, String libelleOk, boolean danger, boolean annulable) {
        super(parent, titre, true);
        setUndecorated(true);
        Color teinte = danger ? Theme.DANGER : Theme.PRIMAIRE;
        JPanel racine = new JPanel(new BorderLayout(18, 0)) {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g0 = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.lisser(g);
                g.setColor(Theme.SURFACE);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.eclaircir(teinte, 0.88));
                g.fill(new Ellipse2D.Float(26, 28, 46, 46));
                new Icone(danger ? Icone.Forme.IMPACT : Icone.Forme.ECLAIR, 22, teinte).paintIcon(this, g, 38, 40);
                g.setColor(Theme.BORDURE_FORTE);
                g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
            }
        };
        racine.setBorder(BorderFactory.createEmptyBorder(28, 92, 22, 28));
        JLabel t = Theme.label(titre, Theme.GRAS, 17, Theme.TEXTE);
        JLabel m = Theme.label("<html><div style='width:330px'>" + html + "</div></html>", Theme.NORMAL, 13, Theme.TEXTE_2);
        m.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        JPanel textes = new JPanel(new BorderLayout());
        textes.setOpaque(false);
        textes.add(t, BorderLayout.NORTH);
        textes.add(m, BorderLayout.CENTER);
        racine.add(textes, BorderLayout.CENTER);

        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);
        boutons.setBorder(BorderFactory.createEmptyBorder(22, 0, 0, 0));
        if (annulable) {
            Bouton annuler = new Bouton("Annuler", null, Bouton.Style.SECONDAIRE);
            annuler.addActionListener(e -> dispose());
            boutons.add(annuler);
        }
        Bouton ok = new Bouton(libelleOk, null, danger ? Bouton.Style.DANGER : Bouton.Style.PRIMAIRE);
        ok.addActionListener(e -> {
            accepte = true;
            dispose();
        });
        boutons.add(ok);
        racine.add(boutons, BorderLayout.SOUTH);
        setContentPane(racine);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack();
        setLocationRelativeTo(parent);
    }

    // Demande une confirmation.
    // Entrée : parent = fenêtre parente
    // Entrée : titre = le titre
    // Entrée : html = message (HTML)
    // Entrée : libelleOk = texte du bouton de confirmation
    // Entrée : danger = true pour un bouton rouge
    // Sortie : true si l'utilisateur confirme
    public static boolean demander(JFrame parent, String titre, String html, String libelleOk, boolean danger) {
        Confirmation c = new Confirmation(parent, titre, html, libelleOk, danger, true);
        c.setVisible(true);
        return c.accepte;
    }

    // Affiche un message avec un seul bouton.
    // Entrée : parent = fenêtre parente
    // Entrée : titre = le titre
    // Entrée : html = message (HTML)
    // Entrée : erreur = true pour un message d'erreur
    // Sortie : rien
    public static void informer(JFrame parent, String titre, String html, boolean erreur) {
        new Confirmation(parent, titre, html, "Compris", erreur, false).setVisible(true);
    }
}
