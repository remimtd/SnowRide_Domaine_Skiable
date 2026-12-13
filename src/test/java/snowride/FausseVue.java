package snowride;

import snowride.modele.domaine.ElementDomaine;
import snowride.modele.resultats.CircuitDamage;
import snowride.modele.resultats.IndicateurSaturation;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;
import snowride.vue.FinSaisieException;
import snowride.vue.Vue;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

// Fausse vue (TI-10) : implémente Vue sans console, rejoue des saisies et
// enregistre les appels. Prouve que contrôleurs et modèle ne dépendent que de l'interface.
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
public class FausseVue implements Vue {
    private final Deque<String> saisies;
    public final List<String> appels = new ArrayList<>();
    public final List<Trajet> trajets = new ArrayList<>();
    public final List<String> messages = new ArrayList<>();

    // Crée la fausse vue avec les réponses qu'elle donnera une par une.
    // Entrée : saisies = réponses successives
    // Sortie : rien (constructeur : il crée l'objet)
    public FausseVue(String... saisies) {
        this.saisies = new ArrayDeque<>(Arrays.asList(saisies));
    }

    // Donne la prochaine réponse ; s'il n'y en a plus, on lance FinSaisieException comme le ferait la console.
    // Entrée : rien
    // Sortie : la prochaine réponse
    private String suivante() {
        if (saisies.isEmpty()) {
            throw new FinSaisieException();
        }
        return saisies.poll();
    }

    // Affiche un menu avec des options numérotées à partir de 1 (le 0 sert toujours à revenir en arrière).
    // Entrée : titre = titre du menu
    // Entrée : options = texte de chaque option
    // Sortie : rien
    @Override
    public void afficherMenu(String titre, List<String> options) {
        appels.add("afficherMenu");
    }

    // Lit un nombre entier tapé par l'utilisateur.
    // L'implémentation doit redemander tant que ce n'est pas un nombre.
    // Entrée : rien
    // Sortie : le nombre saisi
    @Override
    public int lireChoix() {
        appels.add("lireChoix");
        return Integer.parseInt(suivante());
    }

    // Pose une question et renvoie la réponse de l'utilisateur.
    // Entrée : question = la question à afficher
    // Sortie : la réponse (peut être vide si l'utilisateur appuie juste sur Entrée)
    @Override
    public String lireTexte(String question) {
        appels.add("lireTexte");
        return suivante();
    }

    // Affiche un trajet : les étapes, la durée et la distance totales (UC1 et UC2).
    // Entrée : t = le trajet à afficher
    // Sortie : rien
    @Override
    public void afficherTrajet(Trajet t) {
        appels.add("afficherTrajet");
        trajets.add(t);
    }

    // Affiche le résultat d'une analyse d'accessibilité : points inaccessibles, zones touchées... (UC4).
    // Entrée : r = le résultat de l'analyse
    // Sortie : rien
    @Override
    public void afficherAccessibilite(ResultatAccessibilite r) {
        appels.add("afficherAccessibilite");
    }

    // Affiche les indicateurs de saturation des remontées (extension).
    // Entrée : l = la liste des indicateurs, un par remontée
    // Sortie : rien
    @Override
    public void afficherIndicateurs(List<IndicateurSaturation> l) {
        appels.add("afficherIndicateurs");
    }

    // Affiche une liste d'éléments du domaine (pistes, remontées ou services) sous forme de tableau (UC6).
    // "? extends ElementDomaine" permet de passer une List de Piste, de Remontee, etc.
    // Entrée : titre = titre de la liste
    // Entrée : elements = les éléments à afficher
    // Sortie : rien
    @Override
    public void afficherElements(String titre, List<? extends ElementDomaine> elements) {
        appels.add("afficherElements");
    }

    // Affiche la tournée de damage (extension).
    // Entrée : c = le circuit calculé
    // Sortie : rien
    @Override
    public void afficherCircuitDamage(CircuitDamage c) {
        appels.add("afficherCircuitDamage");
    }

    // Affiche un message d'information.
    // Entrée : msg = le message
    // Sortie : rien
    @Override
    public void afficherMessage(String msg) {
        appels.add("afficherMessage");
        messages.add(msg);
    }

    // Affiche un message d'erreur.
    // Entrée : msg = le message
    // Sortie : rien
    @Override
    public void afficherErreur(String msg) {
        appels.add("afficherErreur");
        messages.add(msg);
    }
}
