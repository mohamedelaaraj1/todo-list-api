package com.mohamedelaaraj.todo.task.dto;

import com.mohamedelaaraj.todo.task.domain.Task;
import com.mohamedelaaraj.todo.task.domain.TaskPriority;
import com.mohamedelaaraj.todo.task.domain.TaskStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;

/**
 * <h2>Objets de transfert lies aux taches</h2>
 *
 * <h3>Pourquoi ne pas exposer directement l'entite ?</h3>
 * <p>Trois raisons :</p>
 * <ul>
 *   <li><b>Securite</b> : l'entite {@code Task} reference son proprietaire, donc
 *       l'entite {@code User} et son empreinte de mot de passe. Serialiser
 *       l'entite exposerait toute cette chaine.</li>
 *   <li><b>Stabilite</b> : le schema de base peut evoluer sans casser le contrat
 *       de l'API.</li>
 *   <li><b>Chargement paresseux</b> : serialiser une entite detachee dont les
 *       relations sont en LAZY provoque une {@code LazyInitializationException}.
 *       La conversion en DTO a lieu dans la transaction, ce qui evite ce piege.</li>
 * </ul>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public final class TaskDtos {

    /** Classe utilitaire : instanciation interdite. */
    private TaskDtos() {
    }

    /**
     * Requete de creation ou de mise a jour complete d'une tache.
     *
     * @param title       intitule, obligatoire
     * @param description description libre, optionnelle
     * @param status      statut, MEDIUM par defaut si absent
     * @param priority    priorite, MEDIUM par defaut si absente
     * @param dueDate     echeance, optionnelle
     * @param categoryId  categorie de rattachement, optionnelle
     */
    @Schema(description = "Donnees de creation ou de modification d'une tache")
    public record TaskRequest(

            @Schema(example = "Preparer la demonstration client")
            @NotBlank(message = "Le titre est obligatoire")
            @Size(max = 200, message = "Le titre ne peut pas depasser 200 caracteres")
            String title,

            @Schema(example = "Inclure les captures de l'interface et le schema d'architecture")
            @Size(max = 5000, message = "La description ne peut pas depasser 5000 caracteres")
            String description,

            @Schema(example = "TODO", allowableValues = {"TODO", "IN_PROGRESS", "DONE"})
            TaskStatus status,

            @Schema(example = "HIGH", allowableValues = {"LOW", "MEDIUM", "HIGH", "URGENT"})
            TaskPriority priority,

            @Schema(example = "2026-08-15")
            LocalDate dueDate,

            @Schema(example = "1")
            Long categoryId) {

        /**
         * Constructeur compact appliquant les valeurs par defaut.
         *
         * <p>S'execute apres la deserialisation Jackson et avant la validation
         * Bean Validation : les valeurs par defaut sont donc elles aussi
         * soumises aux contraintes.</p>
         */
        public TaskRequest {
            if (status == null) {
                status = TaskStatus.TODO;
            }
            if (priority == null) {
                priority = TaskPriority.MEDIUM;
            }
        }
    }

    /**
     * Requete de changement de statut uniquement.
     *
     * <p>Endpoint dedie plutot que mise a jour complete : cocher une tache est
     * l'action la plus frequente de l'interface, et n'exige pas de renvoyer
     * l'ensemble des champs.</p>
     *
     * @param status nouveau statut
     */
    @Schema(description = "Changement de statut")
    public record StatusRequest(
            @Schema(example = "DONE", allowableValues = {"TODO", "IN_PROGRESS", "DONE"})
            TaskStatus status) {
    }

    /**
     * Representation d'une tache renvoyee par l'API.
     *
     * @param id            identifiant
     * @param title         intitule
     * @param description   description
     * @param status        statut courant
     * @param priority      priorite
     * @param dueDate       echeance
     * @param overdue       indicateur calcule de retard
     * @param categoryId    identifiant de la categorie, ou null
     * @param categoryName  nom de la categorie, ou null
     * @param categoryColor couleur de la categorie, ou null
     * @param createdAt     date de creation
     * @param updatedAt     date de derniere modification
     */
    @Schema(description = "Tache")
    public record TaskResponse(
            Long id,
            String title,
            String description,
            TaskStatus status,
            TaskPriority priority,
            LocalDate dueDate,
            boolean overdue,
            Long categoryId,
            String categoryName,
            String categoryColor,
            Instant createdAt,
            Instant updatedAt) {

        /**
         * Convertit une entite en DTO.
         *
         * <p><b>Important :</b> cette methode doit etre appelee a l'interieur de
         * la transaction. Elle accede a {@code task.getCategory()}, une relation
         * en chargement paresseux : hors transaction, la session Hibernate est
         * fermee et l'acces leve une {@code LazyInitializationException}.</p>
         *
         * @param task entite source, attachee a la session
         * @return le DTO correspondant
         */
        public static TaskResponse from(Task task) {
            var category = task.getCategory();

            return new TaskResponse(
                    task.getId(),
                    task.getTitle(),
                    task.getDescription(),
                    task.getStatus(),
                    task.getPriority(),
                    task.getDueDate(),
                    // Le retard est calcule par l'entite : c'est une regle
                    // metier, pas un detail de presentation.
                    task.isOverdue(),
                    category != null ? category.getId() : null,
                    category != null ? category.getName() : null,
                    category != null ? category.getColor() : null,
                    task.getCreatedAt(),
                    task.getUpdatedAt());
        }
    }

    /**
     * Statistiques agregees sur les taches d'un utilisateur.
     *
     * @param total      nombre total de taches
     * @param todo       taches a faire
     * @param inProgress taches en cours
     * @param done       taches terminees
     */
    @Schema(description = "Statistiques du tableau de bord")
    public record TaskStats(
            long total,
            long todo,
            long inProgress,
            long done) {
    }
}
