package snowride.modele.utilisateurs;

// Gestionnaire du domaine : ouvre / ferme les éléments et analyse les impacts.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Gestionnaire extends Personnel {

    // Crée un objet Gestionnaire.
    // Entrée : identifiant = identifiant de connexion
    // Entrée : mdp = mot de passe
    // Sortie : rien (constructeur : il crée l'objet)
    public Gestionnaire(String identifiant, String mdp) {
        super(identifiant, mdp);
    }

    // Renvoie le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR).
    // Entrée : rien
    // Sortie : le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR)
    @Override
    public String getRole() {
        return "GESTIONNAIRE";
    }
}
