package snowride.modele.domaine;

// Borne interactive placée à un point du domaine (là où l'usager utilise l'application).
// Dans la simulation multi-utilisateurs, chaque borne correspond à une session usager.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Borne {
    // final : une borne ne change ni d'identifiant ni d'emplacement une fois créée
    private final String id;
    private final Point point;

    // Crée une borne.
    // Entrée : id = l'identifiant unique (ex. B1)
    // Entrée : point = le point où se trouve la borne
    // Sortie : rien (constructeur : il crée l'objet)
    public Borne(String id, Point point) {
        this.id = id;
        this.point = point;
    }

    // Renvoie l'identifiant de la borne.
    // Entrée : rien
    // Sortie : l'identifiant
    public String getId() {
        return id;
    }

    // Renvoie le point où se trouve la borne.
    // C'est le point de départ proposé par défaut à l'usager.
    // Entrée : rien
    // Sortie : le point de la borne
    public Point getPoint() {
        return point;
    }

    // Texte affiché pour la borne, ex. "Borne B1 - P1 ...".
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        // on n'ajoute le point que s'il existe (évite d'afficher "null")
        return "Borne " + id + (point != null ? " - " + point : "");
    }
}
