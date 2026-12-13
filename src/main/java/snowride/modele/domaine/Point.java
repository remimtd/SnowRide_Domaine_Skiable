package snowride.modele.domaine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Sommet du graphe : un lieu du domaine (sommet, carrefour, départ ou arrivée
// d'une piste ou d'une remontée).
// Chaque point garde la liste de ses tronçons sortants et entrants : ce sont les
// listes d'adjacence du graphe. Les entrants servent à parcourir le graphe à l'envers
// (analyse d'accessibilité, Dijkstra inverse).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Point {
    private final String id;
    private final String nom;
    private final int altitude;
    private final Zone zone;
    // les listes d'adjacence : final car la liste ne change pas, mais on peut y ajouter des tronçons
    private final List<Troncon> sortants = new ArrayList<>(); // tronçons qui partent d'ici
    private final List<Troncon> entrants = new ArrayList<>(); // tronçons qui arrivent ici

    // Crée un point.
    // Entrée : id = l'identifiant unique (ex. P1)
    // Entrée : nom = le nom lisible
    // Entrée : altitude = l'altitude en mètres (>= 0)
    // Entrée : zone = la zone du point (peut être null)
    // Sortie : rien (constructeur : il crée l'objet)
    public Point(String id, String nom, int altitude, Zone zone) {
        this.id = id;
        this.nom = nom;
        this.altitude = altitude;
        this.zone = zone;
    }

    // Renvoie l'identifiant du point.
    // Entrée : rien
    // Sortie : l'identifiant
    public String getId() {
        return id;
    }

    // Renvoie le nom du point.
    // Entrée : rien
    // Sortie : le nom
    public String getNom() {
        return nom;
    }

    // Renvoie l'altitude.
    // Entrée : rien
    // Sortie : l'altitude en mètres
    public int getAltitude() {
        return altitude;
    }

    // Renvoie la zone du point.
    // Entrée : rien
    // Sortie : la zone (peut être null)
    public Zone getZone() {
        return zone;
    }

    // Renvoie les tronçons qui partent de ce point.
    // Entrée : rien
    // Sortie : la liste des sortants (non modifiable)
    public List<Troncon> getSortants() {
        // non modifiable : on ne peut ajouter un tronçon qu'en passant par DomaineSkiable
        return Collections.unmodifiableList(sortants);
    }

    // Renvoie les tronçons qui arrivent à ce point.
    // Entrée : rien
    // Sortie : la liste des entrants (non modifiable)
    public List<Troncon> getEntrants() {
        return Collections.unmodifiableList(entrants);
    }

    // Ajoute un arc sortant. Appelé par DomaineSkiable.ajouterTroncon().
    // Pas de "public" : visible seulement dans le package domaine, pour que personne d'autre
    // ne puisse modifier le graphe sans passer par le domaine.
    // Entrée : t = le tronçon qui part de ce point
    // Sortie : rien
    void ajouterSortant(Troncon t) {
        sortants.add(t);
    }

    // Ajoute un arc entrant. Appelé par DomaineSkiable.ajouterTroncon().
    // Entrée : t = le tronçon qui arrive à ce point
    // Sortie : rien
    void ajouterEntrant(Troncon t) {
        entrants.add(t);
    }

    // Affichage du type "P1 (nom du point)".
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return id + " (" + nom + ")";
    }
}
