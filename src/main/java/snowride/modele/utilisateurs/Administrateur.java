package snowride.modele.utilisateurs;

// Administrateur : charge, valide et sauvegarde les domaines, choisit le domaine actif.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Administrateur extends Personnel {

    // Crée un objet Administrateur.
    // Entrée : identifiant = identifiant de connexion
    // Entrée : mdp = mot de passe
    // Sortie : rien (constructeur : il crée l'objet)
    public Administrateur(String identifiant, String mdp) {
        super(identifiant, mdp);
    }

    // Renvoie le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR).
    // Entrée : rien
    // Sortie : le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR)
    @Override
    public String getRole() {
        return "ADMINISTRATEUR";
    }
}
