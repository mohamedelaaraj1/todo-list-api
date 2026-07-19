package com.mohamedelaaraj.todo;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * <h2>Tests d'integration de l'API</h2>
 *
 * <p>Ces tests traversent toute la chaine : filtre JWT, controleur, validation,
 * service, JPA et base de donnees. Ils verifient le comportement reel de
 * l'application, pas des composants isoles.</p>
 *
 * <h3>Isolation des tests</h3>
 * <p>Une base H2 <b>en memoire</b> distincte est utilisee, declaree via
 * {@code @TestPropertySource}. Les tests n'affectent donc jamais le fichier de
 * donnees de developpement.</p>
 *
 * <p>{@code @Transactional} sur la classe provoque un rollback automatique
 * apres chaque test : chacun repart d'une base propre, sans nettoyage manuel.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
@TestPropertySource(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop",
        "app.jwt.secret=secret-de-test-suffisamment-long-pour-hs256-ok",
        "app.jwt.expiration-seconds=3600"
})
@DisplayName("API de gestion de taches")
class TodoApiTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    /** Jeton du premier utilisateur, regenere avant chaque test. */
    private String tokenA;

    /** Jeton d'un second utilisateur, pour verifier l'isolation des donnees. */
    private String tokenB;

    /**
     * Cree deux comptes distincts avant chaque test.
     *
     * @throws Exception si une requete echoue
     */
    @BeforeEach
    void setUp() throws Exception {
        tokenA = register("alice@example.com", "motdepasse123", "Alice");
        tokenB = register("bob@example.com", "motdepasse123", "Bob");
    }

    @Nested
    @DisplayName("Authentification")
    class Authentication {

        @Test
        @DisplayName("inscrit un utilisateur et retourne un jeton")
        void registersUser() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"nouveau@example.com","password":"motdepasse123","displayName":"Nouveau"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.token").exists())
                    .andExpect(jsonPath("$.tokenType").value("Bearer"))
                    .andExpect(jsonPath("$.email").value("nouveau@example.com"));
        }

        @Test
        @DisplayName("normalise l'email en minuscules")
        void normalizesEmail() throws Exception {
            // Sans normalisation, "Test@X.com" et "test@x.com" creeraient deux
            // comptes distincts, ce qui derouterait les utilisateurs.
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"MAJUSCULE@Example.COM","password":"motdepasse123","displayName":"Test"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.email").value("majuscule@example.com"));
        }

        @Test
        @DisplayName("refuse un email deja utilise")
        void rejectsDuplicateEmail() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"alice@example.com","password":"motdepasse123","displayName":"Autre"}
                                    """))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("refuse un mot de passe trop court")
        void rejectsShortPassword() throws Exception {
            mockMvc.perform(post("/api/auth/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"court@example.com","password":"court","displayName":"Test"}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("connecte un utilisateur existant")
        void logsIn() throws Exception {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"alice@example.com","password":"motdepasse123"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").exists());
        }

        @Test
        @DisplayName("renvoie le meme 401 pour email inconnu et mot de passe errone")
        void doesNotLeakAccountExistence() throws Exception {
            // Distinguer les deux cas permettrait d'enumerer les comptes.
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"inconnu@example.com","password":"motdepasse123"}
                                    """))
                    .andExpect(status().isUnauthorized());

            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"alice@example.com","password":"mauvaismotdepasse"}
                                    """))
                    .andExpect(status().isUnauthorized());
        }
    }

    @Nested
    @DisplayName("Securite des acces")
    class AccessControl {

        @Test
        @DisplayName("refuse l'acces sans jeton")
        void rejectsAnonymous() throws Exception {
            mockMvc.perform(get("/api/tasks"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("refuse un jeton falsifie")
        void rejectsTamperedToken() throws Exception {
            mockMvc.perform(get("/api/tasks")
                            .header("Authorization", "Bearer eyJhbGciOiJIUzI1NiJ9.faux.signature"))
                    .andExpect(status().isUnauthorized());
        }

        @Test
        @DisplayName("un utilisateur ne voit pas les taches d'un autre")
        void isolatesUsersInList() throws Exception {
            createTask(tokenA, "Tache confidentielle d'Alice");

            // Bob ne doit voir aucune tache, meme si celle d'Alice existe.
            mockMvc.perform(get("/api/tasks").header("Authorization", "Bearer " + tokenB))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }

        @Test
        @DisplayName("un utilisateur ne peut pas lire la tache d'un autre par son id")
        void isolatesUsersById() throws Exception {
            Long taskId = createTask(tokenA, "Secret d'Alice");

            // 404 et non 403 : repondre 403 confirmerait l'existence de la
            // ressource, ce qui constitue deja une fuite d'information.
            mockMvc.perform(get("/api/tasks/" + taskId)
                            .header("Authorization", "Bearer " + tokenB))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("un utilisateur ne peut pas supprimer la tache d'un autre")
        void preventsCrossUserDelete() throws Exception {
            Long taskId = createTask(tokenA, "Tache d'Alice");

            mockMvc.perform(delete("/api/tasks/" + taskId)
                            .header("Authorization", "Bearer " + tokenB))
                    .andExpect(status().isNotFound());

            // La tache doit toujours exister pour Alice.
            mockMvc.perform(get("/api/tasks/" + taskId)
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk());
        }

        @Test
        @DisplayName("la recherche textuelle ne fait pas fuiter les taches d'autrui")
        void searchDoesNotLeakAcrossUsers() throws Exception {
            // Ce test protege contre une erreur de parenthesage dans la requete
            // JPQL : sans les parentheses autour du bloc OR, la condition sur le
            // proprietaire serait contournee des qu'une recherche est lancee.
            createTask(tokenA, "Document confidentiel");

            mockMvc.perform(get("/api/tasks")
                            .param("search", "confidentiel")
                            .header("Authorization", "Bearer " + tokenB))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(0)));
        }
    }

    @Nested
    @DisplayName("Gestion des taches")
    class TaskManagement {

        @Test
        @DisplayName("cree une tache avec les valeurs par defaut")
        void createsWithDefaults() throws Exception {
            mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Tache minimale"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.status").value("TODO"))
                    .andExpect(jsonPath("$.priority").value("MEDIUM"))
                    .andExpect(jsonPath("$.overdue").value(false));
        }

        @Test
        @DisplayName("refuse une tache sans titre")
        void rejectsBlankTitle() throws Exception {
            mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"   "}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("signale une tache en retard")
        void flagsOverdueTask() throws Exception {
            mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Echeance passee","dueDate":"2020-01-01"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.overdue").value(true));
        }

        @Test
        @DisplayName("ne signale pas une tache terminee comme en retard")
        void doesNotFlagCompletedTask() throws Exception {
            // Regle metier : une tache terminee n'est jamais en retard, meme si
            // son echeance est passee.
            mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Terminee en retard","dueDate":"2020-01-01","status":"DONE"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.overdue").value(false));
        }

        @Test
        @DisplayName("change le statut via PATCH")
        void updatesStatus() throws Exception {
            Long id = createTask(tokenA, "A terminer");

            mockMvc.perform(patch("/api/tasks/" + id + "/status")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"status":"DONE"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("DONE"));
        }

        @Test
        @DisplayName("supprime une tache")
        void deletesTask() throws Exception {
            Long id = createTask(tokenA, "A supprimer");

            mockMvc.perform(delete("/api/tasks/" + id)
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isNoContent());

            mockMvc.perform(get("/api/tasks/" + id)
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("rejette un statut invalide avec un message explicite")
        void rejectsInvalidEnum() throws Exception {
            mockMvc.perform(get("/api/tasks")
                            .param("status", "TERMINE")
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.detail").exists());
        }
    }

    @Nested
    @DisplayName("Filtres et recherche")
    class SearchAndFilters {

        @Test
        @DisplayName("filtre par statut")
        void filtersByStatus() throws Exception {
            createTask(tokenA, "A faire");
            Long done = createTask(tokenA, "Terminee");

            mockMvc.perform(patch("/api/tasks/" + done + "/status")
                    .header("Authorization", "Bearer " + tokenA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"DONE\"}"));

            mockMvc.perform(get("/api/tasks")
                            .param("status", "TODO")
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)))
                    .andExpect(jsonPath("$.content[0].title").value("A faire"));
        }

        @Test
        @DisplayName("recherche sans tenir compte de la casse")
        void searchesCaseInsensitively() throws Exception {
            createTask(tokenA, "Preparer la DEMONSTRATION");

            mockMvc.perform(get("/api/tasks")
                            .param("search", "demonstration")
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)));
        }

        @Test
        @DisplayName("traite une recherche vide comme une absence de filtre")
        void treatsBlankSearchAsNoFilter() throws Exception {
            createTask(tokenA, "Une tache");

            mockMvc.perform(get("/api/tasks")
                            .param("search", "   ")
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(1)));
        }

        @Test
        @DisplayName("pagine les resultats")
        void paginatesResults() throws Exception {
            for (int i = 0; i < 5; i++) {
                createTask(tokenA, "Tache " + i);
            }

            mockMvc.perform(get("/api/tasks")
                            .param("size", "2")
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content", hasSize(2)))
                    .andExpect(jsonPath("$.totalElements").value(5))
                    .andExpect(jsonPath("$.totalPages").value(3));
        }

        @Test
        @DisplayName("calcule les statistiques")
        void computesStats() throws Exception {
            createTask(tokenA, "Une");
            Long done = createTask(tokenA, "Deux");

            mockMvc.perform(patch("/api/tasks/" + done + "/status")
                    .header("Authorization", "Bearer " + tokenA)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"status\":\"DONE\"}"));

            mockMvc.perform(get("/api/tasks/stats")
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.total").value(2))
                    .andExpect(jsonPath("$.todo").value(1))
                    .andExpect(jsonPath("$.done").value(1));
        }
    }

    @Nested
    @DisplayName("Gestion des categories")
    class CategoryManagement {

        @Test
        @DisplayName("cree une categorie")
        void createsCategory() throws Exception {
            mockMvc.perform(post("/api/categories")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Travail","color":"#14919B"}
                                    """))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.name").value("Travail"))
                    .andExpect(jsonPath("$.taskCount").value(0));
        }

        @Test
        @DisplayName("refuse deux categories du meme nom pour un utilisateur")
        void rejectsDuplicateName() throws Exception {
            createCategory(tokenA, "Travail");

            mockMvc.perform(post("/api/categories")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Travail","color":"#FF0000"}
                                    """))
                    .andExpect(status().isConflict());
        }

        @Test
        @DisplayName("autorise le meme nom pour deux utilisateurs differents")
        void allowsSameNameAcrossUsers() throws Exception {
            // L'unicite porte sur le couple (proprietaire, nom), pas sur le nom
            // seul : Alice et Bob peuvent chacun avoir une categorie "Travail".
            createCategory(tokenA, "Travail");

            mockMvc.perform(post("/api/categories")
                            .header("Authorization", "Bearer " + tokenB)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Travail","color":"#FF0000"}
                                    """))
                    .andExpect(status().isCreated());
        }

        @Test
        @DisplayName("refuse une couleur mal formee")
        void rejectsMalformedColor() throws Exception {
            mockMvc.perform(post("/api/categories")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"name":"Test","color":"rouge"}
                                    """))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("empeche de rattacher une tache a la categorie d'un autre")
        void preventsCrossUserCategoryLink() throws Exception {
            Long categoryOfA = createCategory(tokenA, "Prive");

            mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + tokenB)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Tentative","categoryId":%d}
                                    """.formatted(categoryOfA)))
                    .andExpect(status().isNotFound());
        }

        @Test
        @DisplayName("conserve les taches lors de la suppression d'une categorie")
        void keepsTasksOnCategoryDelete() throws Exception {
            Long categoryId = createCategory(tokenA, "Temporaire");

            String body = mockMvc.perform(post("/api/tasks")
                            .header("Authorization", "Bearer " + tokenA)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"title":"Tache rattachee","categoryId":%d}
                                    """.formatted(categoryId)))
                    .andExpect(status().isCreated())
                    .andReturn().getResponse().getContentAsString();

            Long taskId = objectMapper.readTree(body).get("id").asLong();

            mockMvc.perform(delete("/api/categories/" + categoryId)
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isNoContent());

            // La tache survit, simplement detachee de sa categorie.
            mockMvc.perform(get("/api/tasks/" + taskId)
                            .header("Authorization", "Bearer " + tokenA))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.categoryId").doesNotExist());
        }
    }

    // ---------------------------------------------------------------------
    // Methodes utilitaires
    // ---------------------------------------------------------------------

    /**
     * Cree un compte et retourne son jeton d'acces.
     *
     * @param email       adresse email
     * @param password    mot de passe en clair
     * @param displayName nom affiche
     * @return le jeton JWT emis
     * @throws Exception si la requete echoue
     */
    private String register(String email, String password, String displayName) throws Exception {
        String body = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s","displayName":"%s"}
                                """.formatted(email, password, displayName)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        JsonNode node = objectMapper.readTree(body);
        return node.get("token").asText();
    }

    /**
     * Cree une tache et retourne son identifiant.
     *
     * @param token jeton de l'utilisateur
     * @param title intitule de la tache
     * @return l'identifiant de la tache creee
     * @throws Exception si la requete echoue
     */
    private Long createTask(String token, String title) throws Exception {
        String body = mockMvc.perform(post("/api/tasks")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title":"%s"}
                                """.formatted(title)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(body).get("id").asLong();
    }

    /**
     * Cree une categorie et retourne son identifiant.
     *
     * @param token jeton de l'utilisateur
     * @param name  libelle de la categorie
     * @return l'identifiant de la categorie creee
     * @throws Exception si la requete echoue
     */
    private Long createCategory(String token, String name) throws Exception {
        String body = mockMvc.perform(post("/api/categories")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","color":"#14919B"}
                                """.formatted(name)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();

        return objectMapper.readTree(body).get("id").asLong();
    }
}
