package snowride;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.controleur.Application;
import snowride.controleur.ControleurAdministrateur;
import snowride.controleur.ControleurGestionnaire;
import snowride.controleur.ControleurUsager;
import snowride.io.ChargeurDomaine;
import snowride.modele.algorithmes.Criteres;
import snowride.modele.algorithmes.Dijkstra;
import snowride.modele.domaine.DomaineSkiable;
import snowride.modele.domaine.ElementDomaine;
import snowride.modele.domaine.Parametres;
import snowride.modele.resultats.Trajet;

import static org.junit.jupiter.api.Assertions.*;
import static snowride.Jeux.p;

// Livrable 4, partie 5 : tests d'intégration (chaîne de données, MVC, simulation multi-postes).
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
class TestsIntegrationTest {

    // Test TI-01 ChargeurDomaine → DomaineSkiable → Dijkstra → Trajet : P2 → P1
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-01 ChargeurDomaine → DomaineSkiable → Dijkstra → Trajet : P2 → P1")
    void ti01() throws Exception {
        DomaineSkiable d = new ChargeurDomaine(new Parametres()).charger(Jeux.RISOUL);
        Trajet t = new Dijkstra().plusCourtChemin(d, p(d, "P2"), p(d, "P1"), new Criteres()).orElseThrow();
        assertEquals("PI2", t.getResumeEtapes());
        assertEquals(270, t.getDureeTotale(), 1e-6);
        assertEquals(1500, t.getDistanceTotale(), 1e-6);
        assertEquals(0, t.getNbRemontees());
        assertEquals(1, t.getNbDescentes());
    }

    // Test TI-02 Dijkstra → Trajet mêlant pistes et remontées : P1 → P6
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-02 Dijkstra → Trajet mêlant pistes et remontées : P1 → P6")
    void ti02() {
        DomaineSkiable d = Jeux.risoul();
        Trajet t = new Dijkstra().plusCourtChemin(d, p(d, "P1"), p(d, "P6"), new Criteres()).orElseThrow();
        assertEquals("R1 → R3 → PI7 → PI8", t.getResumeEtapes());
        assertEquals(1752, t.getDureeTotale(), 1e-6);
        assertEquals(8300, t.getDistanceTotale(), 1e-6);
        assertEquals(2, t.getNbRemontees());
        assertEquals(2, t.getNbDescentes());
    }

    // Test TI-03 Session → ControleurUsager → Dijkstra → VueConsole (borne B1)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-03 Session → ControleurUsager → Dijkstra → VueConsole (borne B1)")
    void ti03() {
        Jeux.VueScript v = new Jeux.VueScript("1", "3", "P2", "P1", "1", "n", "0", "0");
        Application app = new Application(v.vue);
        app.initialiser("donnees");
        app.boucle();
        String out = v.sortie();
        assertTrue(out.contains("PI2 La Forêt"));
        assertTrue(out.contains("Total : 4 min 30 s (270 s) | 1500 m"));
    }

