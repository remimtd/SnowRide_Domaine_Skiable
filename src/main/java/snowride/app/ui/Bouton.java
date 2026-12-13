package snowride.app.ui;

import javax.swing.JButton;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

// Bouton dessiné sur mesure (coins arrondis, survol, icône facultative).
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class Bouton extends JButton {
    private static final long serialVersionUID = 1L;

    // Styles de bouton.
    public enum Style {
        // Action principale (fond bleu).
        PRIMAIRE,
        // Action secondaire (fond blanc, bordure).
        SECONDAIRE,
        // Bouton discret (sans fond).
        FANTOME,
        // Action dangereuse (rouge).
        DANGER,
        // Bouton clair sur fond sombre.
        SOMBRE
    }

    private final Style style;
    private final transient Icone icone;
    private final int hauteur;

    // Crée un bouton.
    // Entrée : texte = texte (peut être vide pour un bouton icône)
    // Entrée : forme = icône (peut être null)
    // Entrée : style = le style du bouton
    // Sortie : rien (constructeur : il crée l'objet)
    public Bouton(String texte, Icone.Forme forme, Style style) {
        this(texte, forme, style, 38);
    }

    // Crée un bouton d'une hauteur donnée.
    // Entrée : texte = le texte
    // Entrée : forme = icône (peut être null)
    // Entrée : style = le style du bouton
    // Entrée : hauteur = hauteur en pixels
    // Sortie : rien (constructeur : il crée l'objet)
    public Bouton(String texte, Icone.Forme forme, Style style, int hauteur) {
        super(texte);
        this.style = style;
        this.hauteur = hauteur;
        this.icone = forme == null ? null : new Icone(forme, hauteur >= 38 ? 17 : 15, Color.WHITE);
        setFont(Theme.police(Theme.DEMI, hauteur >= 38 ? 13.5f : 12.5f));
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
    // Entrée : rien
    // Sortie : la taille idéale (largeur, hauteur)
    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        String t = getText() == null ? "" : getText();
        int w = fm.stringWidth(t) + (t.isEmpty() ? 0 : 32) + (icone != null ? icone.getIconWidth() + (t.isEmpty() ? 0 : 8) : 0);
        if (t.isEmpty()) {
            w = hauteur;
        }
        return new Dimension(w, hauteur);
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
        boolean survol = getModel().isRollover() && isEnabled();
        boolean appui = getModel().isPressed();
        Color fond;
        Color encre;
        Color bord = null;
        switch (style) {
            case PRIMAIRE:
                fond = !isEnabled() ? Theme.BORDURE_FORTE : survol || appui ? Theme.PRIMAIRE_FONCE : Theme.PRIMAIRE;
                encre = Color.WHITE;
                break;
            case DANGER:
                fond = survol ? new Color(185, 28, 28) : Theme.DANGER;
                encre = Color.WHITE;
                break;
            case FANTOME:
                fond = survol ? Theme.alpha(Theme.NUIT, 12) : new Color(0, 0, 0, 0);
                encre = isEnabled() ? Theme.TEXTE_2 : Theme.TEXTE_3;
                break;
            case SOMBRE:
                fond = survol ? Theme.alpha(Color.WHITE, 40) : Theme.alpha(Color.WHITE, 22);
                encre = Color.WHITE;
                break;
            case SECONDAIRE:
            default:
                fond = survol ? Theme.SURFACE_2 : Theme.SURFACE;
                encre = isEnabled() ? Theme.TEXTE : Theme.TEXTE_3;
                bord = survol ? Theme.BORDURE_FORTE : Theme.BORDURE;
                break;
        }
        int w = getWidth();
        int h = getHeight();
        RoundRectangle2D.Float forme = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1, h - 1, 10, 10);
        if (style == Style.PRIMAIRE && isEnabled()) {
            g.setColor(Theme.alpha(Theme.PRIMAIRE, 40));
            g.fill(new RoundRectangle2D.Float(0.5f, 2f, w - 1, h - 1.5f, 10, 10));
        }
        g.setColor(fond);
        g.fill(forme);
        if (bord != null) {
            g.setColor(bord);
            g.draw(forme);
        }
        String t = getText() == null ? "" : getText();
        g.setFont(getFont());
        FontMetrics fm = g.getFontMetrics();
        int largeur = fm.stringWidth(t) + (icone != null ? icone.getIconWidth() + (t.isEmpty() ? 0 : 8) : 0);
        int x = (w - largeur) / 2;
        if (icone != null) {
            icone.setCouleur(encre);
            icone.paintIcon(this, g, x, (h - icone.getIconHeight()) / 2);
            x += icone.getIconWidth() + 8;
        }
        g.setColor(encre);
        g.drawString(t, x, (h + fm.getAscent() - fm.getDescent()) / 2f);
        g.dispose();
    }
}
