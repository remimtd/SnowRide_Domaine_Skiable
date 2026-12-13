package snowride;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.controleur.Application;
import snowride.controleur.ControleurGestionnaire;
import snowride.controleur.ControleurUsager;
import snowride.io.ChargeurDomaine;
import snowride.io.FormatFichierException;
import snowride.modele.algorithmes.AnalyseAccessibilite;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.algorithmes.Dijkstra;
import snowride.modele.algorithmes.RechercheParcours;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.Parametres;
import snowride.modele.domaine.Service;
import snowride.modele.domaine.Troncon;
import snowride.modele.enums.TypeRemontee;
import snowride.modele.resultats.ResultatAccessibilite;
import snowride.modele.resultats.Trajet;

import java.util.EnumSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static snowride.Jeux.p;

// Livrable 4, parties 7 (modification dynamique de l'état) et 8 (cas limites).
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
class TestsEtatEtCasLimitesTest {

    private final Dijkstra dijkstra = new Dijkstra();

    // Raccourci : cherche l'itinéraire le plus rapide entre deux points.
    // Entrée : d = le domaine skiable
    // Entrée : dep = l'identifiant du départ
    // Entrée : arr = l'identifiant de l'arrivée
    // Sortie : le trajet, ou vide s'il n'y en a pas
    private Optional<Trajet> iti(DomaineSkiable d, String dep, String arr) {
        return dijkstra.plusCourtChemin(d, p(d, dep), p(d, arr), new Criteres());
    }

    // ------------------------------------------------------------- 7.1 pistes

