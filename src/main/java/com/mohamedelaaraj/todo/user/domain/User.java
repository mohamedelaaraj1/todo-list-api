package com.mohamedelaaraj.todo.user.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import jakarta.persistence.EntityListeners;

import java.time.Instant;
import java.util.Objects;

/**
 * <h2>Entite representant un utilisateur</h2>
 *
 * <p>Chaque utilisateur possede ses propres taches et categories. L'isolation
 * des donnees entre utilisateurs est assuree au niveau des requetes : chaque
 * lecture filtre systematiquement sur l'identifiant du proprietaire.</p>
 *
 * <h3>Pourquoi ne pas implementer UserDetails ici ?</h3>
 * <p>Spring Security definit l'interface {@code UserDetails}. On pourrait la
 * faire implementer directement par cette entite, mais cela melangerait deux
 * responsabilites : la persistance et la securite. On prefere un adaptateur
 * dedie ({@code SecurityUser}), ce qui garde l'entite independante du framework
 * de securite et simplifie une eventuelle migration.</p>
 *
 * <h3>Contrainte d'unicite</h3>
 * <p>L'unicite de l'email est declaree au niveau de la table, pas seulement en
 * Java. Une verification applicative seule serait vulnerable a une condition de
 * concurrence : deux requetes simultanees pourraient passer le test avant
 * qu'aucune n'ait inscrit sa ligne. La contrainte SQL est la seule garantie
 * fiable.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Entity
@Table(name = "users", uniqueConstraints = @UniqueConstraint(columnNames = "email"))
@EntityListeners(AuditingEntityListener.class)
public class User {

    /**
     * Cle primaire technique.
     *
     * <p>{@code GenerationType.IDENTITY} delegue la generation a la colonne
     * auto-incrementee de la base. Alternative possible : {@code SEQUENCE},
     * plus performant en insertion par lot car Hibernate peut pre-allouer
     * plusieurs identifiants d'un coup.</p>
     */
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Adresse email, sert d'identifiant de connexion. */
    @Column(nullable = false, length = 180)
    private String email;

    /**
     * Empreinte BCrypt du mot de passe.
     *
     * <p>Le mot de passe en clair n'est jamais stocke ni journalise. BCrypt
     * genere une empreinte de 60 caracteres incluant le sel et le facteur de
     * cout, d'ou la longueur de colonne fixee a 100 pour garder de la marge.</p>
     */
    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    /** Nom affiche dans l'interface. */
    @Column(nullable = false, length = 100)
    private String displayName;

    /** Date de creation du compte, remplie automatiquement par l'audit JPA. */
    @CreatedDate
    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    /**
     * Constructeur sans argument requis par JPA.
     *
     * <p>Hibernate instancie les entites par reflexion avant de renseigner les
     * champs. Il est declare {@code protected} plutot que {@code public} pour
     * decourager son usage dans le code applicatif tout en restant accessible
     * au framework.</p>
     */
    protected User() {
    }

    /**
     * Construit un utilisateur pret a etre persiste.
     *
     * @param email        adresse email, doit etre unique
     * @param passwordHash empreinte BCrypt, jamais le mot de passe en clair
     * @param displayName  nom affiche
     */
    public User(String email, String passwordHash, String displayName) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /**
     * Egalite fondee sur l'identifiant technique.
     *
     * <p>Deux entites non persistees (id null) ne sont jamais considerees egales,
     * sauf s'il s'agit de la meme instance. C'est le comportement recommande :
     * comparer sur les champs metier poserait probleme des qu'un champ mutable
     * change alors que l'objet est deja dans une collection.</p>
     */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User other)) return false;
        return id != null && id.equals(other.id);
    }

    /**
     * Hash constant pour toute la hierarchie.
     *
     * <p>Retourner une constante peut sembler contre-intuitif, mais c'est la
     * pratique recommandee avec Hibernate : l'identifiant est null avant
     * persistance puis change apres l'insertion. Un hash calcule sur l'id
     * deviendrait donc incoherent si l'entite est placee dans un
     * {@code HashSet} avant d'etre sauvegardee.</p>
     */
    @Override
    public int hashCode() {
        return Objects.hash(getClass());
    }
}
