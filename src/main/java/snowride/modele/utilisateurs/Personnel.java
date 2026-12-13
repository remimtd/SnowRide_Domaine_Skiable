package snowride.modele.utilisateurs;

// Membre du personnel de la station : seul profil possédant un identifiant
// et un mot de passe (chargés depuis comptes.txt).
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public abstract class Personnel extends Utilisateur {
    private final String identifiant;
    private final String mdp;

    // Crée un objet Personnel.
    // Entrée : identifiant = identifiant de connexion
    // Entrée : mdp = mot de passe
    // Sortie : rien (constructeur : il crée l'objet)
    protected Personnel(String identifiant, String mdp) {
        super(identifiant);
        this.identifiant = identifiant;
        this.mdp = mdp;
    }

    // Vérifie le mot de passe saisi.
    // Entrée : m = mot de passe saisi
    // Sortie : true si le mot de passe est correct
    public boolean verifierMDP(String m) {
        return mdp.equals(m);
    }

    // Renvoie l'identifiant de connexion.
    // Entrée : rien
    // Sortie : l'identifiant de connexion
    public String getIdentifiant() {
        return identifiant;
    }

    // Réservé à la sauvegarde des comptes.
    // Entrée : rien
    // Sortie : le mot de passe
    String getMdp() {
        return mdp;
    }
}
