package snowride.modele.domaine;

import snowride.modele.algorithmes.Criteres;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Etat;

// Arc orienté du graphe (origine vers destination) : une piste ou une remontée.
// Classe abstraite : on crée toujours une Piste ou une Remontee, jamais un Troncon tout seul.
// Le poids d'un arc dépend du critère choisi. getPoids() est redéfinie dans Piste et Remontee :
// les algorithmes appellent juste t.getPoids(critere) sans avoir besoin de savoir si c'est
// une piste ou une remontée (polymorphisme).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public abstract class Troncon extends ElementDomaine {
    // les deux extrémités de l'arc
    // Sommet de départ.
    protected final Point origine;
    // Sommet d'arrivée.
    protected final Point destination;
    // Longueur en mètres.
    protected final double longueur;

    // Constructeur, appelé par Piste et Remontee avec super(...).
    // Entrée : id = l'identifiant unique
    // Entrée : nom = le nom lisible
    // Entrée : origine = le point de départ
    // Entrée : destination = le point d'arrivée
    // Entrée : longueur = la longueur en mètres
    // Entrée : etat = l'état de départ
    // Sortie : rien (constructeur : il crée l'objet)
    protected Troncon(String id, String nom, Point origine, Point destination, double longueur, Etat etat) {
        // id, nom et état sont gérés par ElementDomaine
        super(id, nom, etat);
        this.origine = origine;
        this.destination = destination;
        this.longueur = longueur;
    }

    // les 3 méthodes abstraites : Piste et Remontee sont obligées de les écrire chacune à leur façon

    // Poids de l'arc pour le critère donné (Tableau 5bis du livrable 3).
    // Entrée : c = le critère d'optimisation
    // Sortie : le poids, toujours positif ou nul (sinon Dijkstra ne marcherait pas)
    public abstract double getPoids(CritereOptimisation c);

    // Renvoie le temps pour parcourir le tronçon.
    // Entrée : rien
    // Sortie : la durée en secondes
    public abstract double getDuree();

    // Indique si le tronçon est une descente.
    // Entrée : rien
    // Sortie : true pour une piste, false pour une remontée
    public abstract boolean estDescente();

    // Indique si on a le droit de prendre ce tronçon avec les critères de l'usager
    // (ouvert, niveau accepté, etc.).
    // Entrée : c = les critères de recherche (null = on vérifie seulement qu'il est ouvert)
    // Sortie : true si le tronçon peut être emprunté
    public boolean estAutorise(Criteres c) {
        // sans critères, la seule règle est d'être ouvert ; sinon c'est Criteres qui décide
        return c == null ? estOuvert() : c.autorise(this);
    }

    // Renvoie le point de départ.
    // Entrée : rien
    // Sortie : le point d'origine
    public Point getOrigine() {
        return origine;
    }

    // Renvoie le point d'arrivée.
    // Entrée : rien
    // Sortie : le point de destination
    public Point getDestination() {
        return destination;
    }

    // Renvoie la longueur.
    // Entrée : rien
    // Sortie : la longueur en mètres
    public double getLongueur() {
        return longueur;
    }
}
