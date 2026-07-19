package com.mohamedelaaraj.todo.task;

import com.mohamedelaaraj.todo.category.CategoryService;
import com.mohamedelaaraj.todo.category.domain.Category;
import com.mohamedelaaraj.todo.common.ApiException;
import com.mohamedelaaraj.todo.task.domain.Task;
import com.mohamedelaaraj.todo.task.domain.TaskPriority;
import com.mohamedelaaraj.todo.task.domain.TaskRepository;
import com.mohamedelaaraj.todo.task.domain.TaskStatus;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.StatusRequest;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.TaskRequest;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.TaskResponse;
import com.mohamedelaaraj.todo.task.dto.TaskDtos.TaskStats;
import com.mohamedelaaraj.todo.user.domain.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <h2>Service de gestion des taches</h2>
 *
 * <p>Toutes les operations filtrent sur le proprietaire, garantissant
 * l'isolation des donnees entre utilisateurs.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Service
public class TaskService {

    private final TaskRepository taskRepository;
    private final CategoryService categoryService;

    /**
     * @param taskRepository  acces aux taches
     * @param categoryService service de resolution des categories
     */
    public TaskService(TaskRepository taskRepository, CategoryService categoryService) {
        this.taskRepository = taskRepository;
        this.categoryService = categoryService;
    }

    /**
     * Recherche paginee avec filtres optionnels.
     *
     * <p>La conversion en DTO s'effectue dans la transaction, ce qui permet
     * d'acceder sans risque a la categorie chargee paresseusement.</p>
     *
     * @param owner      utilisateur proprietaire
     * @param status     filtre sur le statut, ou null
     * @param priority   filtre sur la priorite, ou null
     * @param categoryId filtre sur la categorie, ou null
     * @param search     texte recherche, ou null
     * @param pageable   pagination et tri
     * @return la page de taches correspondante
     */
    @Transactional(readOnly = true)
    public Page<TaskResponse> search(User owner, TaskStatus status, TaskPriority priority,
                                     Long categoryId, String search, Pageable pageable) {

        // Une chaine vide est traitee comme une absence de filtre : sans cette
        // normalisation, un champ de recherche vide dans l'interface produirait
        // la condition LIKE '%%', inutile et couteuse.
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();

        return taskRepository
                .search(owner.getId(), status, priority, categoryId, normalizedSearch, pageable)
                .map(TaskResponse::from);
    }

    /**
     * Charge une tache par son identifiant.
     *
     * @param id    identifiant de la tache
     * @param owner utilisateur proprietaire
     * @return la tache
     * @throws ApiException en 404 si elle n'existe pas ou appartient a autrui
     */
    @Transactional(readOnly = true)
    public TaskResponse findById(Long id, User owner) {
        Task task = taskRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Tache", id));

        return TaskResponse.from(task);
    }

    /**
     * Cree une tache.
     *
     * @param request donnees validees
     * @param owner   utilisateur proprietaire
     * @return la tache creee
     * @throws ApiException en 404 si la categorie indiquee est invalide
     */
    @Transactional
    public TaskResponse create(TaskRequest request, User owner) {

        // resolveCategory verifie que la categorie appartient bien a
        // l'utilisateur. Sans ce controle, il serait possible de rattacher sa
        // tache a la categorie d'un autre en devinant son identifiant.
        Category category = categoryService.resolveCategory(request.categoryId(), owner);

        Task task = new Task(
                request.title().trim(),
                request.description(),
                request.status(),
                request.priority(),
                request.dueDate(),
                owner,
                category);

        task = taskRepository.save(task);

        return TaskResponse.from(task);
    }

    /**
     * Met a jour une tache dans son integralite.
     *
     * @param id      identifiant de la tache
     * @param request nouvelles donnees
     * @param owner   utilisateur proprietaire
     * @return la tache mise a jour
     * @throws ApiException en 404 si la tache ou la categorie est invalide
     */
    @Transactional
    public TaskResponse update(Long id, TaskRequest request, User owner) {

        Task task = taskRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Tache", id));

        Category category = categoryService.resolveCategory(request.categoryId(), owner);

        task.setTitle(request.title().trim());
        task.setDescription(request.description());
        task.setStatus(request.status());
        task.setPriority(request.priority());
        task.setDueDate(request.dueDate());
        task.setCategory(category);

        // Les modifications sont propagees automatiquement en fin de
        // transaction par le mecanisme de detection des changements.

        return TaskResponse.from(task);
    }

    /**
     * Modifie uniquement le statut d'une tache.
     *
     * @param id      identifiant de la tache
     * @param request nouveau statut
     * @param owner   utilisateur proprietaire
     * @return la tache mise a jour
     * @throws ApiException en 404 si la tache n'existe pas ou appartient a autrui
     */
    @Transactional
    public TaskResponse updateStatus(Long id, StatusRequest request, User owner) {

        Task task = taskRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Tache", id));

        task.setStatus(request.status());

        return TaskResponse.from(task);
    }

    /**
     * Supprime une tache.
     *
     * @param id    identifiant de la tache
     * @param owner utilisateur proprietaire
     * @throws ApiException en 404 si la tache n'existe pas ou appartient a autrui
     */
    @Transactional
    public void delete(Long id, User owner) {
        Task task = taskRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Tache", id));

        taskRepository.delete(task);
    }

    /**
     * Calcule les statistiques du tableau de bord.
     *
     * @param owner utilisateur proprietaire
     * @return les compteurs par statut
     */
    @Transactional(readOnly = true)
    public TaskStats stats(User owner) {
        Long ownerId = owner.getId();

        return new TaskStats(
                taskRepository.countByOwnerId(ownerId),
                taskRepository.countByOwnerIdAndStatus(ownerId, TaskStatus.TODO),
                taskRepository.countByOwnerIdAndStatus(ownerId, TaskStatus.IN_PROGRESS),
                taskRepository.countByOwnerIdAndStatus(ownerId, TaskStatus.DONE));
    }
}
