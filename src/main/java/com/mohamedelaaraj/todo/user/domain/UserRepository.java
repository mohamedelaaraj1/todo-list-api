package com.mohamedelaaraj.todo.user.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * <h2>Acces aux donnees des utilisateurs</h2>
 *
 * <p>Spring Data genere l'implementation au demarrage : aucune classe concrete
 * a ecrire. Les noms de methodes sont analyses pour deduire la requete
 * correspondante — {@code findByEmail} devient
 * {@code SELECT u FROM User u WHERE u.email = ?1}.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public interface UserRepository extends JpaRepository<User, Long> {

    /**
     * Recherche un utilisateur par son email.
     *
     * <p>Retourne un {@link Optional} plutot que {@code null} : le type rend
     * l'absence explicite dans la signature et force l'appelant a traiter ce cas.</p>
     *
     * @param email adresse recherchee
     * @return l'utilisateur s'il existe
     */
    Optional<User> findByEmail(String email);

    /**
     * Teste l'existence d'un email.
     *
     * <p>Plus efficace que {@code findByEmail(...).isPresent()} : la requete
     * generee est un {@code SELECT COUNT}, sans chargement de l'entite complete.</p>
     *
     * @param email adresse a tester
     * @return {@code true} si un compte utilise deja cette adresse
     */
    boolean existsByEmail(String email);
}
