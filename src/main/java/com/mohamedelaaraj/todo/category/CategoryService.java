package com.mohamedelaaraj.todo.category;

import com.mohamedelaaraj.todo.category.domain.Category;
import com.mohamedelaaraj.todo.category.domain.CategoryRepository;
import com.mohamedelaaraj.todo.category.dto.CategoryDtos.CategoryRequest;
import com.mohamedelaaraj.todo.category.dto.CategoryDtos.CategoryResponse;
import com.mohamedelaaraj.todo.common.ApiException;
import com.mohamedelaaraj.todo.task.domain.TaskRepository;
import com.mohamedelaaraj.todo.user.domain.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * <h2>Service de gestion des categories</h2>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final TaskRepository taskRepository;

    /**
     * @param categoryRepository acces aux categories
     * @param taskRepository     acces aux taches, pour compter les rattachements
     */
    public CategoryService(CategoryRepository categoryRepository,
                           TaskRepository taskRepository) {
        this.categoryRepository = categoryRepository;
        this.taskRepository = taskRepository;
    }

    /**
     * Liste les categories d'un utilisateur.
     *
     * <p>{@code readOnly = true} indique a Hibernate de ne pas suivre les
     * modifications des entites chargees. Cela evite le controle de coherence
     * effectue en fin de transaction et reduit la consommation memoire.</p>
     *
     * <p><b>Limite assumee :</b> le comptage des taches genere une requete par
     * categorie, soit le probleme dit « N+1 ». Pour une dizaine de categories
     * par utilisateur, l'impact reste negligeable. Sur un volume superieur, une
     * requete d'agregation unique avec {@code GROUP BY} serait preferable.</p>
     *
     * @param owner utilisateur proprietaire
     * @return les categories triees par nom
     */
    @Transactional(readOnly = true)
    public List<CategoryResponse> findAll(User owner) {
        return categoryRepository.findByOwnerIdOrderByNameAsc(owner.getId()).stream()
                .map(c -> CategoryResponse.from(c, taskRepository.countByCategoryId(c.getId())))
                .toList();
    }

    /**
     * Cree une categorie.
     *
     * @param request donnees validees
     * @param owner   utilisateur proprietaire
     * @return la categorie creee
     * @throws ApiException en 409 si le nom est deja utilise
     */
    @Transactional
    public CategoryResponse create(CategoryRequest request, User owner) {

        String name = request.name().trim();

        // L'unicite porte sur le couple (proprietaire, nom) : deux utilisateurs
        // peuvent avoir chacun une categorie « Travail ».
        if (categoryRepository.existsByNameAndOwnerId(name, owner.getId())) {
            throw ApiException.conflict("Une categorie porte deja ce nom : " + name);
        }

        Category category = new Category(name, request.color(), owner);
        category = categoryRepository.save(category);

        return CategoryResponse.from(category, 0);
    }

    /**
     * Met a jour une categorie.
     *
     * @param id      identifiant de la categorie
     * @param request nouvelles donnees
     * @param owner   utilisateur proprietaire
     * @return la categorie mise a jour
     * @throws ApiException en 404 si la categorie n'existe pas ou appartient a autrui
     * @throws ApiException en 409 si le nouveau nom est deja utilise
     */
    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, User owner) {

        Category category = categoryRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Categorie", id));

        String name = request.name().trim();

        // On ne verifie l'unicite que si le nom change reellement, sinon
        // renommer une categorie en son propre nom leverait un conflit.
        if (!category.getName().equals(name)
                && categoryRepository.existsByNameAndOwnerId(name, owner.getId())) {
            throw ApiException.conflict("Une categorie porte deja ce nom : " + name);
        }

        category.setName(name);
        category.setColor(request.color());

        // Aucun appel a save() : l'entite est geree par la session Hibernate.
        // Les modifications sont detectees automatiquement et propagees en base
        // a la fermeture de la transaction. C'est le mecanisme dit de
        // « dirty checking ».

        return CategoryResponse.from(category, taskRepository.countByCategoryId(id));
    }

    /**
     * Supprime une categorie.
     *
     * <p>Les taches rattachees ne sont pas supprimees : leur reference passe a
     * null, comportement obtenu grace a l'absence de cascade sur la relation.
     * Supprimer les taches en cascade serait destructeur et surprenant pour
     * l'utilisateur.</p>
     *
     * @param id    identifiant de la categorie
     * @param owner utilisateur proprietaire
     * @throws ApiException en 404 si la categorie n'existe pas ou appartient a autrui
     */
    @Transactional
    public void delete(Long id, User owner) {
        Category category = categoryRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Categorie", id));

        categoryRepository.delete(category);
    }

    /**
     * Charge une categorie en verifiant son proprietaire.
     *
     * <p>Methode interne utilisee par {@code TaskService} lors du rattachement
     * d'une tache : elle garantit qu'un utilisateur ne peut pas rattacher sa
     * tache a la categorie d'un autre.</p>
     *
     * @param id    identifiant, peut etre null
     * @param owner utilisateur proprietaire
     * @return la categorie, ou {@code null} si l'identifiant est null
     * @throws ApiException en 404 si la categorie n'existe pas ou appartient a autrui
     */
    @Transactional(readOnly = true)
    public Category resolveCategory(Long id, User owner) {
        if (id == null) {
            return null;
        }
        return categoryRepository.findByIdAndOwnerId(id, owner.getId())
                .orElseThrow(() -> ApiException.notFound("Categorie", id));
    }
}
