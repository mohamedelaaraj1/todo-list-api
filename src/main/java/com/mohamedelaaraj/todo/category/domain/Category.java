package com.mohamedelaaraj.todo.category.domain;

import com.mohamedelaaraj.todo.user.domain.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.util.Objects;

/**
 * <h2>Categorie permettant de regrouper les taches</h2>
 *
 * <p>Chaque categorie appartient a un utilisateur. Deux utilisateurs differents
 * peuvent donc creer une categorie du meme nom sans conflit : la contrainte
 * d'unicite porte sur le couple (proprietaire, nom) et non sur le nom seul.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Entity
@Table(name = "categories",
        uniqueConstraints = @UniqueConstraint(columnNames = {"owner_id", "name"}))
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 60)
    private String name;

    /** Couleur d'affichage au format hexadecimal, utilisee par l'interface web. */
    @Column(nullable = false, length = 7)
    private String color;

    /**
     * Proprietaire de la categorie.
     *
     * <p>{@code FetchType.LAZY} est essentiel ici. En chargement EAGER (valeur
     * par defaut de {@code @ManyToOne}), chaque lecture de categorie
     * declencherait une jointure ou une requete supplementaire vers la table
     * users, meme lorsque le proprietaire n'est pas utilise. Sur une liste de
     * 100 categories, cela produit le probleme classique dit « N+1 ».</p>
     */
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    /** Constructeur requis par JPA. */
    protected Category() {
    }

    /**
     * @param name  libelle de la categorie
     * @param color couleur hexadecimale au format {@code #RRGGBB}
     * @param owner utilisateur proprietaire
     */
    public Category(String name, String color, User owner) {
        this.name = name;
        this.color = color;
        this.owner = owner;
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getColor() {
        return color;
    }

    public User getOwner() {
        return owner;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setColor(String color) {
        this.color = color;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Category other)) return false;
        return id != null && id.equals(other.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(getClass());
    }
}
