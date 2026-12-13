package snowride.modele.enums;

// Critère à minimiser lors d'une recherche d'itinéraire ou de parcours.
// Il détermine le poids des arcs (voir Tableau 5bis du livrable 3).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public enum CritereOptimisation {
    // Minimiser la durée totale (en secondes).
    DUREE,
    // Minimiser la distance totale (en mètres).
    DISTANCE,
    // Minimiser le nombre de remontées empruntées.
    NB_REMONTEES
}
