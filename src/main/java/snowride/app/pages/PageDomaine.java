package snowride.app.pages;

import snowride.app.FenetreApp;
import snowride.app.Page;
import snowride.app.ui.Carte;
import snowride.app.ui.Champ;
import snowride.app.ui.Defilement;
import snowride.app.ui.Icone;
import snowride.app.ui.Puce;
import snowride.app.ui.Segmente;
import snowride.app.ui.Tableau;
import snowride.app.ui.Theme;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.Niveau;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.AbstractTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// Page « Pistes & remontées » (UC6) : tableau complet du domaine avec recherche,
// filtre par catégorie, par niveau et par état.
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PageDomaine extends Page {
    private static final long serialVersionUID = 1L;

    private final JTextField recherche = Champ.texte("Rechercher une piste, une remontée…", Icone.Forme.RECHERCHE);
    private final Segmente categorie = new Segmente("Tout", "Pistes", "Remontées", "Services");
    private final Puce ouverts = new Puce("Ouverts", Theme.SUCCES, true);
    private final Puce fermes = new Puce("Fermés", Theme.DANGER, true);
    private final Map<Niveau, Puce> niveaux = new EnumMap<>(Niveau.class);
    private final Modele modele = new Modele();
    private final JTable table = new JTable(modele);
    private final JLabel compte = Theme.label(" ", Theme.MOYEN, 12.5f, Theme.TEXTE_3);

    // Crée la page.
    // Entrée : app = fenêtre principale
    // Sortie : rien (constructeur : il crée l'objet)
    public PageDomaine(FenetreApp app) {
        super(app);
        Carte c = new Carte(new BorderLayout(0, 16), 20);
        recherche.setPreferredSize(new Dimension(320, 40));
        categorie.setPreferredSize(new Dimension(380, 38));
        JPanel barre = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        barre.setOpaque(false);
        barre.add(recherche);
        barre.add(categorie);
        JPanel filtres = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        filtres.setOpaque(false);
        filtres.add(Theme.rubrique("État"));
        filtres.add(ouverts);
        filtres.add(fermes);
        JLabel rn = Theme.rubrique("Niveau");
        rn.setBorder(BorderFactory.createEmptyBorder(0, 16, 0, 0));
        filtres.add(rn);
        String[] noms = {"Verte", "Bleue", "Rouge", "Noire"};
        for (Niveau n : Niveau.values()) {
            Puce p = new Puce(noms[n.ordinal()], Theme.couleur(n), true);
            niveaux.put(n, p);
            filtres.add(p);
            p.addActionListener(e -> filtrer());
        }
        JPanel haut = new JPanel(new BorderLayout(0, 14));
        haut.setOpaque(false);
        haut.add(barre, BorderLayout.NORTH);
        JPanel l2 = new JPanel(new BorderLayout());
        l2.setOpaque(false);
        l2.add(filtres, BorderLayout.WEST);
        l2.add(compte, BorderLayout.EAST);
        haut.add(l2, BorderLayout.SOUTH);
        c.add(haut, BorderLayout.NORTH);

        Tableau.styliser(table);
        table.getColumnModel().getColumn(1).setCellRenderer(new Tableau.RenduCouleur(this::couleurType));
        table.getColumnModel().getColumn(6).setCellRenderer(new Tableau.RenduPastille());
        Tableau.largeurs(table, 200, 130, 260, 80, 90, 100, 100);
        c.add(Defilement.envelopper(table, true), BorderLayout.CENTER);
        add(c, BorderLayout.CENTER);

        recherche.getDocument().addDocumentListener(new DocumentListener() {
            // Appelée quand on tape du texte dans la recherche : on refiltre le tableau.
            // Entrée : e = l'événement de modification du texte
            // Sortie : rien
            @Override
            public void insertUpdate(DocumentEvent e) {
                filtrer();
            }

            // Appelée quand on efface du texte dans la recherche : on refiltre le tableau.
            // Entrée : e = l'événement de modification du texte
            // Sortie : rien
            @Override
            public void removeUpdate(DocumentEvent e) {
                filtrer();
            }

            // Appelée quand le style du texte change (obligatoire pour l'interface, on refiltre aussi).
            // Entrée : e = l'événement de modification
            // Sortie : rien
            @Override
            public void changedUpdate(DocumentEvent e) {
                filtrer();
            }
        });
        categorie.addActionListener(e -> filtrer());
        ouverts.addActionListener(e -> filtrer());
        fermes.addActionListener(e -> filtrer());
    }

    // Choisit la couleur de la colonne "type" selon le texte de la case.
    // Entrée : v = la valeur de la case
    // Sortie : la couleur à utiliser
    private Color couleurType(Object v) {
        String s = String.valueOf(v);
        for (Niveau n : Niveau.values()) {
            if (s.toUpperCase().startsWith("PISTE " + n.name())) {
                return Theme.couleur(n);
            }
        }
        return s.startsWith("Service") ? new Color(124, 58, 237) : Theme.REMONTEE;
    }

    // Renvoie le titre affiché dans la barre du haut.
    // Entrée : rien
    // Sortie : le titre
    @Override
    public String titre() {
        return "Pistes & remontées";
    }

    // Renvoie le sous-titre affiché sous le titre.
    // Entrée : rien
    // Sortie : le sous-titre
    @Override
    public String sousTitre() {
        return "Consultez l'état de toutes les infrastructures du domaine";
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
        filtrer();
    }

    // Appelée quand l'état du domaine change (ouverture / fermeture).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void etatChange() {
        filtrer();
    }

    // Appelée à chaque fois que la page devient visible (réafficher ses résultats sur la carte).
    // Entrée : rien
    // Sortie : rien
    @Override
    public void afficher() {
        filtrer();
    }

    // Applique la recherche et les filtres.
    // Entrée : rien
    // Sortie : rien
    void filtrer() {
        List<ElementDomaine> res = new ArrayList<>();
        if (domaine() != null) {
            String q = recherche.getText().trim().toLowerCase();
            int cat = categorie.getChoix();
            for (ElementDomaine e : domaine().getElements()) {
                if (cat == 1 && !(e instanceof Piste) || cat == 2 && !(e instanceof Remontee)
                        || cat == 3 && !(e instanceof Service)) {
                    continue;
                }
                if (e.estOuvert() && !ouverts.isSelected() || !e.estOuvert() && !fermes.isSelected()) {
                    continue;
                }
                if (e instanceof Piste && !niveaux.get(((Piste) e).getNiveau()).isSelected()) {
                    continue;
                }
                if (!q.isEmpty() && !(e.getNom().toLowerCase().contains(q) || e.getId().toLowerCase().contains(q))) {
                    continue;
                }
                res.add(e);
            }
        }
        modele.setElements(res);
        long ouv = res.stream().filter(ElementDomaine::estOuvert).count();
        compte.setText(res.isEmpty() ? "Aucun élément ne correspond aux filtres"
                : res.size() + " élément" + (res.size() > 1 ? "s" : "") + " · " + ouv + " ouvert" + (ouv > 1 ? "s" : ""));
    }

    // Modèle du tableau.
    private static final class Modele extends AbstractTableModel {
        private static final long serialVersionUID = 1L;
        private static final String[] COL = {"Élément", "Type", "Liaison", "Longueur", "Durée", "Capacité", "État"};
        private transient List<ElementDomaine> lignes = new ArrayList<>();

        // Change les éléments affichés dans le tableau et le rafraîchit.
        // Entrée : l = la nouvelle liste d'éléments
        // Sortie : rien
        void setElements(List<ElementDomaine> l) {
            lignes = l;
            fireTableDataChanged();
        }

        // Nombre de lignes du tableau.
        // Entrée : rien
        // Sortie : le nombre d'éléments affichés
        @Override
        public int getRowCount() {
            return lignes.size();
        }

        // Nombre de colonnes du tableau.
        // Entrée : rien
        // Sortie : le nombre de colonnes
        @Override
        public int getColumnCount() {
            return COL.length;
        }

        // Titre d'une colonne.
        // Entrée : c = le numéro de colonne
        // Sortie : le titre
        @Override
        public String getColumnName(int c) {
            return COL[c];
        }

        // Contenu d'une case du tableau.
        // Entrée : r = le numéro de ligne
        // Entrée : c = le numéro de colonne
        // Sortie : la valeur à afficher dans la case
        @Override
        public Object getValueAt(int r, int c) {
            ElementDomaine e = lignes.get(r);
            switch (c) {
                case 0:
                    return "<html>" + e.getNom() + " <font color='#94a3b8'>" + e.getId() + "</font></html>";
                case 1:
                    if (e instanceof Piste) {
                        String n = ((Piste) e).getNiveau().name().toLowerCase();
                        return "Piste " + n;
                    }
                    if (e instanceof Remontee) {
                        return Theme.nom(((Remontee) e).getType());
                    }
                    return "Service · " + ((Service) e).getType().name().replace('_', ' ').toLowerCase();
                case 2:
                    if (e instanceof Troncon) {
                        return ((Troncon) e).getOrigine().getNom() + " → " + ((Troncon) e).getDestination().getNom();
                    }
                    return ((Service) e).getPoint().getNom();
                case 3:
                    return e instanceof Troncon ? Theme.distance(((Troncon) e).getLongueur()) : "—";
                case 4:
                    return e instanceof Troncon ? Theme.duree(((Troncon) e).getDuree()) : "—";
                case 5:
                    return e instanceof Remontee ? ((Remontee) e).getCapacite() + " pers/h" : "—";
                default:
                    return e.getEtat().name();
            }
        }
    }
}