    // Test 7.1 fermer PI2 → P2→P1 par PI1 (432 s) ; rouvrir → PI2 (270 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.1 fermer PI2 → P2→P1 par PI1 (432 s) ; rouvrir → PI2 (270 s)")
    void fermerRouvrirPI2() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "PI2");
        Trajet t = iti(d, "P2", "P1").orElseThrow();
        assertEquals("PI1", t.getResumeEtapes());
        assertEquals(1800, t.getDistanceTotale(), 1e-6);
        d.getElement("PI2").ouvrir();
        assertEquals(270, iti(d, "P2", "P1").orElseThrow().getDureeTotale(), 1e-6);
    }

    // Test 7.1 fermer PI1 et PI2 → contournement R2 + PI4 (660 s, 3700 m)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.1 fermer PI1 et PI2 → contournement R2 + PI4 (660 s, 3700 m)")
    void contournement() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "PI1", "PI2");
        Trajet t = iti(d, "P2", "P1").orElseThrow();
        assertEquals("R2 → PI4", t.getResumeEtapes());
        assertEquals(660, t.getDureeTotale(), 1e-6);
        assertEquals(3700, t.getDistanceTotale(), 1e-6);
    }

    // Test 7.1 fermer PI1, PI2 et PI4 → aucun itinéraire P2 → P1
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.1 fermer PI1, PI2 et PI4 → aucun itinéraire P2 → P1")
    void plusAucunePiste() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "PI1", "PI2", "PI4");
        assertTrue(iti(d, "P2", "P1").isEmpty());
    }

    // Test 7.1 fermer PI8 puis la rouvrir : P1 → P6 impossible puis 1752 s
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.1 fermer PI8 puis la rouvrir : P1 → P6 impossible puis 1752 s")
    void fermerRouvrirPI8() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "PI8");
        assertTrue(iti(d, "P1", "P6").isEmpty());
        d.getElement("PI8").ouvrir();
        assertEquals(1752, iti(d, "P1", "P6").orElseThrow().getDureeTotale(), 1e-6);
    }

    // Test 7.1 fermer PI2 → une seule boucle depuis P1 en 15 min : R1 + PI1 (852 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.1 fermer PI2 → une seule boucle depuis P1 en 15 min : R1 + PI1 (852 s)")
    void boucleSansPI2() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "PI2");
        RechercheParcours rp = new RechercheParcours();
        Trajet t = rp.chercher(d, p(d, "P1"), new Criteres().setDureeMax(900), true, 1).orElseThrow();
        assertEquals("R1 → PI1", t.getResumeEtapes());
        assertEquals(852, t.getDureeTotale(), 1e-6);
        assertEquals(1, rp.getSolutions().size());
    }

    // ---------------------------------------------------------- 7.2 remontées

    // Test 7.2 fermer R1 → P2..P6 inaccessibles et aucun itinéraire P1 → P2
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.2 fermer R1 → P2..P6 inaccessibles et aucun itinéraire P1 → P2")
    void fermerR1() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "R1");
        ResultatAccessibilite r = new AnalyseAccessibilite().analyser(d);
        assertEquals(Set.of(p(d, "P2"), p(d, "P3"), p(d, "P4"), p(d, "P5"), p(d, "P6")), r.getInaccessibles());
        assertTrue(iti(d, "P1", "P2").isEmpty());
    }

    // Test 7.2 fermer R3 → P4, P5, P6 inaccessibles ; P3 reste accessible
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.2 fermer R3 → P4, P5, P6 inaccessibles ; P3 reste accessible")
    void fermerR3() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "R3");
        ResultatAccessibilite r = new AnalyseAccessibilite().analyser(d);
        assertEquals(Set.of(p(d, "P4"), p(d, "P5"), p(d, "P6")), r.getInaccessibles());
    }

    // Test 7.2 fermer R2 → P2 → P3 passe de 300 s à R3 + PI5 = 522 s
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.2 fermer R2 → P2 → P3 passe de 300 s à R3 + PI5 = 522 s")
    void fermerR2() {
        DomaineSkiable d = Jeux.risoul();
        assertEquals(300, iti(d, "P2", "P3").orElseThrow().getDureeTotale(), 1e-6);
        Jeux.fermer(d, "R2");
        Trajet t = iti(d, "P2", "P3").orElseThrow();
        assertEquals("R3 → PI5", t.getResumeEtapes());
        assertEquals(522, t.getDureeTotale(), 1e-6);
    }

    // Test 7.2 fermer R5 → P1 → P6 inchangé (1752 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.2 fermer R5 → P1 → P6 inchangé (1752 s)")
    void fermerR5() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "R5");
        assertEquals("R1 → R3 → PI7 → PI8", iti(d, "P1", "P6").orElseThrow().getResumeEtapes());
    }

    // ----------------------------------------------------------- 7.3 services

    // Test 7.3 fermer les services : consultation modifiée, itinéraires inchangés
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("7.3 fermer les services : consultation modifiée, itinéraires inchangés")
    void services() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "S1");
        assertFalse(d.getElement("S1").estOuvert());
        assertTrue(d.getElement("S2").estOuvert());
        Jeux.fermer(d, "S2", "S3", "S4");
        for (Service s : d.getServices()) {
            assertFalse(s.estOuvert());
        }
        assertEquals(1752, iti(d, "P1", "P6").orElseThrow().getDureeTotale(), 1e-6);
        d.getElement("S3").ouvrir();
        assertTrue(d.getElement("S3").estOuvert());
    }

    // ------------------------------------------------------ 8.1 aucune solution

    // Test 8.1 type de remontée interdit : P1 → P2 en TELESKI seulement → critère type
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.1 type de remontée interdit : P1 → P2 en TELESKI seulement → critère type")
    void typeInterdit() {
        DomaineSkiable d = Jeux.risoul();
        Criteres c = new Criteres().setTypesRemontees(EnumSet.of(TypeRemontee.TELESKI));
        assertTrue(dijkstra.plusCourtChemin(d, p(d, "P1"), p(d, "P2"), c).isEmpty());
        assertTrue(dijkstra.diagnostiquer(d, p(d, "P1"), p(d, "P2"), c).startsWith("type de remontée"));
    }

    // Test 8.1 tout est fermé → aucun itinéraire P2 → P1
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.1 tout est fermé → aucun itinéraire P2 → P1")
    void toutFerme() {
        DomaineSkiable d = Jeux.risoul();
        for (Troncon t : d.getTroncons()) {
            t.fermer();
        }
        assertTrue(iti(d, "P2", "P1").isEmpty());
    }

    // Test 8.1 boucle impossible depuis P6 en 15 min → plus proche : R5 + PI8 (1200 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.1 boucle impossible depuis P6 en 15 min → plus proche : R5 + PI8 (1200 s)")
    void boucleP6() {
        DomaineSkiable d = Jeux.risoul();
        RechercheParcours rp = new RechercheParcours();
        Criteres c = new Criteres().setDureeMax(900);
        assertTrue(rp.chercher(d, p(d, "P6"), c, true, 1).isEmpty());
        Trajet proche = rp.chercherPlusProche(d, p(d, "P6"), c, true, 1).orElseThrow();
        assertEquals("R5 → PI8", proche.getResumeEtapes());
        assertEquals(1200, proche.getDureeTotale(), 1e-6);
    }

    // --------------------------------------------------------- 8.2 cas limites

    // Test 8.2 départ = arrivée → trajet vide (0 s, 0 m)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.2 départ = arrivée → trajet vide (0 s, 0 m)")
    void departEgalArrivee() {
        DomaineSkiable d = Jeux.risoul();
        Trajet t = iti(d, "P2", "P2").orElseThrow();
        assertTrue(t.getEtapes().isEmpty());
        assertEquals(0, t.getDureeTotale());
        assertEquals(0, t.getDistanceTotale());
    }

    // Test 8.2 durée max 0 → aucun parcours, message explicite
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.2 durée max 0 → aucun parcours, message explicite")
    void dureeNulle() {
        DomaineSkiable d = Jeux.risoul();
        assertTrue(new RechercheParcours().chercher(d, p(d, "P1"), new Criteres().setDureeMax(0), true, 1).isEmpty());
        Jeux.VueScript v = new Jeux.VueScript("", "o", "1", "0", "1", "n");
        new ControleurUsager(d, v.vue, p(d, "P1")).rechercherParcours();
        assertTrue(v.sortie().contains("Aucun parcours possible en 0 min"));
    }

    // Test 8.2 fermeture d'un élément inexistant « PI11 » → « élément inconnu »
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.2 fermeture d'un élément inexistant « PI11 » → « élément inconnu »")
    void elementInconnu() {
        Jeux.VueScript v = new Jeux.VueScript("PI11");
        new ControleurGestionnaire(Jeux.risoul(), v.vue).changerEtat();
        assertTrue(v.sortie().contains("Élément inconnu"));
    }

    // -------------------------------------------------------- 8.3 saisies invalides

    // Test 8.3 choix hors menu « 99 », texte « abc », saisie vide → redemandés
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.3 choix hors menu « 99 », texte « abc », saisie vide → redemandés")
    void saisiesInvalides() {
        Jeux.VueScript v = new Jeux.VueScript("99", "abc", "", "0");
        Application app = new Application(v.vue);
        app.initialiser("donnees");
        app.boucle();
        String out = v.sortie();
        assertTrue(out.contains("Choix hors menu : 99"));
        assertTrue(out.contains("« abc » n'est pas un nombre"));
        assertTrue(out.contains("Au revoir"));
    }

    // ------------------------------------------- 8.4 données erronées ou incohérentes

    // Vérifie que le chargement du fichier lance bien une FormatFichierException.
    // Entrée : chemin = le fichier à charger
    // Sortie : l'exception lancée
    private FormatFichierException rejet(String chemin) {
        return assertThrows(FormatFichierException.class, () -> new ChargeurDomaine(new Parametres()).charger(chemin));
    }

    // Test 8.4 fichier absent → « fichier introuvable », le programme continue
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.4 fichier absent → « fichier introuvable », le programme continue")
    void fichierAbsent() {
        assertTrue(rejet("inconnu.txt").getMessage().contains("fichier introuvable"));
    }

    // Test 8.4 fichier vide → rejet avec message clair
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.4 fichier vide → rejet avec message clair")
    void fichierVide() {
        assertTrue(rejet(Jeux.ERR_VIDE).getMessage().contains("fichier vide"));
    }

    // Test 8.4 domaine sans entrée → message d'erreur clair
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.4 domaine sans entrée → message d'erreur clair")
    void sansEntree() {
        assertTrue(rejet(Jeux.ERR_SANS_ENTREE).getMessage().contains("au moins une entrée"));
    }

    // Test 8.4 mauvais mot de passe gestionnaire → accès refusé
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("8.4 mauvais mot de passe gestionnaire → accès refusé")
    void mauvaisMotDePasse() {
        Jeux.VueScript v = new Jeux.VueScript("4", "gestion", "faux", "0");
        Application app = new Application(v.vue);
        app.initialiser("donnees");
        assertNull(app.connecter("gestion", "faux"));
        app.boucle();
        assertTrue(v.sortie().contains("Accès refusé"));
    }
}
