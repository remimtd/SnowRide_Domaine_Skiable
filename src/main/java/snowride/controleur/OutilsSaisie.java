package snowride.controleur;

import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Point;
import snowride.vue.Vue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

// Classe outil pour les saisies de l'utilisateur, utilisée par tous les contrôleurs.
// Le principe est toujours le même : on redemande tant que la saisie n'est pas valide
// (choix hors menu, texte au lieu d'un nombre, point qui n'existe pas...).
// Ça correspond aux cas limites "saisies invalides" (partie 8.3 du plan de tests).
// Elle passe par la Vue pour lire et afficher, donc elle ne dépend pas de la console.
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class OutilsSaisie {
    private final Vue vue;

    // Crée l'outil.
    // Entrée : vue = la vue utilisée pour lire les saisies et afficher les erreurs
    // Sortie : rien (constructeur : il crée l'objet)
    public OutilsSaisie(Vue vue) {
        this.vue = vue;
    }

    // Affiche un menu et redemande jusqu'à avoir un choix valide.
    // Entrée : titre = titre du menu
    // Entrée : options = les options (numérotées de 1 à n)
    // Sortie : le choix, entre 0 (retour) et n
    public int choisir(String titre, List<String> options) {
        // boucle infinie : on ne sort qu'avec un return quand le choix est bon
        while (true) {
            vue.afficherMenu(titre, options);
            int c = vue.lireChoix(); // la vue s'occupe déjà de redemander si ce n'est pas un nombre
            if (c >= 0 && c <= options.size()) {
                return c;
            }
            vue.afficherErreur("Choix hors menu : " + c + " (entre 0 et " + options.size() + ")");
        }
    }

    // Demande l'identifiant d'un point qui existe dans le domaine.
    // Entrée : d = le domaine
    // Entrée : question = la question à afficher
    // Entrée : defaut = point proposé si l'utilisateur appuie juste sur Entrée (peut être null)
    // Sortie : le point choisi, ou null si l'utilisateur tape "q" pour annuler
    public Point lirePoint(DomaineSkiable d, String question, Point defaut) {
        while (true) {
            // si un point par défaut existe, on l'affiche entre crochets, ex. "Point de départ [P1]"
            String s = vue.lireTexte(question + (defaut != null ? " [" + defaut.getId() + "]" : "") + " (q = annuler) :");
            if (s.equalsIgnoreCase("q")) {
                return null; // annulation
            }
            if (s.isEmpty()) {
                if (defaut != null) {
                    return defaut;
                }
                continue; // saisie vide et pas de valeur par défaut : on redemande
            }
            Point p = d.getPoint(s);
            if (p == null) {
                p = d.getPoint(s.toUpperCase()); // pour accepter "p1" au lieu de "P1"
            }
            if (p != null) {
                return p;
            }
            // point inconnu : on rappelle la liste des points possibles pour aider
            vue.afficherErreur("Point inconnu : « " + s + " ». Points disponibles : " + listePoints(d));
        }
    }

    // Construit la liste des points du domaine sous forme de texte, ex. "P1 (Risoul 1850), P2 (Peyrefolle)".
    // Entrée : d = le domaine
    // Sortie : la liste lisible des points
    public String listePoints(DomaineSkiable d) {
        List<String> l = new ArrayList<>();
        for (Point p : d.getPoints()) {
            l.add(p.toString());
        }
        return String.join(", ", l);
    }

    // Demande un nombre entier compris entre min et max.
    // Entrée : question = la question
    // Entrée : min = valeur minimale acceptée
    // Entrée : max = valeur maximale acceptée
    // Entrée : defaut = valeur si la saisie est vide (null = l'utilisateur doit obligatoirement répondre)
    // Sortie : l'entier saisi
    public Integer lireEntier(String question, int min, int max, Integer defaut) {
        while (true) {
            String s = vue.lireTexte(question + (defaut != null ? " [" + defaut + "]" : "") + " :");
            if (s.isEmpty()) {
                if (defaut != null) {
                    return defaut;
                }
                continue;
            }
            try {
                int v = Integer.parseInt(s); // lance une exception si ce n'est pas un nombre
                if (v >= min && v <= max) {
                    return v;
                }
                vue.afficherErreur("Valeur hors limites (" + min + " à " + max + ")");
            } catch (NumberFormatException e) {
                vue.afficherErreur("« " + s + " » n'est pas un nombre entier");
            }
        }
    }

    // Même chose que lireEntier, mais la réponse est facultative.
    // On renvoie un Integer (et pas un int) justement pour pouvoir renvoyer null.
    // Entrée : question = la question
    // Entrée : min = minimum
    // Entrée : max = maximum
    // Sortie : l'entier saisi, ou null si l'utilisateur n'a rien tapé
    public Integer lireEntierFacultatif(String question, int min, int max) {
        while (true) {
            String s = vue.lireTexte(question + " (vide = aucun) :");
            if (s.isEmpty()) {
                return null;
            }
            try {
                int v = Integer.parseInt(s);
                if (v >= min && v <= max) {
                    return v;
                }
                vue.afficherErreur("Valeur hors limites (" + min + " à " + max + ")");
            } catch (NumberFormatException e) {
                vue.afficherErreur("« " + s + " » n'est pas un nombre entier");
            }
        }
    }

    // Demande une ou plusieurs valeurs d'un enum, séparées par des virgules (ex. "VERTE,BLEUE").
    // Méthode générique : elle marche pour Niveau, TypeRemontee, Etat...
    // Entrée : question = la question
    // Entrée : classe = la classe de l'enum (ex. Niveau.class)
    // Sortie : les valeurs saisies (ensemble vide = toutes les valeurs sont autorisées)
    public <E extends Enum<E>> Set<E> lireEnums(String question, Class<E> classe) {
        // on construit la liste des valeurs possibles pour l'afficher dans la question
        StringBuilder possibles = new StringBuilder();
        for (E c : classe.getEnumConstants()) {
            possibles.append(possibles.length() == 0 ? "" : ",").append(c.name());
        }
        while (true) {
            String s = vue.lireTexte(question + " (" + possibles + " ; vide = tous) :");
            Set<E> res = EnumSet.noneOf(classe);
            if (s.isEmpty()) {
                return res;
            }
            boolean ok = true;
            // on accepte les virgules, les ; et les espaces comme séparateurs
            for (String morceau : s.split("[,; ]+")) {
                if (morceau.isEmpty()) {
                    continue;
                }
                try {
                    res.add(Enum.valueOf(classe, sansAccent(morceau)));
                } catch (IllegalArgumentException e) {
                    // valeur qui n'existe pas dans l'enum
                    vue.afficherErreur("Valeur inconnue : « " + morceau + " »");
                    ok = false;
                }
            }
            // s'il y a eu au moins une erreur, on redemande toute la liste
            if (ok) {
                return res;
            }
        }
    }

    // Pose une question oui/non.
    // Entrée : question = la question
    // Sortie : true si l'utilisateur répond oui
    public boolean confirmer(String question) {
        while (true) {
            String s = vue.lireTexte(question + " (o/n) :").toLowerCase();
            if (s.equals("o") || s.equals("oui")) {
                return true;
            }
            if (s.equals("n") || s.equals("non")) {
                return false;
            }
            vue.afficherErreur("Répondez par o ou n");
        }
    }

    // Enlève les accents et met en majuscules (ex. "fermé" → "FERME") pour trouver la valeur de l'enum.
    // Entrée : s = le texte saisi
    // Sortie : le texte sans accents, en majuscules
    private static String sansAccent(String s) {
        return java.text.Normalizer.normalize(s.trim(), java.text.Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").toUpperCase().replace('-', '_');
    }
}
