package snowride.controleur;

import snowride.modele.algorithmes.Criteres;
import snowride.modele.algorithmes.Dijkstra;
import snowride.modele.algorithmes.RechercheParcours;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.CritereOptimisation;
import snowride.modele.enums.Etat;
import snowride.modele.enums.Niveau;
import snowride.modele.enums.TypeRemontee;
import snowride.modele.resultats.Trajet;
import snowride.vue.Vue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;

// Contrôleur de l'usager (celui qui utilise une borne). Il gère :
// - la consultation des pistes et remontées (UC6),
// - la recherche d'itinéraire (UC1),
// - la recherche de parcours de glisse (UC2).
// Il récupère les saisies, appelle les algorithmes du modèle et donne le résultat à la Vue.
// Il n'affiche jamais rien lui-même (principe du MVC).
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class ControleurUsager {
    // les attributs sont "protected" pour que ControleurGestionnaire (la classe fille) puisse les utiliser

    // Le domaine, partagé par toutes les sessions : c'est ce qui permet le "temps réel".
    protected final DomaineSkiable domaine;
    // La vue (console ou autre).
    protected final Vue vue;
    // Outil pour les saisies contrôlées (menus, points, nombres...).
    protected final OutilsSaisie saisie;
    // Le point où se trouve la borne : proposé comme départ par défaut (null si pas de borne).
    protected final Point pointBorne;

    // les algorithmes utilisés par l'usager
    private final Dijkstra dijkstra = new Dijkstra();
    private final RechercheParcours rechercheParcours = new RechercheParcours();

    // Crée le contrôleur.
    // Entrée : domaine = le domaine actif (partagé)
    // Entrée : vue = la vue
    // Entrée : pointBorne = le point de la borne (null si aucun)
    // Sortie : rien (constructeur : il crée l'objet)
    public ControleurUsager(DomaineSkiable domaine, Vue vue, Point pointBorne) {
        this.domaine = domaine;
        this.vue = vue;
        this.saisie = new OutilsSaisie(vue);
        this.pointBorne = pointBorne;
    }

    // UC6 : affiche les pistes et remontées, avec plusieurs filtres possibles.
    // Entrée : rien
    // Sortie : rien
    public void consulterOuverts() {
        int c = saisie.choisir("Consulter les pistes et remontées", Arrays.asList(
                "Éléments ouverts uniquement (disponibles)",
                "Tous les éléments (ouverts et fermés)",
                "Filtrer les pistes par niveau",
                "Filtrer les remontées par type",
                "Filtrer par état"));
        List<ElementDomaine> res = new ArrayList<>(); // les éléments à afficher
        String titre;
        switch (c) {
            case 0:
                return; // retour
            case 1:
                // seulement ce qui est ouvert
                titre = "Pistes et remontées ouvertes";
                for (Troncon t : domaine.getTroncons()) {
                    if (t.estOuvert()) {
                        res.add(t);
                    }
                }
                break;
            case 2:
                titre = "Toutes les pistes et remontées";
                res.addAll(domaine.getTroncons());
                break;
            case 3: {
                // l'usager choisit un ou plusieurs niveaux (ex. VERTE,BLEUE), vide = tous
                Set<Niveau> n = saisie.lireEnums("Niveaux", Niveau.class);
                titre = "Pistes de niveau " + (n.isEmpty() ? "tous" : n);
                for (Piste p : domaine.getPistes()) {
                    if (n.isEmpty() || n.contains(p.getNiveau())) {
                        res.add(p);
                    }
                }
                break;
            }
            case 4: {
                Set<TypeRemontee> t = saisie.lireEnums("Types de remontée", TypeRemontee.class);
                titre = "Remontées de type " + (t.isEmpty() ? "tous" : t);
                for (Remontee r : domaine.getRemontees()) {
                    if (t.isEmpty() || t.contains(r.getType())) {
                        res.add(r);
                    }
                }
                break;
            }
            default: {
                // filtre par état (OUVERT / FERME)
                Set<Etat> e = saisie.lireEnums("États", Etat.class);
                titre = "Éléments à l'état " + (e.isEmpty() ? "tous" : e);
                for (Troncon t : domaine.getTroncons()) {
                    if (e.isEmpty() || e.contains(t.getEtat())) {
                        res.add(t);
                    }
                }
                break;
            }
        }
        // si le filtre ne donne rien, on le dit plutôt que d'afficher une liste vide
        if (res.isEmpty()) {
            vue.afficherMessage("Aucun élément ne correspond au filtre.");
        } else {
            vue.afficherElements(titre, res);
        }
    }

    // Affiche les services du domaine (salles hors-sac, sanitaires...).
    // Entrée : rien
    // Sortie : rien
    public void consulterServices() {
        if (domaine.getServices().isEmpty()) {
            vue.afficherMessage("Aucun service n'est renseigné pour ce domaine.");
        } else {
            vue.afficherElements("Services", domaine.getServices());
        }
    }

    // UC1 : cherche le meilleur itinéraire entre deux points avec Dijkstra.
    // Entrée : rien
    // Sortie : rien
    public void rechercherItineraire() {
        vue.afficherMessage("Points : " + saisie.listePoints(domaine));
        // le départ proposé par défaut est le point de la borne
        Point dep = saisie.lirePoint(domaine, "Point de départ", pointBorne);
        if (dep == null) {
            return; // l'usager a tapé "q" pour annuler
        }
        Point arr = saisie.lirePoint(domaine, "Point d'arrivée", null);
        if (arr == null) {
            return;
        }
        Criteres c = saisirCriteres(true);
        // Optional = soit un trajet, soit rien (plus propre que de renvoyer null)
        Optional<Trajet> t = dijkstra.plusCourtChemin(domaine, dep, arr, c);
        if (t.isPresent()) {
            vue.afficherMessage("Critères : " + c);
            vue.afficherTrajet(t.get());
        } else {
            // pas de solution : on explique pourquoi (niveau trop restrictif, piste fermée...)
            vue.afficherMessage("Aucun itinéraire de " + dep + " vers " + arr + ".");
            vue.afficherMessage("Critère bloquant : " + dijkstra.diagnostiquer(domaine, dep, arr, c));
        }
    }

    // UC2 : cherche un parcours de glisse (enchaîner des descentes), avec ou sans retour au départ.
    // Entrée : rien
    // Sortie : rien
    public void rechercherParcours() {
        vue.afficherMessage("Points : " + saisie.listePoints(domaine));
        Point dep = saisie.lirePoint(domaine, "Point de départ", pointBorne);
        if (dep == null) {
            return;
        }
        boolean retour = saisie.confirmer("Revenir au point de départ ?");
        int nbMin = saisie.lireEntier("Nombre minimal de descentes", 1, 50, 1);
        int minutes = saisie.lireEntier("Durée maximale en minutes", 0, 600, 60);
        // les algos travaillent en secondes, donc on convertit les minutes
        Criteres c = saisirCriteres(false).setDureeMax(minutes * 60);

        Optional<Trajet> best = rechercheParcours.chercher(domaine, dep, c, retour, nbMin);
        if (best.isPresent()) {
            List<Trajet> sol = rechercheParcours.getSolutions(); // toutes les solutions, de la meilleure à la moins bonne
            vue.afficherMessage(sol.size() + " parcours respectent vos contraintes. Meilleur parcours :");
            vue.afficherTrajet(best.get());
            // on montre aussi quelques autres possibilités (5 au maximum)
            if (sol.size() > 1) {
                vue.afficherMessage("Autres parcours possibles :");
                for (int i = 1; i < Math.min(sol.size(), 6); i++) {
                    vue.afficherMessage("  - " + sol.get(i));
                }
            }
            return;
        }
        // aucun parcours dans le temps demandé : on propose le plus proche (même s'il dépasse)
        vue.afficherMessage("Aucun parcours possible en " + minutes + " min maximum"
                + (retour ? " avec retour à " + dep.getId() : "") + " et au moins " + nbMin + " descente(s).");
        Optional<Trajet> proche = rechercheParcours.chercherPlusProche(domaine, dep, c, retour, nbMin);
        if (proche.isPresent()) {
            vue.afficherMessage("Parcours le plus proche (dépasse la limite) :");
            vue.afficherTrajet(proche.get());
        } else {
            vue.afficherMessage("Aucun parcours n'existe depuis ce point avec ces filtres, même sans limite de durée.");
        }
    }

    // Demande à l'usager ses critères : ce qu'il veut optimiser, et éventuellement des filtres.
    // "protected" car le gestionnaire l'utilise aussi.
    // Entrée : itineraire = true pour un itinéraire (on propose en plus une durée et une longueur max)
    // Sortie : les critères choisis
    protected Criteres saisirCriteres(boolean itineraire) {
        Criteres c = new Criteres(); // par défaut : on optimise la durée, tout est autorisé
        int opt = saisie.choisir("Critère à optimiser", Arrays.asList(
                "Durée (plus rapide)", "Distance (plus court)", "Nombre de remontées (moins de remontées)"));
        if (opt == 2) {
            c.setAOptimiser(CritereOptimisation.DISTANCE);
        } else if (opt == 3) {
            c.setAOptimiser(CritereOptimisation.NB_REMONTEES);
        }
        // les filtres sont facultatifs, pour ne pas poser trop de questions à l'usager
        if (saisie.confirmer("Ajouter des filtres (niveaux, types de remontées" + (itineraire ? ", limites" : "") + ") ?")) {
            c.setNiveaux(saisie.lireEnums("Niveaux de piste autorisés", Niveau.class));
            c.setTypesRemontees(saisie.lireEnums("Types de remontée autorisés", TypeRemontee.class));
            if (itineraire) {
                // null = l'usager n'a rien tapé, donc pas de limite
                Integer dmax = saisie.lireEntierFacultatif("Durée maximale en minutes", 0, 1000);
                if (dmax != null) {
                    c.setDureeMax(dmax * 60);
                }
                Integer lmax = saisie.lireEntierFacultatif("Longueur maximale en mètres", 0, 1_000_000);
                if (lmax != null) {
                    c.setLongueurMax(lmax.doubleValue());
                }
            }
        }
        return c;
    }

    // Renvoie le domaine utilisé par ce contrôleur.
    // Entrée : rien
    // Sortie : le domaine
    public DomaineSkiable getDomaine() {
        return domaine;
    }
}
