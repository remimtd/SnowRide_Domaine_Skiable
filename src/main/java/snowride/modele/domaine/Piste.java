package snowride.modele.domaine;

import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Etat;
import snowride.modele.enums.Niveau;
import snowride.modele.enums.TypePiste;

// Piste de ski : un arc de descente du graphe. Une piste ne se remonte pas (arc orienté).
// Sa durée vaut longueur / vitesse moyenne de son niveau (voir Parametres).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Piste extends Troncon {
    private final Niveau niveau;   // la couleur (verte, bleue, rouge, noire)
    private final TypePiste type;
    private final int denivele;
    // on garde une référence vers les paramètres pour avoir la vitesse du niveau au moment du calcul
    private final Parametres parametres;

    // Crée une piste.
    // Entrée : id = l'identifiant unique (ex. PI1)
    // Entrée : nom = le nom lisible
    // Entrée : origine = le point en haut
    // Entrée : destination = le point en bas
    // Entrée : longueur = la longueur en mètres (> 0)
    // Entrée : denivele = le dénivelé en mètres (>= 0)
    // Entrée : niveau = la couleur de la piste
    // Entrée : type = le type de piste
    // Entrée : etat = l'état de départ
    // Entrée : parametres = les paramètres globaux (vitesses par niveau)
    // Sortie : rien (constructeur : il crée l'objet)
    public Piste(String id, String nom, Point origine, Point destination, double longueur, int denivele,
                 Niveau niveau, TypePiste type, Etat etat, Parametres parametres) {
        // la partie commune à tous les tronçons est gérée par le constructeur de Troncon
        super(id, nom, origine, destination, longueur, etat);
        this.denivele = denivele;
        this.niveau = niveau;
        this.type = type;
        this.parametres = parametres;
    }

    // Durée de la descente : longueur (m) / vitesse (m/s).
    // Exemple : PI1, verte, 1800 m à 15 km/h : 1800 / (15/3,6) = 432 s.
    // Entrée : rien
    // Sortie : la durée en secondes
    @Override
    public double getDuree() {
        // on divise par 3,6 pour passer de km/h en m/s
        double vitesseMs = parametres.getVitesse(niveau) / 3.6;
        return longueur / vitesseMs;
    }

    // Poids de la piste dans le graphe, selon ce qu'on veut optimiser.
    // Entrée : c = le critère choisi
    // Sortie : le poids de l'arc
    @Override
    public double getPoids(CritereOptimisation c) {
        switch (c) {
            case DISTANCE:
                return longueur;
            case NB_REMONTEES:
                return 0; // une piste n'est pas une remontée, elle ne compte pas
            case DUREE:
            default:
                return getDuree(); // par défaut on optimise la durée
        }
    }

    // Une piste est toujours une descente.
    // Entrée : rien
    // Sortie : true pour une piste, false pour une remontée
    @Override
    public boolean estDescente() {
        return true;
    }

    // Renvoie le niveau (couleur).
    // Entrée : rien
    // Sortie : le niveau
    public Niveau getNiveau() {
        return niveau;
    }

    // Renvoie le type de piste.
    // Entrée : rien
    // Sortie : le type de piste
    public TypePiste getType() {
        return type;
    }

    // Renvoie le dénivelé.
    // Entrée : rien
    // Sortie : le dénivelé en mètres
    public int getDenivele() {
        return denivele;
    }

    // Catégorie affichée : "Piste".
    // Entrée : rien
    // Sortie : la catégorie
    @Override
    public String getCategorie() {
        return "Piste";
    }
}
