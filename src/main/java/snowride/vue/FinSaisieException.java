package snowride.vue;

// Exception lancée quand il n'y a plus rien à lire au clavier
// (l'utilisateur a fait Ctrl+D, ou un fichier de test est arrivé à la fin).
// Sans elle, le programme redemanderait une saisie à l'infini.
// Elle remonte jusqu'au main, qui l'attrape et quitte proprement.
// on hérite de RuntimeException (exception "non vérifiée") : pas besoin de mettre des throws partout,
// elle peut traverser tous les menus et contrôleurs jusqu'au main sans alourdir le code
// Source : cas d'utilisation (UC) de notre rapport + cours de POO Java (modèle MVC)
public class FinSaisieException extends RuntimeException {
    // Numéro de version demandé par Java pour les classes sérialisables (comme toutes les exceptions).
    private static final long serialVersionUID = 1L;

    // Crée l'exception avec un message fixe.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public FinSaisieException() {
        super("Fin de la saisie");
    }
}
