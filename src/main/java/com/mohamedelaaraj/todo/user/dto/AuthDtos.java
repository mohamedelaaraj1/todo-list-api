package com.mohamedelaaraj.todo.user.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * <h2>Objets de transfert lies a l'authentification</h2>
 *
 * <p>Regroupes dans une classe conteneur pour eviter de multiplier les fichiers
 * de quelques lignes. Les records imbriques sont implicitement
 * {@code static} : ils n'ont donc aucune reference vers la classe englobante.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public final class AuthDtos {

    /** Classe utilitaire : instanciation interdite. */
    private AuthDtos() {
    }

    /**
     * Requete d'inscription.
     *
     * @param email       adresse email, doit etre unique
     * @param password    mot de passe en clair, encode avant stockage
     * @param displayName nom affiche dans l'interface
     */
    @Schema(description = "Donnees d'inscription")
    public record RegisterRequest(

            @Schema(example = "mohamed@example.com")
            @NotBlank(message = "L'email est obligatoire")
            @Email(message = "Format d'email invalide")
            @Size(max = 180, message = "L'email ne peut pas depasser 180 caracteres")
            String email,

            /*
             * Minimum 8 caracteres, conformement aux recommandations du NIST
             * (SP 800-63B). Ce guide deconseille en revanche d'imposer des
             * regles de composition (majuscule, chiffre, symbole) : elles
             * poussent les utilisateurs vers des motifs previsibles du type
             * "Password1!". La longueur est le facteur determinant.
             *
             * La borne haute de 72 n'est pas arbitraire : BCrypt ignore
             * silencieusement les octets au-dela du 72e. Sans cette limite, deux
             * mots de passe differents partageant les 72 premiers octets
             * seraient consideres identiques a la connexion.
             */
            @Schema(example = "motdepasse123")
            @NotBlank(message = "Le mot de passe est obligatoire")
            @Size(min = 8, max = 72, message = "Le mot de passe doit contenir entre 8 et 72 caracteres")
            String password,

            @Schema(example = "Mohamed EL AARAJ")
            @NotBlank(message = "Le nom est obligatoire")
            @Size(max = 100, message = "Le nom ne peut pas depasser 100 caracteres")
            String displayName) {
    }

    /**
     * Requete de connexion.
     *
     * @param email    adresse email
     * @param password mot de passe en clair
     */
    @Schema(description = "Identifiants de connexion")
    public record LoginRequest(

            @Schema(example = "mohamed@example.com")
            @NotBlank(message = "L'email est obligatoire")
            @Email(message = "Format d'email invalide")
            String email,

            @Schema(example = "motdepasse123")
            @NotBlank(message = "Le mot de passe est obligatoire")
            String password) {
    }

    /**
     * Reponse retournee apres une authentification reussie.
     *
     * @param token       jeton JWT a placer dans l'en-tete Authorization
     * @param tokenType   schema d'authentification, toujours « Bearer »
     * @param expiresIn   duree de validite restante, en secondes
     * @param userId      identifiant de l'utilisateur
     * @param email       email de l'utilisateur
     * @param displayName nom affiche
     */
    @Schema(description = "Jeton d'acces et informations du compte")
    public record AuthResponse(
            String token,
            String tokenType,
            long expiresIn,
            Long userId,
            String email,
            String displayName) {

        /**
         * Fabrique une reponse avec le type de jeton standard.
         *
         * @param token       jeton emis
         * @param expiresIn   duree de validite en secondes
         * @param userId      identifiant utilisateur
         * @param email       email
         * @param displayName nom affiche
         * @return la reponse prête a etre serialisee
         */
        public static AuthResponse of(String token, long expiresIn, Long userId,
                                      String email, String displayName) {
            return new AuthResponse(token, "Bearer", expiresIn, userId, email, displayName);
        }
    }
}
