package com.mohamedelaaraj.todo.common;

import org.springframework.http.HttpStatus;

/**
 * <h2>Exception metier portant un code HTTP</h2>
 *
 * <p>Permet aux services de signaler une erreur en precisant la reponse HTTP
 * attendue, sans dependre du package web. Le gestionnaire global se contente
 * ensuite de traduire l'exception en {@code ProblemDetail}.</p>
 *
 * <p>Elle herite de {@link RuntimeException} pour eviter d'imposer des clauses
 * {@code throws} dans toutes les signatures, ce qui est la convention dans une
 * application Spring.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public class ApiException extends RuntimeException {

    /** Code HTTP a renvoyer au client. */
    private final HttpStatus status;

    /** Identifiant court de la categorie d'erreur, utilise dans l'URI du probleme. */
    private final String errorCode;

    /**
     * @param status    code HTTP associe
     * @param errorCode identifiant de categorie, en minuscules avec tirets
     * @param message   description lisible destinee au client
     */
    public ApiException(HttpStatus status, String errorCode, String message) {
        super(message);
        this.status = status;
        this.errorCode = errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    /**
     * Ressource introuvable ou n'appartenant pas a l'utilisateur.
     *
     * @param resource nom de la ressource, par exemple « Tache »
     * @param id       identifiant recherche
     * @return l'exception correspondante, en 404
     */
    public static ApiException notFound(String resource, Long id) {
        return new ApiException(HttpStatus.NOT_FOUND, "not-found",
                resource + " introuvable : " + id);
    }

    /**
     * Conflit avec une ressource existante.
     *
     * @param message description du conflit
     * @return l'exception correspondante, en 409
     */
    public static ApiException conflict(String message) {
        return new ApiException(HttpStatus.CONFLICT, "conflict", message);
    }

    /**
     * Identifiants de connexion invalides.
     *
     * @return l'exception correspondante, en 401
     */
    public static ApiException invalidCredentials() {
        // Message volontairement vague : preciser si c'est l'email ou le mot de
        // passe qui est errone permettrait d'enumerer les comptes existants.
        return new ApiException(HttpStatus.UNAUTHORIZED, "invalid-credentials",
                "Email ou mot de passe incorrect");
    }
}
