package com.mohamedelaaraj.todo.task.domain;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * <h2>Acces aux donnees des taches</h2>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public interface TaskRepository extends JpaRepository<Task, Long> {

    /**
     * Charge une tache en verifiant son proprietaire.
     *
     * @param id      identifiant de la tache
     * @param ownerId identifiant du proprietaire attendu
     * @return la tache si elle existe et appartient a l'utilisateur
     */
    Optional<Task> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Recherche paginee avec filtres optionnels.
     *
     * <h3>Le motif du filtre optionnel</h3>
     * <p>Chaque condition suit la forme {@code (:param IS NULL OR champ = :param)}.
     * Lorsque le parametre vaut null, la premiere partie est vraie et la
     * condition entiere est neutralisee. Cela permet de couvrir toutes les
     * combinaisons de filtres avec une seule requete, plutot que d'ecrire une
     * methode par combinaison.</p>
     *
     * <p><b>Limite a connaitre :</b> ce motif empeche l'optimiseur SQL
     * d'exploiter pleinement les index, car le plan d'execution doit rester
     * valable quel que soit le parametre. Sur des volumes importants,
     * {@code JpaSpecificationExecutor} construirait dynamiquement une requete
     * ne contenant que les conditions reellement utilisees. Pour l'echelle
     * visee ici, ce compromis en faveur de la lisibilite est raisonnable.</p>
     *
     * <h3>Recherche textuelle</h3>
     * <p>{@code LOWER(...) LIKE LOWER(CONCAT('%', :search, '%'))} realise une
     * recherche insensible a la casse sur le titre et la description.
     * L'utilisation de {@code CONCAT} plutot qu'une concatenation Java est
     * essentielle : elle preserve le parametre lie et empeche toute injection
     * SQL.</p>
     *
     * <h3>ATTENTION : les parentheses du bloc de recherche sont critiques</h3>
     * <p>Le bloc de recherche regroupe trois conditions reliees par OR. Ces
     * parentheses ne sont pas cosmetiques : elles garantissent l'isolation
     * entre utilisateurs. En SQL, AND est prioritaire sur OR. Sans les
     * parentheses englobantes, la clause serait interpretee ainsi :</p>
     * <pre>
     *   (owner_id = :ownerId AND :search IS NULL)
     *   OR title LIKE ...
     *   OR description LIKE ...
     * </pre>
     * <p>Les deux dernieres conditions s'appliqueraient alors <b>sans aucun
     * filtre sur le proprietaire</b> : un utilisateur verrait les taches de
     * tous les autres des qu'il lance une recherche. C'est une faille
     * d'exposition de donnees, pas une simple erreur de resultat.</p>
     *
     * @param ownerId    proprietaire, seul filtre obligatoire
     * @param status     statut recherche, ou null pour ne pas filtrer
     * @param priority   priorite recherchee, ou null pour ne pas filtrer
     * @param categoryId categorie recherchee, ou null pour ne pas filtrer
     * @param search     texte recherche dans le titre et la description, ou null
     * @param pageable   pagination et tri
     * @return la page de resultats correspondante
     */
    @Query("""
            SELECT t FROM Task t
            WHERE t.owner.id = :ownerId
              AND (:status IS NULL OR t.status = :status)
              AND (:priority IS NULL OR t.priority = :priority)
              AND (:categoryId IS NULL OR t.category.id = :categoryId)
              AND (:search IS NULL OR
                   LOWER(t.title) LIKE LOWER(CONCAT('%', :search, '%')) OR
                   LOWER(t.description) LIKE LOWER(CONCAT('%', :search, '%')))
            """)
    Page<Task> search(@Param("ownerId") Long ownerId,
                      @Param("status") TaskStatus status,
                      @Param("priority") TaskPriority priority,
                      @Param("categoryId") Long categoryId,
                      @Param("search") String search,
                      Pageable pageable);

    /**
     * Compte les taches d'un utilisateur ayant un statut donne.
     *
     * @param ownerId identifiant du proprietaire
     * @param status  statut a comptabiliser
     * @return le nombre de taches correspondantes
     */
    long countByOwnerIdAndStatus(Long ownerId, TaskStatus status);

    /**
     * Compte toutes les taches d'un utilisateur.
     *
     * @param ownerId identifiant du proprietaire
     * @return le nombre total de taches
     */
    long countByOwnerId(Long ownerId);

    /**
     * Compte les taches rattachees a une categorie.
     *
     * <p>Utilise avant suppression d'une categorie pour informer l'utilisateur
     * du nombre de taches qui seront detachees.</p>
     *
     * @param categoryId identifiant de la categorie
     * @return le nombre de taches rattachees
     */
    long countByCategoryId(Long categoryId);
}
