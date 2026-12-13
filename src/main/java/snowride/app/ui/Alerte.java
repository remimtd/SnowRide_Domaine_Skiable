package snowride.app.ui;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

// Encadré de message (information, succès, avertissement, erreur) avec icône.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Alerte extends JPanel {
    private static final long serialVersionUID = 1L;
    private final JLabel texte = new JLabel();
    private final JLabel icone = new JLabel();
    private Color fond = Theme.PRIMAIRE_CLAIR;
    private Color bord = Theme.PRIMAIRE;

    // Crée un encadré vide (masqué).
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Alerte() {
        super(new BorderLayout(12, 0));
        setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder(12, 14, 12, 14));
        texte.setFont(Theme.police(Theme.NORMAL, 12.5f));
        texte.setForeground(Theme.TEXTE);
        icone.setVerticalAlignment(JLabel.TOP);
        add(icone, BorderLayout.WEST);
        add(texte, BorderLayout.CENTER);
        setVisible(false);
        setAlignmentX(LEFT_ALIGNMENT);
    }

    // Affiche un message.
    // Entrée : type = type de message
    // Entrée : titre = titre en gras
    // Entrée : html = texte (HTML simple)
    // Sortie : rien
    public void afficher(Toast.Type type, String titre, String html) {
        Icone.Forme f;
        switch (type) {
            case SUCCES:
                fond = Theme.SUCCES_CLAIR;
                bord = Theme.SUCCES;
                f = Icone.Forme.COCHE;
                break;
            case ALERTE:
                fond = Theme.ALERTE_CLAIR;
                bord = Theme.ALERTE;
                f = Icone.Forme.IMPACT;
                break;
            case ERREUR:
                fond = Theme.DANGER_CLAIR;
                bord = Theme.DANGER;
                f = Icone.Forme.IMPACT;
                break;
            default:
                fond = Theme.PRIMAIRE_CLAIR;
                bord = Theme.PRIMAIRE;
                f = Icone.Forme.ECLAIR;
        }
        icone.setIcon(new Icone(f, 18, bord));
        texte.setText("<html><div style='width:100%'><b>" + titre + "</b>" + (html == null || html.isEmpty() ? ""
                : "<br><span style='color:#475569'>" + html + "</span>") + "</div></html>");
        setVisible(true);
        revalidate();
        repaint();
    }

    // Masque l'encadré.
    // Entrée : rien
    // Sortie : rien
    public void masquer() {
        setVisible(false);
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
        Graphics2D g = (Graphics2D) g0.create();
        Theme.lisser(g);
        g.setColor(fond);
        g.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 12, 12));
        g.setColor(Theme.alpha(bord, 70));
        g.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 12, 12));
        g.dispose();
    }
}
