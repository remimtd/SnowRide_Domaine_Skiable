package snowride.modele.domaine;

import snowride.modele.enums.Niveau;

import java.util.EnumMap;
import java.util.Map;

// Paramètres globaux, les mêmes pour tous les domaines, chargés depuis parametres.txt :
// - la vitesse moyenne pour chaque niveau de piste (pour calculer la durée d'une descente) ;
// - la fréquentation estimée par heure (utilisée par l'analyse de saturation).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Parametres {
    // EnumMap : une Map faite pour les clés de type enum (plus rapide et rangée dans l'ordre de l'enum)
    private final Map<Niveau, Double> vitesses = new EnumMap<>(Niveau.class);
    private int frequentation = 3000; // valeur par défaut si le fichier ne la donne pas

    // Crée des paramètres avec les valeurs par défaut du rapport :
    // verte 15, bleue 20, rouge 25, noire 30 km/h.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Parametres() {
        // valeurs par défaut, remplacées ensuite par celles du fichier s'il y en a
        vitesses.put(Niveau.VERTE, 15.0);
        vitesses.put(Niveau.BLEUE, 20.0);
        vitesses.put(Niveau.ROUGE, 25.0);
        vitesses.put(Niveau.NOIRE, 30.0);
    }

    // Renvoie la vitesse moyenne pour un niveau de piste.
    // Entrée : n = le niveau
    // Sortie : la vitesse moyenne en km/h
    public double getVitesse(Niveau n) {
        return vitesses.get(n);
    }

    // Change la vitesse moyenne d'un niveau.
    // Entrée : n = le niveau
    // Entrée : vitesse = la vitesse en km/h (> 0)
    // Sortie : rien
    // Erreur : lance IllegalArgumentException si la vitesse n'est pas strictement positive
    public void setVitesse(Niveau n, double vitesse) {
        // une vitesse de 0 ferait une division par zéro dans le calcul de la durée
        if (vitesse <= 0) {
            throw new IllegalArgumentException("La vitesse doit être strictement positive");
        }
        vitesses.put(n, vitesse);
    }

    // Renvoie le nombre de niveaux qui ont une vitesse.
    // Entrée : rien
    // Sortie : le nombre de niveaux renseignés
    public int getNbNiveaux() {
        return vitesses.size();
    }

    // Renvoie la fréquentation estimée du domaine.
    // Entrée : rien
    // Sortie : la fréquentation en personnes par heure
    public int getFrequentation() {
        return frequentation;
    }

    // Change la fréquentation estimée du domaine.
    // Entrée : frequentation = la fréquentation en personnes par heure
    // Sortie : rien
    public void setFrequentation(int frequentation) {
        this.frequentation = frequentation;
    }
}
