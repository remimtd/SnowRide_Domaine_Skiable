package snowride.controleur;

import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.algorithmes.AnalyseSaturation;
import snowride.modele.algorithmes.PostierChinois;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Piste;
import snowride.modele.domaine.Point;
import snowride.modele.domaine.Remontee;
import snowride.modele.domaine.Troncon;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.vue.Vue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

// Contrôleur du gestionnaire du domaine.
// Il hérite de ControleurUsager parce qu'un gestionnaire peut faire tout ce que fait un usager
// (consulter, chercher un itinéraire...). On ajoute juste ses fonctionnalités à lui :
// - ouvrir / fermer un élément (UC3),
// - analyser l'impact d'une fermeture (UC4),
// - les extensions : saturation des remontées et planification du damage.
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class ControleurGestionnaire extends ControleurUsager {

    // les algorithmes dont le gestionnaire a besoin
    private final AnalyseAccessibilite accessibilite = new AnalyseAccessibilite();
    private final AnalyseSaturation saturation = new AnalyseSaturation();
    private final PostierChinois postier = new PostierChinois();

    // Crée le contrôleur.
    // Entrée : domaine = le domaine actif (le même objet que celui des bornes)
    // Entrée : vue = la vue
    // Sortie : rien (constructeur : il crée l'objet)
    public ControleurGestionnaire(DomaineSkiable domaine, Vue vue) {
        // null car le gestionnaire n'est pas sur une borne, donc pas de point de départ par défaut
        super(domaine, vue, null);
    }

    // UC3 : ouvre ou ferme une piste, une remontée ou un service.
    // Entrée : rien
    // Sortie : rien
    public void changerEtat() {
        String id = vue.lireTexte("Identifiant de l'élément (piste, remontée ou service) :");
        ElementDomaine e = domaine.getElement(id);
        if (e == null) {
            e = domaine.getElement(id.toUpperCase()); // on accepte aussi "pi8" pour "PI8"
        }
        if (e == null) {
            vue.afficherErreur("Élément inconnu : « " + id + " »");
            return;
        }
        vue.afficherMessage(e.getCategorie() + " " + e + " : actuellement " + e.getEtat());
        int c = saisie.choisir("Nouvel état de " + e.getId(), Arrays.asList("Ouvrir", "Fermer"));
        if (c == 0) {
            return; // retour
        }
        boolean ouvrir = c == 1;
        // si l'élément est déjà dans l'état demandé, on prévient et on ne fait rien
        if (ouvrir == e.estOuvert()) {
            vue.afficherMessage("Attention : " + e.getId() + " est déjà " + (ouvrir ? "ouvert" : "fermé")
                    + ". Aucun changement.");
            return;
        }
        // ouvrir ne pose jamais de problème, on le fait directement
        if (ouvrir) {
            e.ouvrir();
            vue.afficherMessage(e.getId() + " est maintenant OUVERT (visible sur toutes les bornes).");
            return;
        }
        // fermer une piste ou une remontée peut isoler une partie du domaine :
        // on simule d'abord la fermeture pour voir les conséquences (un service ne change pas les trajets)
        if (e instanceof Troncon) {
            ResultatAccessibilite r = accessibilite.simulerFermeture(domaine, Collections.singletonList((Troncon) e));
            if (r.aUnImpact()) {
                // des points deviennent inaccessibles : on les montre et on demande confirmation
                vue.afficherMessage("Cette fermeture a des conséquences sur l'accessibilité :");
                vue.afficherAccessibilite(r);
                if (!saisie.confirmer("Confirmer la fermeture de " + e.getId() + " ?")) {
                    vue.afficherMessage("Fermeture annulée : " + e.getId() + " reste OUVERT.");
                    return;
                }
            }
        }
        // le domaine est partagé : la fermeture est prise en compte tout de suite sur toutes les bornes
        e.fermer();
        vue.afficherMessage(e.getId() + " est maintenant FERME (pris en compte dès la prochaine recherche).");
    }

    // UC4 : simule la fermeture d'une ou plusieurs pistes/remontées, sans rien fermer pour de vrai.
    // Entrée : rien
    // Sortie : rien
    public void analyserFermeture() {
        String s = vue.lireTexte("Pistes / remontées à fermer (ex : PI8,R3) :");
        List<Troncon> fermes = new ArrayList<>();
        // on découpe la saisie : les identifiants peuvent être séparés par des virgules, des ; ou des espaces
        for (String id : s.split("[,; ]+")) {
            if (id.isEmpty()) {
                continue;
            }
            ElementDomaine e = domaine.getElement(id);
            if (e == null) {
                e = domaine.getElement(id.toUpperCase());
            }
            // seuls les tronçons (pistes et remontées) ont un sens ici : on ignore le reste
            if (!(e instanceof Troncon)) {
                vue.afficherErreur("« " + id + " » n'est pas une piste ou une remontée connue : ignoré");
                continue;
            }
            fermes.add((Troncon) e);
        }
        if (fermes.isEmpty()) {
            vue.afficherErreur("Aucun élément valide à analyser.");
            return;
        }
        vue.afficherAccessibilite(accessibilite.simulerFermeture(domaine, fermes));
    }

    // Affiche l'accessibilité du domaine avec les fermetures actuelles (état réel).
    // Entrée : rien
    // Sortie : rien
    public void etatAccessibilite() {
        vue.afficherMessage("Accessibilité actuelle depuis les entrées " + domaine.getEntrees() + " :");
        vue.afficherAccessibilite(accessibilite.analyser(domaine));
    }

    // Extension : affiche la charge de chaque remontée et les goulots d'étranglement.
    // Entrée : rien
    // Sortie : rien
    public void indicateursSaturation() {
        List<IndicateurSaturation> l = saturation.indicateurs(domaine);
        vue.afficherMessage("Fréquentation estimée : " + domaine.getParametres().getFrequentation() + " pers/h");
        vue.afficherIndicateurs(l);
        afficherFlot();
    }

    // Affiche le résultat du flot maximal calculé par AnalyseSaturation (valeur + coupe minimale).
    // Entrée : rien
    // Sortie : rien
    private void afficherFlot() {
        if (saturation.getDernierFlot() != null) {
            double v = saturation.getDernierFlotValeur();
            // la coupe minimale = les remontées qui limitent le débit (les goulots)
            List<String> coupe = new ArrayList<>();
            for (Remontee r : saturation.getDernierFlot().getCoupeMinimale()) {
                coupe.add(r.getId());
            }
            // le flot est "illimité" si on peut arriver au sommet uniquement par des pistes (capacité infinie)
            vue.afficherMessage(String.format("Flot maximal de l'entrée vers le point le plus haut : %s ; coupe minimale : %s",
                    Double.isInfinite(v) ? "illimité" : String.format("%.0f pers/h", v), coupe));
        }
    }

    // Extension : simule ce que donnerait une remontée avec une capacité plus grande.
    // Entrée : rien
    // Sortie : rien
    public void simulerAmelioration() {
        String id = vue.lireTexte("Identifiant de la remontée :");
        ElementDomaine e = domaine.getElement(id);
        if (e == null) {
            e = domaine.getElement(id.toUpperCase());
        }
        if (!(e instanceof Remontee)) {
            vue.afficherErreur("Remontée inconnue : « " + id + " »");
            return;
        }
        Remontee r = (Remontee) e;
        int cap = saisie.lireEntier("Nouvelle capacité en pers/h (actuelle " + r.getCapacite() + ")", 0, 100_000, null);
        // simulerCapacite remet l'ancienne capacité à la fin : le vrai domaine n'est pas modifié
        List<IndicateurSaturation> l = saturation.simulerCapacite(domaine, r, cap);
        vue.afficherMessage("Simulation avec " + r.getId() + " à " + cap + " pers/h (capacité réelle inchangée) :");
        vue.afficherIndicateurs(l);
    }

    // Extension : calcule la tournée des dameuses pour entretenir des pistes.
    // Entrée : rien
    // Sortie : rien
    public void planifierDamage() {
        // par défaut le garage est la première entrée du domaine
        Point defaut = domaine.getEntrees().isEmpty() ? null : domaine.getEntrees().get(0);
        Point garage = saisie.lirePoint(domaine, "Garage des dameuses", defaut);
        if (garage == null) {
            return; // l'utilisateur a annulé
        }
        String s = vue.lireTexte("Pistes à damer (ex : PI1,PI2 ; vide = toutes) :");
        List<Piste> pistes = new ArrayList<>();
        if (s.isEmpty()) {
            pistes.addAll(domaine.getPistes()); // rien de saisi = on dame tout
        } else {
            for (String id : s.split("[,; ]+")) {
                ElementDomaine e = domaine.getElement(id.toUpperCase());
                if (e instanceof Piste) {
                    pistes.add((Piste) e);
                } else if (!id.isEmpty()) {
                    vue.afficherErreur("« " + id + " » n'est pas une piste connue : ignorée");
                }
            }
        }
        if (pistes.isEmpty()) {
            vue.afficherErreur("Aucune piste à damer.");
            return;
        }
        try {
            vue.afficherCircuitDamage(postier.calculerCircuit(domaine, garage, pistes));
        } catch (IllegalStateException ex) {
            // arrive si une piste ne peut pas être atteinte depuis le garage
            vue.afficherErreur(ex.getMessage());
        }
    }
}
