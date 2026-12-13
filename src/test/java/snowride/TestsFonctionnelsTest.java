package snowride;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import snowride.controleur.Application;
import snowride.controleur.ControleurAdministrateur;
import snowride.controleur.ControleurGestionnaire;
import snowride.controleur.ControleurUsager;
import snowride.modele.domaine.DomaineSkiable;

import static org.junit.jupiter.api.Assertions.*;
import static snowride.Jeux.p;

// Livrable 4, partie 6 : un scénario par cas d'utilisation, depuis la console (B1 ou poste gestionnaire).
// Source : plan de tests de notre rapport (livrable 4) + documentation JUnit 5
class TestsFonctionnelsTest {

    // Joue un scénario usager depuis la borne B1 (point P1) avec des saisies données.
    // Entrée : d = le domaine skiable
    // Entrée : action = "itineraire", "parcours" ou autre (consultation)
    // Entrée : saisies = les réponses tapées une par une
    // Sortie : tout ce que la console a affiché
    private String usager(DomaineSkiable d, String action, String... saisies) {
        Jeux.VueScript v = new Jeux.VueScript(saisies);
        ControleurUsager c = new ControleurUsager(d, v.vue, p(d, "P1"));
        switch (action) {
            case "itineraire": c.rechercherItineraire(); break;
            case "parcours": c.rechercherParcours(); break;
            default: c.consulterOuverts();
        }
        return v.sortie();
    }

    // Joue un scénario gestionnaire avec des saisies données.
    // Entrée : d = le domaine skiable
    // Entrée : simulation = true pour UC4 (simulation), false pour UC3 (vraie fermeture)
    // Entrée : saisies = les réponses tapées une par une
    // Sortie : tout ce que la console a affiché
    private String gestion(DomaineSkiable d, boolean simulation, String... saisies) {
        Jeux.VueScript v = new Jeux.VueScript(saisies);
        ControleurGestionnaire c = new ControleurGestionnaire(d, v.vue);
        if (simulation) {
            c.analyserFermeture();
        } else {
            c.changerEtat();
        }
        return v.sortie();
    }

    // Test UC1 principal : P2 → P1, durée, tous niveaux → PI2, 270 s, 1500 m
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC1 principal : P2 → P1, durée, tous niveaux → PI2, 270 s, 1500 m")
    void uc1Principal() {
        String out = usager(Jeux.risoul(), "itineraire", "P2", "P1", "1", "n");
        assertTrue(out.contains("PI2 La Forêt"));
        assertTrue(out.contains("(270 s) | 1500 m"));
    }

    // Test UC1 point inconnu : départ « P9 » → message et nouvelle saisie
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC1 point inconnu : départ « P9 » → message et nouvelle saisie")
    void uc1PointInconnu() {
        String out = usager(Jeux.risoul(), "itineraire", "P9", "P2", "P1", "1", "n");
        assertTrue(out.contains("Point inconnu : « P9 »"));
        assertTrue(out.contains("PI2 La Forêt"));
    }

    // Test UC1 aucune solution : P1 → P6 en VERTE seulement → critère bloquant niveau
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC1 aucune solution : P1 → P6 en VERTE seulement → critère bloquant niveau")
    void uc1AucuneSolution() {
        String out = usager(Jeux.risoul(), "itineraire", "P1", "P6", "1", "o", "VERTE", "", "", "");
        assertTrue(out.contains("Aucun itinéraire"));
        assertTrue(out.contains("Critère bloquant : niveau de piste"));
    }

    // Test UC2 principal : boucle depuis P1, 15 min → R1+PI2 (690 s) puis R1+PI1 (852 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC2 principal : boucle depuis P1, 15 min → R1+PI2 (690 s) puis R1+PI1 (852 s)")
    void uc2Principal() {
        String out = usager(Jeux.risoul(), "parcours", "P1", "o", "1", "15", "1", "n");
        assertTrue(out.contains("(690 s)"));
        assertTrue(out.contains("R1 → PI1 (852 s"));
    }

