package com.mohamedelaaraj.todo.task.domain;

import com.mohamedelaaraj.todo.category.domain.Category;
import com.mohamedelaaraj.todo.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * <h2>Entite representant une tache</h2>
 *
 * <p>Une tache appartient a un utilisateur et peut etre rattachee a une
 * categorie optionnelle.</p>
 *
 * <h3>Index declares</h3>
 * <p>Deux index composites accelerent les requetes les plus frequentes :</p>
 * <ul>
 *   <li>{@code (owner_id, status)} : listage filtre par statut</li>
 *   <li>{@code (owner_id, due_date)} : tri et filtrage par echeance</li>
 * </ul>
 * <p>Le proprietaire est place en premiere position car il figure dans
 * <b>toutes</b> les requetes : un index composite n'est exploitable que si le
 * filtre porte sur son prefixe gauche.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Entity
@Table(name = "tasks", indexes = {
        @Index(name = "idx_task_owner_status", columnList = "owner_id,status"),
        @Index(name = "idx_task_owner_due", columnList = "owner_id,due_date")
})
@EntityListeners(AuditingEntityListener.class)
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 200)
    private String title;

    /**
     * Description libre.
     *
     * <p>{@code columnDefinition = "TEXT"} permet de depasser la limite des
     * colonnes VARCHAR classiques pour les descriptions longues.</p>
     */
    @Column(columnDefinition = "TEXT")
    private String description;

    /** Etat courant. Stocke en clair pour rester lisible en SQL. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskStatus status;

    /** Niveau de priorite. */
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TaskPriority priority;

    /**
     * Date d'echeance, optionnelle.
     *
     * <p>{@link LocalDate} et non {@link Instant} : une echeance est une date
     * calendaire sans notion d'heure ni de fuseau. Utiliser un instant
     * introduirait des decalages d'un jour selon le fuseau du client.</p>
     */
    @Column(name = "due_date")
    private LocalDate dueDate;

    /** Proprietaire. Chargement paresseux, voir {@link Category#getOwner()}. */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    /** Categorie de rattachement, facultative. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "category_id")
    private Category category;

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private Instant updatedAt;

    /** Constructeur requis par JPA. */
    protected Task() {
    }

    /**
     * @param title       intitule, obligatoire
     * @param description description libre, peut etre null
     * @param status      etat initial
     * @param priority    niveau de priorite
     * @param dueDate     echeance, peut etre null
     * @param owner       utilisateur proprietaire
     * @param category    categorie de rattachement, peut etre null
     */
    public Task(String title, String description, TaskStatus status,
                TaskPriority priority, LocalDate dueDate, User owner, Category category) {
        this.title = title;
        this.description = description;
        this.status = status;
        this.priority = priority;
        this.dueDate = dueDate;
        this.owner = owner;
        this.category = category;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public TaskStatus getStatus() {
        return status;
    }

    public TaskPriority getPriority() {
        return priority;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public User getOwner() {
        return owner;
    }

    public Category getCategory() {
        return category;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStatus(TaskStatus status) {
        this.status = status;
    }

    public void setPriority(TaskPriority priority) {
        this.priority = priority;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    /**
     * Indique si la tache est en retard.
     *
     * <p>Une tache terminee n'est jamais consideree en retard, meme si son
     * echeance est passee. Ce calcul est place dans l'entite plutot que dans le
     * DTO car il s'agit d'une regle metier, pas d'un detail de presentation.</p>
     *
     * @return {@code true} si l'echeance est depassee et la tache non terminee
     */
    public boolean isOverdue() {
        return dueDate != null
                && status != TaskStatus.DONE
                && dueDate.isBefore(LocalDate.now());
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Task other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass());
    }
}
