package snowride.modele.algorithmes;

import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Niveau;
import snowride.modele.enums.TypeRemontee;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

// Les critères et préférences de l'usager pour une recherche (itinéraire ou parcours) :
// ce qu'il veut optimiser, les niveaux de piste et les types de remontée qu'il accepte,
// et éventuellement une durée ou une longueur maximale.
// Convention : un ensemble VIDE de niveaux (ou de types de remontée) veut dire "tout est autorisé".
// La méthode autorise() est appelée par les algorithmes à chaque tronçon : ça revient à travailler
// sur un "sous-graphe filtré" (le graphe sans les arcs interdits), mais sans avoir besoin
// de construire une copie du graphe.
// Source : cours de Théorie des graphes ING2 + Cormen et al., Introduction to Algorithms (3e éd.)
public class Criteres {
    // valeurs par défaut : on cherche le plus rapide, tout est autorisé, pas de limite
    private CritereOptimisation aOptimiser = CritereOptimisation.DUREE;
    private final Set<Niveau> niveaux = EnumSet.noneOf(Niveau.class);              // vide = tous
    private final Set<TypeRemontee> typesRemontees = EnumSet.noneOf(TypeRemontee.class); // vide = tous
    private Integer dureeMax;     // Integer (et pas int) pour pouvoir mettre null = pas de limite
    private Double longueurMax;   // pareil
    private boolean ignorerEtat;  // true seulement pour les dameuses, qui passent aussi sur les pistes fermées

    // Crée des critères par défaut : plus rapide, tout autorisé, seulement les éléments ouverts.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Criteres() {
    }

    // Constructeur de copie : crée de nouveaux critères identiques à ceux donnés.
    // Utile pour modifier une copie sans toucher aux critères de l'usager
    // (par exemple quand on cherche le critère bloquant en retirant un filtre).
    // Entrée : autre = les critères à copier
    // Sortie : rien (constructeur : il crée l'objet)
    public Criteres(Criteres autre) {
        this.aOptimiser = autre.aOptimiser;
        this.niveaux.addAll(autre.niveaux);
        this.typesRemontees.addAll(autre.typesRemontees);
        this.dureeMax = autre.dureeMax;
        this.longueurMax = autre.longueurMax;
        this.ignorerEtat = autre.ignorerEtat;
    }

    // Dit si on a le droit d'emprunter un tronçon avec ces critères.
    // Entrée : t = le tronçon à tester
    // Sortie : true s'il est ouvert et compatible avec les niveaux / types autorisés
    public boolean autorise(Troncon t) {
        // un tronçon fermé est interdit (sauf pour les dameuses)
        if (!ignorerEtat && !t.estOuvert()) {
            return false;
        }
        // pour une piste on vérifie le niveau
        if (t instanceof Piste) {
            return niveaux.isEmpty() || niveaux.contains(((Piste) t).getNiveau());
        }
        // pour une remontée on vérifie le type
        if (t instanceof Remontee) {
            return typesRemontees.isEmpty() || typesRemontees.contains(((Remontee) t).getType());
        }
        return true;
    }

    // ---------- getters et setters ----------
    // les setters renvoient "this" : ça permet de les enchaîner,
    // ex. new Criteres().setNiveaux(...).setDureeMax(900)

    // Renvoie ce qu'on cherche à minimiser (durée, distance ou nombre de remontées).
    // Entrée : rien
    // Sortie : le critère à minimiser
    public CritereOptimisation getAOptimiser() {
        return aOptimiser;
    }

    // Change ce qu'on cherche à minimiser.
    // Entrée : c = le critère à minimiser
    // Sortie : this (pour enchaîner les appels)
    public Criteres setAOptimiser(CritereOptimisation c) {
        this.aOptimiser = c;
        return this;
    }

    // Renvoie les niveaux de piste autorisés.
    // Entrée : rien
    // Sortie : les niveaux (vide = tous) ; liste non modifiable pour qu'on ne la change pas de l'extérieur
    public Set<Niveau> getNiveaux() {
        return Collections.unmodifiableSet(niveaux);
    }

    // Change les niveaux de piste autorisés.
    // Entrée : n = les niveaux autorisés (vide ou null = tous)
    // Sortie : this (pour enchaîner les appels)
    public Criteres setNiveaux(Collection<Niveau> n) {
        niveaux.clear();
        if (n != null) {
            niveaux.addAll(n);
        }
        return this;
    }

    // Renvoie les types de remontée autorisés.
    // Entrée : rien
    // Sortie : les types (vide = tous)
    public Set<TypeRemontee> getTypesRemontees() {
        return Collections.unmodifiableSet(typesRemontees);
    }

    // Change les types de remontée autorisés.
    // Entrée : t = les types autorisés (vide ou null = tous)
    // Sortie : this (pour enchaîner les appels)
    public Criteres setTypesRemontees(Collection<TypeRemontee> t) {
        typesRemontees.clear();
        if (t != null) {
            typesRemontees.addAll(t);
        }
        return this;
    }

    // Renvoie la durée maximale.
    // Entrée : rien
    // Sortie : la durée maximale en secondes (null = pas de limite)
    public Integer getDureeMax() {
        return dureeMax;
    }

    // Change la durée maximale.
    // Entrée : dureeMax = la durée maximale en secondes (null = pas de limite)
    // Sortie : this (pour enchaîner les appels)
    public Criteres setDureeMax(Integer dureeMax) {
        this.dureeMax = dureeMax;
        return this;
    }

    // Renvoie la longueur maximale.
    // Entrée : rien
    // Sortie : la longueur maximale en mètres (null = pas de limite)
    public Double getLongueurMax() {
        return longueurMax;
    }

    // Change la longueur maximale.
    // Entrée : longueurMax = la longueur maximale en mètres (null = pas de limite)
    // Sortie : this (pour enchaîner les appels)
    public Criteres setLongueurMax(Double longueurMax) {
        this.longueurMax = longueurMax;
        return this;
    }

    // Indique si on ignore l'état ouvert/fermé (cas des dameuses).
    // Entrée : rien
    // Sortie : true si les tronçons fermés sont aussi autorisés
    public boolean isIgnorerEtat() {
        return ignorerEtat;
    }

    // Choisit d'ignorer ou non l'état ouvert/fermé.
    // Entrée : ignorerEtat = true pour autoriser aussi les tronçons fermés
    // Sortie : this (pour enchaîner les appels)
    public Criteres setIgnorerEtat(boolean ignorerEtat) {
        this.ignorerEtat = ignorerEtat;
        return this;
    }

    // Texte lisible des critères, affiché à l'usager avec le résultat de sa recherche.
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return "optimiser " + aOptimiser
                + ", niveaux " + (niveaux.isEmpty() ? "tous" : niveaux)
                + ", remontées " + (typesRemontees.isEmpty() ? "toutes" : typesRemontees)
                + (dureeMax != null ? ", durée max " + dureeMax + " s" : "")
                + (longueurMax != null ? ", longueur max " + longueurMax.intValue() + " m" : "");
    }
}
