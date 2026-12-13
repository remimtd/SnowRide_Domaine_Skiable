package snowride.app.ui;

import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.Niveau;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.RoundRectangle2D;
import java.io.InputStream;

// Système de design de l'application SnowRide : palette de couleurs, typographie (police
// Inter intégrée au projet, licence OFL) et petites fonctions de dessin partagées.
// Toutes les couleurs et tailles sont centralisées ici pour garder une interface cohérente.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public final class Theme {

    // ------------------------------------------------------------------ couleurs
    // Fond de la barre latérale.
    public static final Color NUIT = new Color(15, 23, 42);
    // Fond d'un élément actif de la barre latérale.
    public static final Color NUIT_CLAIR = new Color(30, 41, 59);
    // Fond général de l'application.
    public static final Color FOND = new Color(241, 245, 249);
    // Fond des cartes.
    public static final Color SURFACE = Color.WHITE;
    // Fond légèrement teinté (zones secondaires).
    public static final Color SURFACE_2 = new Color(248, 250, 252);
    // Bordures.
    public static final Color BORDURE = new Color(226, 232, 240);
    // Bordure plus marquée (champs).
    public static final Color BORDURE_FORTE = new Color(203, 213, 225);
    // Texte principal.
    public static final Color TEXTE = new Color(15, 23, 42);
    // Texte secondaire.
    public static final Color TEXTE_2 = new Color(71, 85, 105);
    // Texte discret.
    public static final Color TEXTE_3 = new Color(148, 163, 184);
    // Couleur d'accent principale.
    public static final Color PRIMAIRE = new Color(37, 99, 235);
    // Accent au survol.
    public static final Color PRIMAIRE_FONCE = new Color(29, 78, 216);
    // Fond très clair de l'accent.
    public static final Color PRIMAIRE_CLAIR = new Color(219, 234, 254);
    // Accent de la barre latérale.
    public static final Color CIEL = new Color(56, 189, 248);
    // Succès / ouvert.
    public static final Color SUCCES = new Color(22, 163, 74);
    // Fond clair succès.
    public static final Color SUCCES_CLAIR = new Color(220, 252, 231);
    // Danger / fermé.
    public static final Color DANGER = new Color(220, 38, 38);
    // Fond clair danger.
    public static final Color DANGER_CLAIR = new Color(254, 226, 226);
    // Avertissement.
    public static final Color ALERTE = new Color(217, 119, 6);
    // Fond clair avertissement.
    public static final Color ALERTE_CLAIR = new Color(254, 243, 199);
    // Remontées mécaniques.
    public static final Color REMONTEE = new Color(234, 88, 12);
    // Éléments fermés.
    public static final Color FERME = new Color(148, 163, 184);

    // ---------------------------------------------------------------- typographie
    // Graisse normale.
    public static final int NORMAL = 400;
    // Graisse moyenne.
    public static final int MOYEN = 500;
    // Graisse demi-grasse.
    public static final int DEMI = 600;
    // Graisse grasse.
    public static final int GRAS = 700;

    private static Font regulier;
    private static Font moyen;
    private static Font demi;
    private static Font gras;

    // Rayon des coins arrondis des cartes.
    public static final int RAYON = 14;

    // Constructeur privé : la classe ne contient que des constantes et des méthodes statiques.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    private Theme() {
    }

    // Charge la police Inter depuis les ressources et configure les composants Swing
    // standards (infobulles, boîtes de dialogue...). À appeler une fois au démarrage.
    // Entrée : rien
    // Sortie : rien
    public static void installer() {
        regulier = charger("Inter-Regular.otf", Font.PLAIN);
        moyen = charger("Inter-Medium.otf", Font.PLAIN);
        demi = charger("Inter-SemiBold.otf", Font.BOLD);
        gras = charger("Inter-Bold.otf", Font.BOLD);
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception e) {
            // look and feel par défaut
        }
        FontUIResource base = new FontUIResource(police(NORMAL, 13));
        for (Object cle : UIManager.getLookAndFeelDefaults().keySet().toArray()) {
            if (cle != null && cle.toString().endsWith(".font")) {
                UIManager.put(cle, base);
            }
        }
        UIManager.put("ToolTip.background", new ColorUIResource(NUIT));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(7, 10, 7, 10));
        UIManager.put("ToolTip.font", new FontUIResource(police(MOYEN, 12)));
        UIManager.put("Panel.background", new ColorUIResource(FOND));
        UIManager.put("OptionPane.background", new ColorUIResource(SURFACE));
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(TEXTE));
        UIManager.put("Button.focus", new ColorUIResource(new Color(0, 0, 0, 0)));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(PRIMAIRE_CLAIR));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(TEXTE));
        UIManager.put("List.selectionBackground", new ColorUIResource(PRIMAIRE_CLAIR));
        UIManager.put("List.selectionForeground", new ColorUIResource(TEXTE));
        UIManager.put("TextField.caretForeground", new ColorUIResource(PRIMAIRE));
        UIManager.put("FileChooser.font", base);
    }

    // Charge une police depuis les ressources ; si ça rate, on prend une police du système.
    // Entrée : fichier = le nom du fichier de police
    // Entrée : styleSecours = le style de la police de secours (normal ou gras)
    // Sortie : la police chargée
    private static Font charger(String fichier, int styleSecours) {
        try (InputStream in = Theme.class.getResourceAsStream("/polices/" + fichier)) {
            if (in != null) {
                return Font.createFont(Font.TRUETYPE_FONT, in);
            }
        } catch (Exception e) {
            // police de secours ci-dessous
        }
        String os = System.getProperty("os.name", "").toLowerCase();
        String nom = os.contains("win") ? "Segoe UI" : os.contains("mac") ? "Helvetica Neue" : Font.SANS_SERIF;
        return new Font(nom, styleSecours, 13);
    }

    // Renvoie la police Inter à la graisse et à la taille demandées.
    // Entrée : poids = graisse (NORMAL(), MOYEN(), DEMI(), GRAS())
    // Entrée : taille = taille en points
    // Sortie : la police
    public static Font police(int poids, float taille) {
        if (regulier == null) {
            installerSansUI();
        }
        Font f = poids >= GRAS ? gras : poids >= DEMI ? demi : poids >= MOYEN ? moyen : regulier;
        return f.deriveFont(taille);
    }

    // Charge seulement les polices, sans toucher aux réglages Swing (utilisé pour les tests).
    // Entrée : rien
    // Sortie : rien
    private static void installerSansUI() {
        regulier = charger("Inter-Regular.otf", Font.PLAIN);
        moyen = charger("Inter-Medium.otf", Font.PLAIN);
        demi = charger("Inter-SemiBold.otf", Font.BOLD);
        gras = charger("Inter-Bold.otf", Font.BOLD);
    }

    // ------------------------------------------------------------------- outils

    // Active l'anticrénelage (formes et texte) sur un contexte graphique.
    // Entrée : g = contexte graphique
    // Sortie : rien
    public static void lisser(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
    }

    // Renvoie la couleur d'un niveau de piste.
    // Entrée : n = niveau
    // Sortie : la couleur
    public static Color couleur(Niveau n) {
        switch (n) {
            case VERTE:
                return new Color(22, 163, 74);
            case BLEUE:
                return new Color(37, 99, 235);
            case ROUGE:
                return new Color(220, 38, 38);
            case NOIRE:
            default:
                return new Color(30, 41, 59);
        }
    }

    // Renvoie la couleur d'un tronçon (niveau, remontée ou fermé).
    // Entrée : t = tronçon
    // Sortie : la couleur
    public static Color couleur(Troncon t) {
        if (!t.estOuvert()) {
            return FERME;
        }
        return t instanceof Piste ? couleur(((Piste) t).getNiveau()) : REMONTEE;
    }

    // Renvoie une couleur avec une transparence donnée.
    // Entrée : c = couleur
    // Entrée : alpha = opacité (0-255)
    // Sortie : la couleur transparente
    public static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), alpha);
    }

    // Mélange une couleur avec du blanc (teinte claire pour les fonds).
    // Entrée : c = couleur
    // Entrée : quantite = proportion de blanc (0 à 1)
    // Sortie : la couleur éclaircie
    public static Color eclaircir(Color c, double quantite) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * quantite),
                (int) (c.getGreen() + (255 - c.getGreen()) * quantite),
                (int) (c.getBlue() + (255 - c.getBlue()) * quantite));
    }

    // Dessine une pastille (badge arrondi) avec un texte centré.
    // Entrée : g = contexte graphique
    // Entrée : texte = le texte
    // Entrée : x = abscisse du coin gauche
    // Entrée : y = ordonnée du centre vertical
    // Entrée : fond = couleur de fond
    // Entrée : encre = couleur du texte
    // Entrée : f = police
    // Sortie : la largeur dessinée
    public static int pastille(Graphics2D g, String texte, float x, float y, Color fond, Color encre, Font f) {
        g.setFont(f);
        FontMetrics fm = g.getFontMetrics();
        int w = fm.stringWidth(texte) + 14;
        int h = fm.getAscent() + 8;
        g.setColor(fond);
        g.fill(new RoundRectangle2D.Float(x, y - h / 2f, w, h, h, h));
        g.setColor(encre);
        g.drawString(texte, x + 7, y + fm.getAscent() / 2f - 1);
        return w;
    }

    // Formate une durée : « 7 min 12 s ».
    // Entrée : secondes = durée en secondes
    // Sortie : la durée formatée
    public static String duree(double secondes) {
        long s = Math.round(secondes);
        if (s < 60) {
            return s + " s";
        }
        long h = s / 3600;
        long m = (s % 3600) / 60;
        long r = s % 60;
        if (h > 0) {
            return h + " h " + String.format("%02d", m) + " min";
        }
        return m + " min" + (r > 0 ? " " + r + " s" : "");
    }

    // Formate une distance : « 850 m » ou « 8,3 km ».
    // Entrée : metres = distance en mètres
    // Sortie : la distance formatée
    public static String distance(double metres) {
        if (metres < 1000) {
            return Math.round(metres) + " m";
        }
        return String.format("%.1f km", metres / 1000).replace('.', ',');
    }

    // Renvoie le nom lisible d'un type de remontée.
    // Entrée : t = type de remontée
    // Sortie : par exemple « Télésiège »
    public static String nom(snowride.modele.enums.TypeRemontee t) {
        switch (t) {
            case TELESKI:
                return "Téléski";
            case TELESIEGE:
                return "Télésiège";
            case TELECABINE:
                return "Télécabine";
            default:
                return "Téléphérique";
        }
    }

    // -------------------------------------------------------------- étiquettes

    // Crée une étiquette stylée.
    // Entrée : texte = le texte
    // Entrée : poids = graisse
    // Entrée : taille = la taille
    // Entrée : c = couleur
    // Sortie : l'étiquette
    public static JLabel label(String texte, int poids, float taille, Color c) {
        JLabel l = new JLabel(texte);
        l.setFont(police(poids, taille));
        l.setForeground(c);
        return l;
    }

    // Crée un titre de section.
    // Entrée : texte = le texte
    // Sortie : l'étiquette
    public static JLabel titre(String texte) {
        return label(texte, DEMI, 15, TEXTE);
    }

    // Crée une petite étiquette de champ en majuscules discrètes.
    // Entrée : texte = le texte
    // Sortie : l'étiquette
    public static JLabel rubrique(String texte) {
        return label(texte.toUpperCase(), DEMI, 10.5f, TEXTE_3);
    }
}
