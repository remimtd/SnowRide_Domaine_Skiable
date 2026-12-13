package snowride.io;

// Notre propre exception, levée quand un fichier de données pose problème :
// fichier absent, ligne mal écrite, valeur incohérente...
// En plus du message, elle garde le nom du fichier et le numéro de ligne,
// pour pouvoir afficher exactement où est l'erreur.
// Dès qu'elle est levée, le chargement est annulé (pas de domaine à moitié chargé).
// on hérite de Exception (et pas RuntimeException) : c'est une exception "vérifiée",
// donc Java oblige à la gérer avec un try/catch, on ne peut pas l'oublier
// Source : format de fichier défini dans notre rapport + documentation Java (java.nio.file.Files)
public class FormatFichierException extends Exception {
    // Numéro de version, demandé par Java pour les classes sérialisables (comme toutes les exceptions).
    private static final long serialVersionUID = 1L;

    // Chemin du fichier où il y a l'erreur.
    private final String fichier;
    // Numéro de la ligne fautive (0 si l'erreur concerne tout le fichier, ex. fichier introuvable).
    private final int ligne;

    // Crée l'exception.
    // Entrée : fichier = chemin du fichier concerné
    // Entrée : ligne = numéro de ligne (0 si l'erreur concerne le fichier entier)
    // Entrée : message = explication de l'erreur
    // Sortie : rien (constructeur : il crée l'objet)
    public FormatFichierException(String fichier, int ligne, String message) {
        super(message); // le message est géré par la classe mère Exception (récupérable avec getMessage())
        this.fichier = fichier;
        this.ligne = ligne;
    }

    // Renvoie le chemin du fichier concerné.
    // Entrée : rien
    // Sortie : le chemin du fichier
    public String getFichier() {
        return fichier;
    }

    // Renvoie le numéro de la ligne fautive.
    // Entrée : rien
    // Sortie : le numéro de ligne (0 = tout le fichier)
    public int getLigne() {
        return ligne;
    }

    // Construit un message complet à afficher à l'utilisateur,
    // par exemple : « Erreur dans test.txt (ligne 19) : champ n°9 vide ».
    // Entrée : rien
    // Sortie : le message avec le fichier, la ligne et l'explication
    public String getMessageComplet() {
        // on n'affiche la ligne que si elle est connue (ligne > 0)
        return "Erreur dans " + fichier + (ligne > 0 ? " (ligne " + ligne + ")" : "") + " : " + getMessage();
    }
}
