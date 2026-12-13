package snowride.modele.resultats;

import snowride.modele.domaine.Point;
import snowride.modele.domaine.Troncon;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// Résultat d'une recherche d'itinéraire ou de parcours : suite ordonnée de tronçons
// (chemin dans le graphe). Les totaux sont calculés à partir des étapes.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Trajet {
    private final Point depart;
    private final List<Troncon> etapes;

    // Crée un objet Trajet.
    // Entrée : depart = point de départ (utile pour un trajet vide départ = arrivée)
    // Entrée : etapes = tronçons dans l'ordre de parcours
    // Sortie : rien (constructeur : il crée l'objet)
    public Trajet(Point depart, List<Troncon> etapes) {
        this.depart = depart;
        this.etapes = new ArrayList<>(etapes);
    }

    // Renvoie les étapes (non modifiable).
    // Entrée : rien
    // Sortie : les étapes (non modifiable)
    public List<Troncon> getEtapes() {
        return Collections.unmodifiableList(etapes);
    }

    // Renvoie le point de départ.
    // Entrée : rien
    // Sortie : le point de départ
    public Point getDepart() {
        return depart;
    }

    // Renvoie le point d'arrivée (= départ si le trajet est vide).
    // Entrée : rien
    // Sortie : le point d'arrivée (= départ si le trajet est vide)
    public Point getArrivee() {
        return etapes.isEmpty() ? depart : etapes.get(etapes.size() - 1).getDestination();
    }

    // Renvoie la durée totale en secondes.
    // Entrée : rien
    // Sortie : la durée totale en secondes
    public double getDureeTotale() {
        double s = 0;
        for (Troncon t : etapes) {
            s += t.getDuree();
        }
        return s;
    }

    // Renvoie la distance totale en mètres.
    // Entrée : rien
    // Sortie : la distance totale en mètres
    public double getDistanceTotale() {
        double s = 0;
        for (Troncon t : etapes) {
            s += t.getLongueur();
        }
        return s;
    }

    // Renvoie le nombre de remontées empruntées.
    // Entrée : rien
    // Sortie : le nombre de remontées empruntées
    public int getNbRemontees() {
        int n = 0;
        for (Troncon t : etapes) {
            if (!t.estDescente()) {
                n++;
            }
        }
        return n;
    }

    // Renvoie le nombre de descentes (pistes) empruntées.
    // Entrée : rien
    // Sortie : le nombre de descentes (pistes) empruntées
    public int getNbDescentes() {
        return etapes.size() - getNbRemontees();
    }

    // Renvoie true si le trajet revient à son point de départ.
    // Entrée : rien
    // Sortie : true si le trajet revient à son point de départ
    public boolean estBoucle() {
        return !etapes.isEmpty() && getArrivee() == depart;
    }

    // Renvoie la liste des identifiants des étapes, ex. "R1 → PI2".
    // Entrée : rien
    // Sortie : la liste des identifiants des étapes, ex. "R1 → PI2"
    public String getResumeEtapes() {
        if (etapes.isEmpty()) {
            return "(aucune étape)";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < etapes.size(); i++) {
            if (i > 0) {
                sb.append(" → ");
            }
            sb.append(etapes.get(i).getId());
        }
        return sb.toString();
    }

    // Texte lisible des critères, affiché à l'usager avec le résultat de sa recherche.
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return getResumeEtapes() + String.format(" (%.0f s, %.0f m)", getDureeTotale(), getDistanceTotale());
    }
}
