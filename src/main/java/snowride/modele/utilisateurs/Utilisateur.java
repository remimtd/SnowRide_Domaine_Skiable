package snowride.modele.utilisateurs;

// Utilisateur de l'application. Tous les profils peuvent effectuer une recherche.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public abstract class Utilisateur {
    // Nom affiché.
    protected final String nom;

    // Crée un utilisateur avec le nom qui sera affiché.
    // Entrée : nom = nom affiché
    // Sortie : rien (constructeur : il crée l'objet)
    protected Utilisateur(String nom) {
        this.nom = nom;
    }

    // Renvoie le nom affiché.
    // Entrée : rien
    // Sortie : le nom affiché
    public String getNom() {
        return nom;
    }

    // Renvoie le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR).
    // Entrée : rien
    // Sortie : le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR)
    public abstract String getRole();

    // Texte lisible des critères, affiché à l'usager avec le résultat de sa recherche.
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return nom + " [" + getRole() + "]";
    }
}
