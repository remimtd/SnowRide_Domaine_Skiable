package snowride.modele.utilisateurs;

// Usager anonyme de la station, utilisant une borne interactive.
// Il ne possède pas d'identifiant ni de mot de passe.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class Usager extends Utilisateur {

    // Crée un usager anonyme.
    // Entrée : rien
    // Sortie : rien (constructeur : il crée l'objet)
    public Usager() {
        super("Usager");
    }

    // Renvoie le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR).
    // Entrée : rien
    // Sortie : le rôle (USAGER, GESTIONNAIRE, ADMINISTRATEUR)
    @Override
    public String getRole() {
        return "USAGER";
    }
}
