package snowride.app.pages;

import snowride.app.Confirmation;
import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.SnowRideApp;
import snowride.app.ui.Bouton;
import snowride.app.ui.Carte;
import snowride.app.ui.Defilement;
import snowride.app.ui.Icone;
import snowride.app.ui.Theme;
import snowride.app.ui.Toast;
import snowride.io.ChargeurDomaine;
import snowride.io.FormatFichierException;
import snowride.io.SauvegardeDomaine;
import snowride.modele.domaine.DomaineSkiable;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

// Page « Domaines » (UC5, administrateur) : importer un domaine depuis un fichier
// (avec validation et message précis en cas d'erreur), choisir le domaine actif,
// sauvegarder l'état courant. Un journal garde la trace des opérations.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageAdministration extends Page {
    private static final long serialVersionUID = 1L;
    private final JPanel domaines = new JPanel();
    private final JPanel journal = new JPanel();

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageAdministration(FenetreApp app) {
        super(app);
        setLayout(new BorderLayout(20, 0));
        domaines.setOpaque(false);
        domaines.setLayout(new BoxLayout(domaines, BoxLayout.Y_AXIS));
        journal.setOpaque(false);
        journal.setLayout(new BoxLayout(journal, BoxLayout.Y_AXIS));

        Bouton importer = new Bouton("Importer un domaine", Icone.Forme.DOSSIER, Bouton.Style.PRIMAIRE);
        Bouton sauver = new Bouton("Sauvegarder l'actif", Icone.Forme.SAUVEGARDE, Bouton.Style.SECONDAIRE);
        importer.addActionListener(e -> importer());
        sauver.addActionListener(e -> sauvegarder());
        JPanel entete = new JPanel(new BorderLayout());
        entete.setOpaque(false);
        JPanel t = colonne(3, Theme.titre("Domaines chargés"),
                Theme.label("Le domaine actif est partagé par les bornes", Theme.NORMAL, 12.5f, Theme.TEXTE_2));
        entete.add(t, BorderLayout.WEST);
        JPanel b = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        b.setOpaque(false);
        b.add(sauver);
        b.add(importer);
        entete.add(b, BorderLayout.EAST);
        Carte cDom = new Carte(new BorderLayout(0, 18), 20);
        cDom.add(entete, BorderLayout.NORTH);
        JPanel hautListe = new JPanel(new BorderLayout());
        hautListe.setOpaque(false);
        hautListe.add(domaines, BorderLayout.NORTH);
        cDom.add(Defilement.envelopper(hautListe, false), BorderLayout.CENTER);
        add(cDom, BorderLayout.CENTER);

        Carte cJournal = new Carte(new BorderLayout(0, 14), 20);
        cJournal.add(Theme.titre("Journal"), BorderLayout.NORTH);
        JPanel hautJournal = new JPanel(new BorderLayout());
        hautJournal.setOpaque(false);
        hautJournal.add(journal, BorderLayout.NORTH);
        cJournal.add(Defilement.envelopper(hautJournal, false), BorderLayout.CENTER);
        cJournal.setPreferredSize(new Dimension(420, 100));
        add(cJournal, BorderLayout.EAST);

        for (String l : SnowRideApp.journalDemarrage()) {
            tracer(l.startsWith("[ERREUR]") ? Toast.Type.ERREUR : Toast.Type.INFO, l.replace("[ERREUR] ", ""));
        }
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Domaines";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Importez, activez et sauvegardez les domaines skiables";
    }

    // Indique si la page s'affiche à côté de la carte.
    // Entrée : rien
    // Sortie : true si la carte est visible avec cette page
    @Override
    public boolean avecCarte() {
        return false;
    }

    // Appelée quand le domaine actif est remplacé.
    // Entrée : rien
    // Sortie : rien
    @Override
    public void domaineChange() {
        rafraichir();
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        rafraichir();
    }

    // Recalcule tous les indicateurs.
    // Entrée : rien
    // Sortie : rien
    private void rafraichir() {
        domaines.removeAll();
        for (DomaineSkiable d : app.getApplication().getDomaines()) {
            domaines.add(new LigneDomaine(d));
            domaines.add(espace(10));
        }
        domaines.revalidate();
        domaines.repaint();
    }

    // Ouvre un sélecteur de fichier et charge le domaine choisi (UC5). En cas d'erreur, on affiche le message du chargeur.
    // Entrée : rien
    // Sortie : rien
    private void importer() {
        JFileChooser fc = new JFileChooser(new File("donnees"));
        fc.setDialogTitle("Importer un domaine skiable");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String chemin = fc.getSelectedFile().getPath();
        try {
            DomaineSkiable d = new ChargeurDomaine(app.getApplication().getParametres()).charger(chemin);
            boolean premier = app.getApplication().getDomaineActif() == null;
            app.getApplication().ajouterDomaine(d);
            tracer(Toast.Type.SUCCES, "Domaine importé : " + d.resume());
            app.notifier("Domaine « " + d.getNom() + " » importé", Toast.Type.SUCCES);
            if (premier) {
                app.domaineChange();
            }
            rafraichir();
        } catch (FormatFichierException ex) {
            tracer(Toast.Type.ERREUR, "Import refusé — " + ex.getMessageComplet());
            Confirmation.informer(app, "Fichier refusé",
                    "Le domaine n'a pas été chargé (aucun chargement partiel).<br><br><b>Fichier :</b> " + ex.getFichier()
                            + (ex.getLigne() > 0 ? "<br><b>Ligne :</b> " + ex.getLigne() : "")
                            + "<br><b>Motif :</b> " + ex.getMessage(), true);
        }
    }

    // Rend un domaine actif : toutes les pages l'utilisent ensuite.
    // Entrée : d = le domaine à activer
    // Sortie : rien
    private void activer(DomaineSkiable d) {
        app.getApplication().changerDomaine(d);
        tracer(Toast.Type.INFO, "Domaine actif : " + d.getNom());
        app.domaineChange();
        app.notifier("« " + d.getNom() + " » est maintenant le domaine actif", Toast.Type.SUCCES);
        rafraichir();
    }

    // Sauvegarde le domaine actif dans un fichier, avec l'état actuel (pistes fermées comprises).
    // Entrée : rien
    // Sortie : rien
    private void sauvegarder() {
        DomaineSkiable d = domaine();
        if (d == null) {
            return;
        }
        JFileChooser fc = new JFileChooser(new File("donnees"));
        fc.setDialogTitle("Sauvegarder le domaine actif");
        if (d.getFichierSource() != null) {
            fc.setSelectedFile(new File(d.getFichierSource()));
        }
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            new SauvegardeDomaine().sauvegarder(d, fc.getSelectedFile().getPath());
            tracer(Toast.Type.SUCCES, "Sauvegardé : " + d.getNom() + " → " + fc.getSelectedFile().getName());
            app.notifier("Domaine sauvegardé", Toast.Type.SUCCES);
        } catch (FormatFichierException ex) {
            Confirmation.informer(app, "Sauvegarde impossible", ex.getMessageComplet(), true);
        }
    }

    // Ajoute une ligne au journal.
    // Entrée : type = type de message
    // Entrée : message = texte
    // Sortie : rien
    void tracer(Toast.Type type, String message) {
        String h = LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss"));
        Color c = type == Toast.Type.ERREUR ? Theme.DANGER : type == Toast.Type.SUCCES ? Theme.SUCCES : Theme.PRIMAIRE;
        JPanel l = new JPanel(new BorderLayout(10, 0));
        l.setOpaque(false);
        l.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
        JComponent pt = new JComponent() {
            private static final long serialVersionUID = 1L;

            // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
            // Entrée : g0 = l'outil de dessin fourni par Swing
            // Sortie : rien
            @Override
            protected void paintComponent(Graphics g0) {
                Graphics2D g = (Graphics2D) g0.create();
                Theme.lisser(g);
                g.setColor(c);
                g.fill(new Ellipse2D.Float(2, 5, 8, 8));
                g.dispose();
            }

            // Donne la taille idéale du composant (utilisée par le layout pour le placer).
            // Entrée : rien
            // Sortie : la taille idéale (largeur, hauteur)
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(12, 18);
            }
        };
        JPanel ptw = new JPanel(new BorderLayout());
        ptw.setOpaque(false);
        ptw.add(pt, BorderLayout.NORTH);
        l.add(ptw, BorderLayout.WEST);
        JLabel txt = Theme.label("<html><div style='width:300px'><font color='#94a3b8'>" + h + "</font>&nbsp; "
                + message + "</div></html>", Theme.NORMAL, 12, Theme.TEXTE_2);
        l.add(txt, BorderLayout.CENTER);
        l.setAlignmentX(LEFT_ALIGNMENT);
        journal.add(l, 0);
        journal.revalidate();
        journal.repaint();
    }

    // Ligne représentant un domaine chargé.
    private final class LigneDomaine extends JPanel {
        private static final long serialVersionUID = 1L;
        private final boolean actif;

        // Crée la ligne qui présente un domaine chargé (nom, résumé, boutons).
        // Entrée : d = le domaine présenté
        // Sortie : rien (constructeur : il crée l'objet)
        LigneDomaine(DomaineSkiable d) {
            super(new BorderLayout(16, 0));
            actif = d == domaine();
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(14, 16, 14, 16));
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
                    g.setColor(actif ? Theme.PRIMAIRE : Theme.FOND);
                    g.fill(new RoundRectangle2D.Float(0, 0, 44, 44, 12, 12));
                    new Icone(Icone.Forme.FLOCON, 22, actif ? Color.WHITE : Theme.TEXTE_2).paintIcon(this, g, 11, 11);
                    g.dispose();
                }

                // Donne la taille idéale du composant (utilisée par le layout pour le placer).
                // Entrée : rien
                // Sortie : la taille idéale (largeur, hauteur)
                @Override
                public Dimension getPreferredSize() {
                    return new Dimension(44, 44);
                }
            };
            add(tuile, BorderLayout.WEST);
            String r = d.resume().substring(d.getNom().length() + 3);
            JPanel txt = colonne(3, Theme.label(d.getNom(), Theme.DEMI, 14, Theme.TEXTE),
                    Theme.label(r, Theme.NORMAL, 12, Theme.TEXTE_2),
                    Theme.label(d.getFichierSource() == null ? "" : d.getFichierSource(), Theme.NORMAL, 11.5f, Theme.TEXTE_3));
            add(txt, BorderLayout.CENTER);
            JPanel droite = new JPanel(new java.awt.GridBagLayout());
            droite.setOpaque(false);
            if (actif) {
                JComponent badge = new JComponent() {
                    private static final long serialVersionUID = 1L;

                    // Dessine le composant (Swing appelle cette méthode tout seul quand il faut redessiner).
                    // Entrée : g0 = l'outil de dessin fourni par Swing
                    // Sortie : rien
                    @Override
                    protected void paintComponent(Graphics g0) {
                        Graphics2D g = (Graphics2D) g0.create();
                        Theme.lisser(g);
                        Theme.pastille(g, "● Domaine actif", 0, 14, Theme.SUCCES_CLAIR, Theme.SUCCES, Theme.police(Theme.DEMI, 12));
                        g.dispose();
                    }

                    // Donne la taille idéale du composant (utilisée par le layout pour le placer).
                    // Entrée : rien
                    // Sortie : la taille idéale (largeur, hauteur)
                    @Override
                    public Dimension getPreferredSize() {
                        return new Dimension(120, 28);
                    }
                };
                droite.add(badge);
            } else {
                Bouton b = new Bouton("Activer", null, Bouton.Style.SECONDAIRE, 34);
                b.addActionListener(e -> activer(d));
                droite.add(b);
            }
            add(droite, BorderLayout.EAST);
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
            RoundRectangle2D.Float f = new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, 12, 12);
            g.setColor(actif ? Theme.eclaircir(Theme.PRIMAIRE, 0.94) : Theme.SURFACE);
            g.fill(f);
            g.setColor(actif ? Theme.alpha(Theme.PRIMAIRE, 120) : Theme.BORDURE);
            g.draw(f);
            g.dispose();
            super.paintComponent(g0);
        }
    }
}
