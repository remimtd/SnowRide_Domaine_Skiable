package snowride.modele.resultats;

import snowride.modele.domaine.Remontee;

// Indicateur de saturation d'une remontée (besoin client ajouté au livrable 3 :
// capacité des remontées et goulots d'étranglement).
// debitDemande = centralité × fréquentation du domaine ;
// tauxSaturation = debitDemande / capacité.
// Source : diagramme de classes de notre rapport + cours de POO Java (héritage, encapsulation)
public class IndicateurSaturation {
    private final Remontee remontee;
    private final double centralite;
    private final double debitDemande;
    private final boolean dansCoupeMinimale;

    // Crée un objet IndicateurSaturation.
    // Entrée : remontee = remontée concernée
    // Entrée : centralite = part des plus courts chemins passant par la remontée (0..1)
    // Entrée : debitDemande = débit estimé en pers/h
    // Entrée : dansCoupeMinimale = true si la remontée appartient à la coupe minimale (goulot structurel)
    // Sortie : rien (constructeur : il crée l'objet)
    public IndicateurSaturation(Remontee remontee, double centralite, double debitDemande, boolean dansCoupeMinimale) {
        this.remontee = remontee;
        this.centralite = centralite;
        this.debitDemande = debitDemande;
        this.dansCoupeMinimale = dansCoupeMinimale;
    }

    // Renvoie la remontée.
    // Entrée : rien
    // Sortie : la remontée
    public Remontee getRemontee() {
        return remontee;
    }

    // Renvoie la centralité (0..1).
    // Entrée : rien
    // Sortie : la centralité (0..1)
    public double getCentralite() {
        return centralite;
    }

    // Renvoie le débit demandé estimé (pers/h).
    // Entrée : rien
    // Sortie : le débit demandé estimé (pers/h)
    public double getDebitDemande() {
        return debitDemande;
    }

    // Renvoie la capacité de la remontée (pers/h).
    // Entrée : rien
    // Sortie : la capacité de la remontée (pers/h)
    public int getCapacite() {
        return remontee.getCapacite();
    }

    // Renvoie le taux de saturation (1.0 = 100 %) ; infini si capacité nulle.
    // Entrée : rien
    // Sortie : le taux de saturation (1.0 = 100 %) ; infini si capacité nulle
    public double getTauxSaturation() {
        if (remontee.getCapacite() == 0) {
            return debitDemande > 0 ? Double.POSITIVE_INFINITY : 0;
        }
        return debitDemande / remontee.getCapacite();
    }

    // Renvoie true si la remontée est saturée (taux > 100 %).
    // Entrée : rien
    // Sortie : true si la remontée est saturée (taux > 100 %)
    public boolean estSaturee() {
        return getTauxSaturation() > 1.0;
    }

    // Renvoie true si la remontée fait partie de la coupe minimale.
    // Entrée : rien
    // Sortie : true si la remontée fait partie de la coupe minimale
    public boolean estDansCoupeMinimale() {
        return dansCoupeMinimale;
    }

    // Renvoie true si la remontée est un goulot (saturée ou dans la coupe minimale).
    // Entrée : rien
    // Sortie : true si la remontée est un goulot (saturée ou dans la coupe minimale)
    public boolean estGoulot() {
        return estSaturee() || dansCoupeMinimale;
    }
}
