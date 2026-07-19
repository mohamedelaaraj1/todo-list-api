package com.mohamedelaaraj.todo.security;

import com.mohamedelaaraj.todo.user.domain.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * <h2>Adaptateur entre l'entite {@link User} et Spring Security</h2>
 *
 * <p>Spring Security manipule des {@code UserDetails}. Plutot que de faire
 * implementer cette interface par l'entite JPA, on interpose cet adaptateur.
 * Trois benefices :</p>
 * <ul>
 *   <li>L'entite reste independante du framework de securite.</li>
 *   <li>Le mot de passe n'est expose que la ou c'est necessaire.</li>
 *   <li>Le modele de donnees peut evoluer sans impacter la couche securite.</li>
 * </ul>
 *
 * <p>L'entite d'origine reste accessible via {@link #getUser()}, ce qui evite
 * aux services de la recharger depuis la base a chaque requete.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public class SecurityUser implements UserDetails {

    /** Entite metier encapsulee. */
    private final transient User user;

    /**
     * @param user entite issue de la base de donnees
     */
    public SecurityUser(User user) {
        this.user = user;
    }

    /**
     * @return l'entite metier sous-jacente
     */
    public User getUser() {
        return user;
    }

    /**
     * @return l'identifiant technique de l'utilisateur
     */
    public Long getId() {
        return user.getId();
    }

    /**
     * Retourne les autorisations accordees.
     *
     * <p>L'application ne definit pas de roles differencies : tout utilisateur
     * authentifie possede les memes droits sur ses propres donnees. On retourne
     * donc un role unique. Une liste vide fonctionnerait aussi, mais un role
     * explicite facilite l'ajout ulterieur d'un role administrateur.</p>
     */
    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(() -> "ROLE_USER");
    }

    @Override
    public String getPassword() {
        return user.getPasswordHash();
    }

    /**
     * <p>Spring Security nomme ce concept « username ». Ici l'identifiant de
     * connexion est l'email.</p>
     */
    @Override
    public String getUsername() {
        return user.getEmail();
    }

    /**
     * <p>Les quatre methodes suivantes retournent {@code true} : l'application
     * ne gere ni expiration de compte, ni verrouillage, ni expiration de mot de
     * passe. Elles constituent des points d'extension si ces besoins
     * apparaissent.</p>
     */
    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }
}
