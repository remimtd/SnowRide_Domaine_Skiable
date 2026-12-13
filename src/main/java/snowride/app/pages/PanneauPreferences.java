package snowride.app.pages;

import snowride.app.ui.Carte;
import snowride.app.ui.Puce;
import snowride.app.ui.Segmente;
import snowride.app.ui.Theme;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Niveau;
import snowride.modele.enums.TypeRemontee;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

// Carte « Préférences » réutilisée par les recherches : critère à optimiser (sélecteur
// segmenté), niveaux de piste et types de remontée autorisés (puces).
// Source : interface générée avec l'aide de l'IA Claude (Anthropic), à partir de la documentation Java Swing (Oracle)
public class PanneauPreferences extends Carte {
    private static final long serialVersionUID = 1L;
    private final Segmente optimiser = new Segmente("Plus rapide", "Plus court", "Min. remontées");
    private final Map<Niveau, Puce> niveaux = new EnumMap<>(Niveau.class);
    private final Map<TypeRemontee, Puce> types = new EnumMap<>(TypeRemontee.class);

    // Crée le panneau.
    // Entrée : avecOptimisation = true pour afficher le choix du critère à optimiser
    // Sortie : rien (constructeur : il crée l'objet)
    public PanneauPreferences(boolean avecOptimisation) {
        super();
        add(Theme.titre("Préférences"));
        add(Box.createRigidArea(new Dimension(0, 14)));
        if (avecOptimisation) {
            add(rubrique("Optimiser"));
            add(optimiser);
            add(Box.createRigidArea(new Dimension(0, 16)));
        }
        add(rubrique("Niveaux de piste"));
        JPanel ln = grille(1, 4);
        String[] nn = {"Verte", "Bleue", "Rouge", "Noire"};
        for (Niveau n : Niveau.values()) {
            Puce p = new Puce(nn[n.ordinal()], Theme.couleur(n), true);
            niveaux.put(n, p);
            ln.add(p);
        }
        add(ln);
        add(Box.createRigidArea(new Dimension(0, 16)));
        add(rubrique("Remontées mécaniques"));
        JPanel lr = grille(2, 2);
        String[] nr = {"Téléski", "Télésiège", "Télécabine", "Téléphérique"};
        for (TypeRemontee t : TypeRemontee.values()) {
            Puce p = new Puce(nr[t.ordinal()], Theme.REMONTEE, true);
            types.put(t, p);
            lr.add(p);
        }
        add(lr);
    }

    // Crée une petite étiquette de champ en majuscules discrètes.
    // Entrée : t = texte
    // Sortie : l'étiquette
    private static JLabel rubrique(String t) {
        JLabel l = Theme.rubrique(t);
        l.setBorder(BorderFactory.createEmptyBorder(0, 2, 8, 0));
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }

    // Crée une grille pour ranger des cases à cocher.
    // Entrée : l = le nombre de lignes
    // Entrée : c = le nombre de colonnes
    // Sortie : le panneau en grille
    private static JPanel grille(int l, int c) {
        JPanel p = new JPanel(new GridLayout(l, c, 8, 8));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.setPreferredSize(new Dimension(360, l * 32 + (l - 1) * 8));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, l * 32 + (l - 1) * 8));
        return p;
    }

    // Ajoute un composant en l'alignant à gauche (redéfinie pour ne pas avoir à le faire à chaque fois).
    // Entrée : comp = le composant à ajouter
    // Sortie : le composant ajouté
    @Override
    public java.awt.Component add(java.awt.Component comp) {
        if (comp instanceof JComponent) {
            ((JComponent) comp).setAlignmentX(LEFT_ALIGNMENT);
        }
        return super.add(comp);
    }

    // Construit les critères choisis.
    // Entrée : rien
    // Sortie : les critères, ou null si aucun niveau ou aucun type n'est sélectionné
    public Criteres criteres() {
        Criteres c = new Criteres().setAOptimiser(CritereOptimisation.values()[optimiser.getChoix()]);
        Set<Niveau> n = EnumSet.noneOf(Niveau.class);
        niveaux.forEach((k, v) -> {
            if (v.isSelected()) {
                n.add(k);
            }
        });
        Set<TypeRemontee> t = EnumSet.noneOf(TypeRemontee.class);
        types.forEach((k, v) -> {
            if (v.isSelected()) {
                t.add(k);
            }
        });
        if (n.isEmpty() || t.isEmpty()) {
            return null;
        }
        c.setNiveaux(n.size() == Niveau.values().length ? null : n);
        c.setTypesRemontees(t.size() == TypeRemontee.values().length ? null : t);
        return c;
    }

    // Sélectionne uniquement certains niveaux (démonstrations).
    // Entrée : garder = niveaux à garder cochés
    // Sortie : rien
    public void niveauxSeulement(Set<Niveau> garder) {
        niveaux.forEach((k, v) -> v.setSelected(garder.contains(k)));
    }
}
