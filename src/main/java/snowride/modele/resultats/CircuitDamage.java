package snowride.modele.resultats;

import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Résultat de la planification de l'entretien (extension) : ordre dans lequel les
// pistes ciblées sont damées et circuit complet suivi par la dameuse depuis le garage.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class CircuitDamage {
    private final Point garage;
    private final List<Piste> ordre;
    private final List<Troncon> etapes;

    // Crée un objet CircuitDamage.
    // Entrée : garage = point de départ et de retour de la dameuse
    // Entrée : ordre = pistes damées, dans l'ordre
    // Entrée : etapes = tous les tronçons empruntés (déplacements + pistes damées)
    // Sortie : rien (constructeur : il crée l'objet)
    public CircuitDamage(Point garage, List<Piste> ordre, List<Troncon> etapes) {
        this.garage = garage;
        this.ordre = new ArrayList<>(ordre);
        this.etapes = new ArrayList<>(etapes);
    }

    // Renvoie le garage.
    // Entrée : rien
    // Sortie : le garage
    public Point getGarage() {
        return garage;
    }

    // Renvoie les pistes damées, dans l'ordre.
    // Entrée : rien
    // Sortie : les pistes damées, dans l'ordre
    public List<Piste> getOrdre() {
        return Collections.unmodifiableList(ordre);
    }

    // Renvoie tous les tronçons empruntés.
    // Entrée : rien
    // Sortie : tous les tronçons empruntés
    public List<Troncon> getEtapes() {
        return Collections.unmodifiableList(etapes);
    }

    // Renvoie la distance totale parcourue (m).
    // Entrée : rien
    // Sortie : la distance totale parcourue (m)
    public double getDistanceTotale() {
        double s = 0;
        for (Troncon t : etapes) {
            s += t.getLongueur();
        }
        return s;
    }

    // Renvoie la durée totale (s), calculée avec les durées des tronçons.
    // Entrée : rien
    // Sortie : la durée totale (s), calculée avec les durées des tronçons
    public double getDureeTotale() {
        double s = 0;
        for (Troncon t : etapes) {
            s += t.getDuree();
        }
        return s;
    }
}
