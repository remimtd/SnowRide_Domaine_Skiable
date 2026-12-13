package snowride.vue;

import snowride.modele.domaine.ElementDomaine;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;

import java.util.List;

// Interface de la vue (le "V" du MVC).
// Elle liste tout ce qu'une vue doit savoir faire : afficher des choses et lire des saisies.
// Les contrôleurs ne connaissent que cette interface, pas la classe concrète.
// Du coup, pour changer d'affichage (par exemple passer à une interface graphique),
// il suffit d'écrire une nouvelle classe qui implémente Vue : on ne touche ni au modèle ni aux contrôleurs.
// Exemples dans le projet : VueConsole (la console) et FausseVue (utilisée dans les tests).
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public interface Vue {

    // ---------- menus et saisies ----------

    // Affiche un menu avec des options numérotées à partir de 1 (le 0 sert toujours à revenir en arrière).
    // Entrée : titre = titre du menu
    // Entrée : options = texte de chaque option
    // Sortie : rien
    void afficherMenu(String titre, List<String> options);

    // Lit un nombre entier tapé par l'utilisateur.
    // L'implémentation doit redemander tant que ce n'est pas un nombre.
    // Entrée : rien
    // Sortie : le nombre saisi
    int lireChoix();

    // Pose une question et renvoie la réponse de l'utilisateur.
    // Entrée : question = la question à afficher
    // Sortie : la réponse (peut être vide si l'utilisateur appuie juste sur Entrée)
    String lireTexte(String question);

    // ---------- affichage des résultats des algorithmes ----------

    // Affiche un trajet : les étapes, la durée et la distance totales (UC1 et UC2).
    // Entrée : t = le trajet à afficher
    // Sortie : rien
    void afficherTrajet(Trajet t);

    // Affiche le résultat d'une analyse d'accessibilité : points inaccessibles, zones touchées... (UC4).
    // Entrée : r = le résultat de l'analyse
    // Sortie : rien
    void afficherAccessibilite(ResultatAccessibilite r);

    // Affiche les indicateurs de saturation des remontées (extension).
    // Entrée : l = la liste des indicateurs, un par remontée
    // Sortie : rien
    void afficherIndicateurs(List<IndicateurSaturation> l);

    // Affiche une liste d'éléments du domaine (pistes, remontées ou services) sous forme de tableau (UC6).
    // "? extends ElementDomaine" permet de passer une List de Piste, de Remontee, etc.
    // Entrée : titre = titre de la liste
    // Entrée : elements = les éléments à afficher
    // Sortie : rien
    void afficherElements(String titre, List<? extends ElementDomaine> elements);

    // Affiche la tournée de damage (extension).
    // Entrée : c = le circuit calculé
    // Sortie : rien
    void afficherCircuitDamage(CircuitDamage c);

    // ---------- messages ----------

    // Affiche un message d'information.
    // Entrée : msg = le message
    // Sortie : rien
    void afficherMessage(String msg);

    // Affiche un message d'erreur.
    // Entrée : msg = le message
    // Sortie : rien
    void afficherErreur(String msg);
}
