package com.mohamedelaaraj.todo.task.web;

import com.mohamedelaaraj.todo.security.CurrentUser;
import com.mohamedelaaraj.todo.task.TaskService;
import com.mohamedelaaraj.todo.task.domain.TaskPriority;
import com.mohamedelaaraj.todo.task.domain.TaskStatus;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.StatusRequest;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.TaskRequest;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.TaskResponse;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.TaskStats;
import com.mohamedelaaraj.todo.user.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * <h2>Controleur des taches</h2>
 *
 * <p>Toutes les routes exigent un jeton valide. L'utilisateur est deduit du
 * jeton par {@code @CurrentUser}, jamais transmis en parametre : accepter un
 * identifiant de proprietaire fourni par le client permettrait a n'importe qui
 * de lire les taches d'autrui.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/tasks")
@Tag(name = "Taches", description = "Gestion des taches")
public class TaskController {

    private final TaskService taskService;

    /**
     * @param taskService service metier des taches
     */
    public TaskController(TaskService taskService) {
        this.taskService = taskService;
    }

    /**
     * Liste les taches avec filtres, recherche et pagination.
     *
     * <p>Exemple d'appel :</p>
     * <pre>
     * GET /api/tasks?status=TODO&amp;priority=HIGH&amp;search=demo&amp;page=0&amp;size=20
     * </pre>
     *
     * <p>{@code @PageableDefault} fixe les valeurs par defaut. Sans borne
     * superieure, un client pourrait demander {@code size=1000000} et provoquer
     * un chargement massif en memoire ; Spring plafonne par defaut a 2000, et la
     * configuration abaisse cette limite a 100.</p>
     *
     * @param user       utilisateur deduit du jeton
     * @param status     filtre sur le statut, optionnel
     * @param priority   filtre sur la priorite, optionnel
     * @param categoryId filtre sur la categorie, optionnel
     * @param search     texte recherche dans le titre et la description
     * @param pageable   pagination et tri
     * @return la page de taches
     */
    @Operation(summary = "Lister les taches",
            description = "Retourne les taches de l'utilisateur avec filtres et pagination")
    @ApiResponse(responseCode = "200", description = "Liste retournee")
    @GetMapping
    public Page<TaskResponse> list(
            @CurrentUser User user,

            @Parameter(description = "Filtrer par statut")
            @RequestParam(required = false) TaskStatus status,

            @Parameter(description = "Filtrer par priorite")
            @RequestParam(required = false) TaskPriority priority,

            @Parameter(description = "Filtrer par categorie")
            @RequestParam(required = false) Long categoryId,

            @Parameter(description = "Rechercher dans le titre et la description")
            @RequestParam(required = false) String search,

            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {

        return taskService.search(user, status, priority, categoryId, search, pageable);
    }

    /**
     * Retourne les statistiques du tableau de bord.
     *
     * <p>Cette route doit etre declaree AVANT {@code /{id}}. Dans le cas
     * contraire, Spring interpreterait « stats » comme un identifiant et
     * echouerait a le convertir en Long.</p>
     *
     * @param user utilisateur deduit du jeton
     * @return les compteurs par statut
     */
    @Operation(summary = "Statistiques",
            description = "Retourne le nombre de taches par statut")
    @GetMapping("/stats")
    public TaskStats stats(@CurrentUser User user) {
        return taskService.stats(user);
    }

    /**
     * Retourne une tache par son identifiant.
     *
     * @param id   identifiant de la tache
     * @param user utilisateur deduit du jeton
     * @return la tache
     */
    @Operation(summary = "Detail d'une tache")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tache trouvee"),
            @ApiResponse(responseCode = "404", description = "Tache introuvable")
    })
    @GetMapping("/{id}")
    public TaskResponse get(@PathVariable Long id, @CurrentUser User user) {
        return taskService.findById(id, user);
    }

    /**
     * Cree une tache.
     *
     * @param request donnees de la tache
     * @param user    utilisateur deduit du jeton
     * @return la tache creee
     */
    @Operation(summary = "Creer une tache")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Tache creee"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "404", description = "Categorie introuvable")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TaskResponse create(@Valid @RequestBody TaskRequest request,
                               @CurrentUser User user) {
        return taskService.create(request, user);
    }

    /**
     * Met a jour une tache dans son integralite.
     *
     * <p>PUT remplace la ressource complete : tous les champs doivent etre
     * fournis. Un champ absent est interprete comme null, pas comme
     * « inchange ». Pour une modification partielle, utiliser PATCH.</p>
     *
     * @param id      identifiant de la tache
     * @param request nouvelles donnees
     * @param user    utilisateur deduit du jeton
     * @return la tache mise a jour
     */
    @Operation(summary = "Modifier une tache",
            description = "Remplace l'integralite des champs de la tache")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Tache mise a jour"),
            @ApiResponse(responseCode = "404", description = "Tache introuvable")
    })
    @PutMapping("/{id}")
    public TaskResponse update(@PathVariable Long id,
                               @Valid @RequestBody TaskRequest request,
                               @CurrentUser User user) {
        return taskService.update(id, request, user);
    }

    /**
     * Modifie uniquement le statut d'une tache.
     *
     * <p>PATCH exprime correctement une modification partielle. C'est l'action
     * la plus frequente de l'interface : cocher une tache comme terminee.</p>
     *
     * @param id      identifiant de la tache
     * @param request nouveau statut
     * @param user    utilisateur deduit du jeton
     * @return la tache mise a jour
     */
    @Operation(summary = "Changer le statut",
            description = "Modifie uniquement le statut de la tache")
    @PatchMapping("/{id}/status")
    public TaskResponse updateStatus(@PathVariable Long id,
                                     @Valid @RequestBody StatusRequest request,
                                     @CurrentUser User user) {
        return taskService.updateStatus(id, request, user);
    }

    /**
     * Supprime une tache.
     *
     * <p>Le code 204 (No Content) indique un succes sans corps de reponse, ce
     * qui est la convention pour une suppression.</p>
     *
     * @param id   identifiant de la tache
     * @param user utilisateur deduit du jeton
     */
    @Operation(summary = "Supprimer une tache")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Tache supprimee"),
            @ApiResponse(responseCode = "404", description = "Tache introuvable")
    })
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @CurrentUser User user) {
        taskService.delete(id, user);
    }
}
