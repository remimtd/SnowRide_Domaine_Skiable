package snowride.app;

import snowride.app.ui.Bouton;
import snowride.app.ui.Champ;
import snowride.app.ui.Icone;
import snowride.app.ui.Theme;
import snowride.controleur.Application;
import snowride.modele.utilisateurs.Personnel;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

// Fenêtre de connexion du personnel (gestionnaire ou administrateur).
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class DialogueConnexion extends JDialog {
    private static final long serialVersionUID = 1L;
    private final JTextField identifiant = Champ.texte("Identifiant", Icone.Forme.UTILISATEUR);
    private final JPasswordField motDePasse = Champ.motDePasse("Mot de passe");
    private final JLabel erreur = new JLabel(" ");
    private final transient Application application;
    private transient Personnel resultat;

    // Crée la fenêtre.
    // Entrée : parent = fenêtre parente
    // Entrée : application = application (vérification des comptes)
    // Sortie : rien (constructeur : il crée l'objet)
    public DialogueConnexion(JFrame parent, Application application) {
        super(parent, "Connexion", true);
        this.application = application;
        setUndecorated(true);
        JPanel racine = new JPanel(new BorderLayout()) {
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
                g.setPaint(new GradientPaint(0, 0, Theme.NUIT, getWidth(), 120, new Color(30, 58, 138)));
                g.fillRect(0, 0, getWidth(), 118);
                g.setPaint(new GradientPaint(32, 30, Theme.CIEL, 76, 74, Theme.PRIMAIRE));
                g.fill(new RoundRectangle2D.Float(32, 30, 46, 46, 14, 14));
                new Icone(Icone.Forme.CADENAS, 24, Color.WHITE).paintIcon(this, g, 43, 41);
                g.setFont(Theme.police(Theme.GRAS, 19));
                g.setColor(Color.WHITE);
                g.drawString("Espace personnel", 94, 52);
                g.setFont(Theme.police(Theme.NORMAL, 12.5f));
                g.setColor(new Color(191, 219, 254));
                g.drawString("Connectez-vous pour gérer le domaine", 94, 72);
                g.setColor(Theme.BORDURE_FORTE);
                g.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
                g.dispose();
            }
        };
        racine.setBorder(BorderFactory.createEmptyBorder(140, 32, 26, 32));

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.add(bloc("IDENTIFIANT", identifiant));
        form.add(Box.createRigidArea(new Dimension(0, 14)));
        form.add(bloc("MOT DE PASSE", motDePasse));
        form.add(Box.createRigidArea(new Dimension(0, 10)));
        erreur.setFont(Theme.police(Theme.MOYEN, 12.5f));
        erreur.setForeground(Theme.DANGER);
        erreur.setAlignmentX(LEFT_ALIGNMENT);
        form.add(erreur);
        form.add(Box.createRigidArea(new Dimension(0, 6)));
        JLabel aide = Theme.label("<html>Comptes de démonstration : <b>gestion</b> / gest123 · <b>admin</b> / admin123</html>",
                Theme.NORMAL, 11.5f, Theme.TEXTE_3);
        aide.setAlignmentX(LEFT_ALIGNMENT);
        form.add(aide);
        racine.add(form, BorderLayout.CENTER);

        Bouton annuler = new Bouton("Annuler", null, Bouton.Style.SECONDAIRE);
        Bouton valider = new Bouton("Se connecter", Icone.Forme.UTILISATEUR, Bouton.Style.PRIMAIRE);
        annuler.addActionListener(e -> dispose());
        valider.addActionListener(e -> valider());
        JPanel boutons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        boutons.setOpaque(false);
        boutons.setBorder(BorderFactory.createEmptyBorder(22, 0, 0, 0));
        boutons.add(annuler);
        boutons.add(valider);
        racine.add(boutons, BorderLayout.SOUTH);

        setContentPane(racine);
        getRootPane().setDefaultButton(valider);
        getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setSize(440, 430);
        setLocationRelativeTo(parent);
    }

    // Regroupe un petit titre et un champ l'un sous l'autre.
    // Entrée : titre = le titre
    // Entrée : c = le champ à mettre sous le titre
    // Sortie : le panneau qui contient les deux
    private JPanel bloc(String titre, JComponent c) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel l = Theme.rubrique(titre);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 6, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        c.setAlignmentX(LEFT_ALIGNMENT);
        p.add(l);
        p.add(c);
        p.setAlignmentX(LEFT_ALIGNMENT);
        return p;
    }

    // Vérifie l'identifiant et le mot de passe ; ferme la boîte si c'est bon, sinon affiche une erreur.
    // Entrée : rien
    // Sortie : rien
    private void valider() {
        Personnel p = application.connecter(identifiant.getText().trim(), new String(motDePasse.getPassword()));
        if (p == null) {
            erreur.setText("Identifiant ou mot de passe incorrect.");
            motDePasse.setText("");
            motDePasse.requestFocusInWindow();
            return;
        }
        resultat = p;
        dispose();
    }

    // Affiche la fenêtre et attend la connexion.
    // Entrée : rien
    // Sortie : le compte connecté, ou null si l'utilisateur a annulé
    public Personnel demander() {
        setVisible(true);
        return resultat;
    }
}
