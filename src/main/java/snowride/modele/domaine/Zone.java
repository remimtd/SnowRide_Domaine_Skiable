package snowride.modele.domaine;

// Zone (secteur) du domaine skiable, par exemple "Risoul 1850".
// Une zone regroupe plusieurs points. Elle sert surtout à l'affichage :
// elle ne change rien au graphe (aucun arc n'en dépend).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Zone {
    // final : une zone ne change ni d'identifiant ni de nom
    private final String id;
    private final String nom;

    // Crée une zone.
    // Entrée : id = l'identifiant unique (ex. Z1)
    // Entrée : nom = le nom lisible
    // Sortie : rien (constructeur : il crée l'objet)
    public Zone(String id, String nom) {
        this.id = id;
        this.nom = nom;
    }

    // Renvoie l'identifiant de la zone.
    // Entrée : rien
    // Sortie : l'identifiant
    public String getId() {
        return id;
    }

    // Renvoie le nom de la zone.
    // Entrée : rien
    // Sortie : le nom
    public String getNom() {
        return nom;
    }

    // Affichage du type "Z1 (Risoul 1850)".
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return id + " (" + nom + ")";
    }
}
