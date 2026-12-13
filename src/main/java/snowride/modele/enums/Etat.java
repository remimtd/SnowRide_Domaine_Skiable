package snowride.modele.enums;

// État d'un élément du domaine (piste, remontée ou service).
// Un élément FERME est ignoré par tous les algorithmes de déplacement.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public enum Etat {
    // L'élément est utilisable.
    OUVERT,
    // L'élément est fermé (météo, entretien, panne...).
    FERME
}