    // Test UC2 aucune boucle exacte : max 10 min → message + boucle la plus proche R1+PI2 (690 s)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC2 aucune boucle exacte : max 10 min → message + boucle la plus proche R1+PI2 (690 s)")
    void uc2AucuneBoucle() {
        String out = usager(Jeux.risoul(), "parcours", "P1", "o", "1", "10", "1", "n");
        assertTrue(out.contains("Aucun parcours possible en 10 min"));
        assertTrue(out.contains("Parcours le plus proche"));
        assertTrue(out.contains("(690 s)"));
    }

    // Test UC3 principal : fermeture de PI2 ; état identique → avertissement
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC3 principal : fermeture de PI2 ; état identique → avertissement")
    void uc3() {
        DomaineSkiable d = Jeux.risoul();
        gestion(d, false, "PI2", "2");
        assertFalse(d.getElement("PI2").estOuvert());
        String out = gestion(d, false, "PI2", "2");
        assertTrue(out.contains("déjà fermé"));
        assertFalse(d.getElement("PI2").estOuvert());
    }

    // Test UC3 fermeture qui isole : PI8 → P6 inaccessible, confirmation demandée
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC3 fermeture qui isole : PI8 → P6 inaccessible, confirmation demandée")
    void uc3Isolement() {
        DomaineSkiable d = Jeux.risoul();
        String out = gestion(d, false, "PI8", "2", "n");
        assertTrue(out.contains("Confirmer la fermeture de PI8"));
        assertTrue(out.contains("reste OUVERT"));
        assertTrue(d.getElement("PI8").estOuvert());
        gestion(d, false, "PI8", "2", "o");
        assertFalse(d.getElement("PI8").estOuvert());
    }

    // Test UC4 : simulation PI8 → P6 inaccessible, PI8 reste ouvert ; PI4 → aucun impact
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC4 : simulation PI8 → P6 inaccessible, PI8 reste ouvert ; PI4 → aucun impact")
    void uc4() {
        DomaineSkiable d = Jeux.risoul();
        String out = gestion(d, true, "PI8");
        assertTrue(out.contains("Points inaccessibles depuis les entrées : P6 (Vars Claux)"));
        assertTrue(d.getElement("PI8").estOuvert());
        assertTrue(gestion(d, true, "PI4").contains("Aucun impact"));
    }

    // Test UC5 : chargement valide (résumé) puis fichier incohérent (rejet)
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC5 : chargement valide (résumé) puis fichier incohérent (rejet)")
    void uc5() {
        Jeux.VueScript v = new Jeux.VueScript(Jeux.RISOUL, Jeux.ERR_FORMAT);
        Application app = new Application(v.vue);
        ControleurAdministrateur a = new ControleurAdministrateur(app, v.vue);
        a.chargerDomaine();
        a.chargerDomaine();
        assertTrue(v.sortie().contains("6 points, 9 pistes, 5 remontées"));
        assertTrue(v.sortie().contains("Chargement refusé"));
        assertEquals(1, app.getDomaines().size());
    }

    // Test UC6 : filtre pistes BLEUE → PI2, PI5, PI7, PI8 ; filtre FERME → aucun élément
    // Entrée : rien
    // Sortie : rien (le test réussit si toutes les vérifications assert... sont vraies)
    @Test
    @DisplayName("UC6 : filtre pistes BLEUE → PI2, PI5, PI7, PI8 ; filtre FERME → aucun élément")
    void uc6() {
        DomaineSkiable d = Jeux.risoul();
        String out = usager(d, "consulter", "3", "BLEUE");
        assertTrue(out.contains("Pistes de niveau [BLEUE] (4)"));
        for (String id : new String[]{"PI2", "PI5", "PI7", "PI8"}) {
            assertTrue(out.contains("  " + id + " "), id);
        }
        assertFalse(out.contains("  PI1 "));
        assertTrue(usager(d, "consulter", "5", "FERME").contains("Aucun élément ne correspond au filtre"));
    }
}
