package snowride.modele.domaine;

import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Etat;
import snowride.modele.enums.TypeRemontee;

// Remontée mécanique : un arc de montée du graphe. Une remontée ne se descend pas (arc orienté).
// Sa durée vaut attente moyenne + durée du trajet.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Remontee extends Troncon {
    private final TypeRemontee type;   // télésiège, téléski...
    private final int dureeTrajet;     // en secondes
    private final int attenteMoyenne;  // en secondes
    // pas final : on peut la changer pour simuler une amélioration de la remontée
    private int capacite;              // débit en personnes par heure (utilisé par le flot maximal)

    // Crée une remontée.
    // Entrée : id = l'identifiant unique (ex. R1)
    // Entrée : nom = le nom lisible
    // Entrée : origine = le point en bas
    // Entrée : destination = le point en haut
    // Entrée : longueur = la longueur en mètres
    // Entrée : type = le type de remontée
    // Entrée : dureeTrajet = la durée du trajet en secondes (> 0)
    // Entrée : attenteMoyenne = l'attente moyenne en secondes (>= 0)
    // Entrée : capacite = le débit en personnes par heure (>= 0)
    // Entrée : etat = l'état de départ
    // Sortie : rien (constructeur : il crée l'objet)
    public Remontee(String id, String nom, Point origine, Point destination, double longueur, TypeRemontee type,
                    int dureeTrajet, int attenteMoyenne, int capacite, Etat etat) {
        // la partie commune à tous les tronçons est gérée par Troncon
        super(id, nom, origine, destination, longueur, etat);
        this.type = type;
        this.dureeTrajet = dureeTrajet;
        this.attenteMoyenne = attenteMoyenne;
        this.capacite = capacite;
    }

    // Durée totale pour prendre la remontée : on attend, puis on monte.
    // Exemple : R1 : 120 s d'attente + 300 s de trajet = 420 s.
    // Entrée : rien
    // Sortie : la durée totale en secondes
    @Override
    public double getDuree() {
        return attenteMoyenne + dureeTrajet;
    }

    // Poids de la remontée dans le graphe, selon ce qu'on veut optimiser.
    // Entrée : c = le critère choisi
    // Sortie : le poids de l'arc
    @Override
    public double getPoids(CritereOptimisation c) {
        switch (c) {
            case DISTANCE:
                return longueur;
            case NB_REMONTEES:
                return 1; // chaque remontée compte pour 1 : Dijkstra minimise alors le nombre de remontées
            case DUREE:
            default:
                return getDuree();
        }
    }

    // Une remontée n'est jamais une descente.
    // Entrée : rien
    // Sortie : true pour une piste, false pour une remontée
    @Override
    public boolean estDescente() {
        return false;
    }

    // Renvoie le type de remontée.
    // Entrée : rien
    // Sortie : le type
    public TypeRemontee getType() {
        return type;
    }

    // Renvoie la durée du trajet (sans l'attente).
    // Entrée : rien
    // Sortie : la durée du trajet en secondes
    public int getDureeTrajet() {
        return dureeTrajet;
    }

    // Renvoie l'attente moyenne.
    // Entrée : rien
    // Sortie : l'attente moyenne en secondes
    public int getAttenteMoyenne() {
        return attenteMoyenne;
    }

    // Renvoie la capacité (débit).
    // Entrée : rien
    // Sortie : la capacité en personnes par heure
    public int getCapacite() {
        return capacite;
    }

    // Change la capacité (pour simuler une amélioration de la remontée).
    // Entrée : capacite = la nouvelle capacité en pers/h (>= 0)
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si la capacité est négative
    public void setCapacite(int capacite) {
        // une capacité négative n'a pas de sens
        if (capacite < 0) {
            throw new IllegalArgumentException("La capacité doit être positive");
        }
        this.capacite = capacite;
    }

    // Catégorie affichée : "Remontée".
    // Entrée : rien
    // Sortie : la catégorie
    @Override
    public String getCategorie() {
        return "Remontée";
    }
}