    // Test TI-04 ControleurUsager → RechercheParcours → VueConsole : boucle depuis P1, 15 min
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-04 ControleurUsager → RechercheParcours → VueConsole : boucle depuis P1, 15 min")
    void ti04() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.VueScript v = new Jeux.VueScript("", "o", "1", "15", "1", "n");
        new ControleurUsager(d, v.vue, p(d, "P1")).rechercherParcours();
        String out = v.sortie();
        assertTrue(out.contains("2 parcours respectent vos contraintes"));
        assertTrue(out.contains("11 min 30 s (690 s)"));
        assertTrue(out.contains("R1 → PI1 (852 s"));
    }

    // Test TI-05 Poste gestionnaire + borne B1 partagent le même domaine
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-05 Poste gestionnaire + borne B1 partagent le même domaine")
    void ti05() {
        Jeux.VueScript v = new Jeux.VueScript(
                "4", "gestion", "gest123", "5", "PI2", "2", "0",   // gestionnaire ferme PI2
                "1", "3", "P2", "P1", "1", "n", "0",              // borne B1 cherche P2 → P1
                "0");
        Application app = new Application(v.vue);
        app.initialiser("donnees");
        app.boucle();
        assertFalse(app.getDomaineActif().getElement("PI2").estOuvert());
        String out = v.sortie();
        String apres = out.substring(out.indexOf("Borne B1"));
        assertTrue(apres.contains("PI1 Les Mélézets"));
        assertTrue(apres.contains("432 s"));
    }

    // Test TI-06 ControleurGestionnaire → AnalyseAccessibilite : confirmation avant de fermer PI8
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-06 ControleurGestionnaire → AnalyseAccessibilite : confirmation avant de fermer PI8")
    void ti06() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.VueScript refus = new Jeux.VueScript("PI8", "2", "n");
        new ControleurGestionnaire(d, refus.vue).changerEtat();
        assertTrue(refus.sortie().contains("P6 (Vars Claux)"));
        assertTrue(d.getElement("PI8").estOuvert());

        Jeux.VueScript accepte = new Jeux.VueScript("PI8", "2", "o");
        new ControleurGestionnaire(d, accepte.vue).changerEtat();
        assertFalse(d.getElement("PI8").estOuvert());
    }

    // Test TI-07 Fermeture sur le poste → recherche sur B1 : « aucun itinéraire » et critère bloquant
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-07 Fermeture sur le poste → recherche sur B1 : « aucun itinéraire » et critère bloquant")
    void ti07() {
        DomaineSkiable d = Jeux.risoul();
        Jeux.fermer(d, "PI8");
        Jeux.VueScript v = new Jeux.VueScript("P1", "P6", "1", "n");
        new ControleurUsager(d, v.vue, null).rechercherItineraire();
        assertTrue(v.sortie().contains("Aucun itinéraire"));
        assertTrue(v.sortie().contains("Critère bloquant : état du domaine"));
        assertTrue(v.sortie().contains("PI8"));
    }

    // Test TI-08 ControleurAdministrateur → ChargeurDomaine → Application : plusieurs domaines
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-08 ControleurAdministrateur → ChargeurDomaine → Application : plusieurs domaines")
    void ti08() {
        Jeux.VueScript v = new Jeux.VueScript(Jeux.RISOUL, Jeux.MINI, "2");
        Application app = new Application(v.vue);
        ControleurAdministrateur admin = new ControleurAdministrateur(app, v.vue);
        admin.chargerDomaine();
        admin.chargerDomaine();
        assertEquals(2, app.getDomaines().size());
        admin.choisirDomaineActif();
        assertEquals("Test mini", app.getDomaineActif().getNom());
        DomaineSkiable d = app.getDomaineActif();
        assertTrue(new Dijkstra().plusCourtChemin(d, p(d, "P3"), p(d, "P1"), new Criteres()).isPresent());
    }

    // Test TI-09 Exception de fichier interceptée par le contrôleur : message, aucun domaine ajouté
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-09 Exception de fichier interceptée par le contrôleur : message, aucun domaine ajouté")
    void ti09() {
        Jeux.VueScript v = new Jeux.VueScript(Jeux.ERR_FORMAT);
        Application app = new Application(v.vue);
        new ControleurAdministrateur(app, v.vue).chargerDomaine();
        String out = v.sortie();
        assertTrue(out.contains(Jeux.ERR_FORMAT));
        assertTrue(out.contains("ligne 19"));
        assertTrue(out.contains("aucun domaine ajouté"));
        assertEquals(0, app.getDomaines().size());
    }

    // Test TI-10 Contrôleurs indépendants de la vue concrète (fausse vue)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("TI-10 Contrôleurs indépendants de la vue concrète (fausse vue)")
    void ti10() {
        DomaineSkiable d = Jeux.risoul();
        FausseVue fv = new FausseVue("P2", "P1", "1", "n");
        new ControleurUsager(d, fv, null).rechercherItineraire();
        assertEquals(1, fv.trajets.size());
        assertEquals("PI2", fv.trajets.get(0).getResumeEtapes());
        assertTrue(fv.appels.contains("afficherTrajet"));
        for (ElementDomaine e : d.getElements()) {
            assertTrue(e.estOuvert()); // le modèle n'est pas modifié
        }
    }
}
