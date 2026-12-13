package snowride.modele.domaine;

import snowride.modele.enums.Etat;

// Élément du domaine qu'un gestionnaire peut ouvrir ou fermer : piste, remontée ou service.
// Classe abstraite : on ne crée jamais un "ElementDomaine" tout seul, seulement ses sous-classes.
// Elle regroupe ce qu'elles ont en commun (identifiant, nom, état) pour ne pas le réécrire 3 fois.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public abstract class ElementDomaine {
    // protected : les sous-classes (Troncon, Service...) peuvent y accéder directement
    // Identifiant unique dans le domaine.
    protected final String id;
    // Nom lisible.
    protected final String nom;
    // État actuel (OUVERT / FERME). Pas final car il change quand on ouvre/ferme.
    protected Etat etat;

    // Constructeur, appelé par les sous-classes avec super(...).
    // Il est protected car la classe est abstraite.
    // Entrée : id = l'identifiant unique
    // Entrée : nom = le nom lisible
    // Entrée : etat = l'état de départ
    // Sortie : rien (constructeur : il crée l'objet)
    protected ElementDomaine(String id, String nom, Etat etat) {
        this.id = id;
        this.nom = nom;
        this.etat = etat;
    }

    // Ouvre l'élément.
    // Entrée : rien
    // Sortie : rien
    public void ouvrir() {
        etat = Etat.OUVERT;
    }

    // Ferme l'élément.
    // Entrée : rien
    // Sortie : rien
    public void fermer() {
        etat = Etat.FERME;
    }

    // Indique si l'élément est ouvert.
    // Entrée : rien
    // Sortie : true si l'élément est ouvert
    public boolean estOuvert() {
        return etat == Etat.OUVERT; // == marche pour comparer des enums
    }

    // Renvoie l'identifiant.
    // Entrée : rien
    // Sortie : l'identifiant
    public String getId() {
        return id;
    }

    // Renvoie le nom.
    // Entrée : rien
    // Sortie : le nom
    public String getNom() {
        return nom;
    }

    // Renvoie l'état actuel.
    // Entrée : rien
    // Sortie : l'état actuel
    public Etat getEtat() {
        return etat;
    }

    // Change l'état.
    // Entrée : etat = le nouvel état
    // Sortie : rien
    public void setEtat(Etat etat) {
        this.etat = etat;
    }

    // Renvoie la catégorie de l'élément (Piste, Remontée, Service).
    // Méthode abstraite : chaque sous-classe est obligée de l'écrire.
    // Entrée : rien
    // Sortie : la catégorie
    public abstract String getCategorie();

    // Affichage du type "identifiant (nom)", ex. "PI2 (nom de la piste)".
    // Entrée : rien
    // Sortie : le texte
    @Override
    public String toString() {
        return id + " (" + nom + ")";
    }
}
