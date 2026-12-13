package snowride.modele.domaine;

import snowride.modele.enums.Etat;
import snowride.modele.enums.TypeService;

// Service placé sur un point du domaine (sanitaires, restaurant, salle hors-sac, poste de secours).
// Un service n'est pas un arc du graphe : qu'il soit ouvert ou fermé ne change rien aux trajets.
// Il hérite quand même de ElementDomaine car le gestionnaire peut l'ouvrir ou le fermer.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Service extends ElementDomaine {
    private final TypeService type;
    private final Point point; // le point où se trouve le service

    // Crée un service.
    // Entrée : id = l'identifiant unique (ex. S1)
    // Entrée : nom = le nom lisible
    // Entrée : point = le point où se trouve le service
    // Entrée : type = le type de service
    // Entrée : etat = l'état de départ
    // Sortie : rien (constructeur : il crée l'objet)
    public Service(String id, String nom, Point point, TypeService type, Etat etat) {
        // id, nom et état sont gérés par ElementDomaine
        super(id, nom, etat);
        this.point = point;
        this.type = type;
    }

    // Renvoie le type de service.
    // Entrée : rien
    // Sortie : le type
    public TypeService getType() {
        return type;
    }

    // Renvoie le point où se trouve le service.
    // Entrée : rien
    // Sortie : le point
    public Point getPoint() {
        return point;
    }

    // Catégorie affichée : "Service".
    // Entrée : rien
    // Sortie : la catégorie
    @Override
    public String getCategorie() {
        return "Service";
    }
}
