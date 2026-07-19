package com.mohamedelaaraj.todo.common;

import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URI;
import java.time.Instant;
import java.util.stream.Collectors;

/**
 * <h2>Gestionnaire global des exceptions</h2>
 *
 * <p>Centralise la traduction des exceptions en reponses HTTP au format
 * {@link ProblemDetail} (RFC 7807). Les controleurs restent ainsi concentres
 * sur le cas nominal.</p>
 *
 * <p>Spring selectionne la methode dont le type d'exception declare est le plus
 * specifique parmi ceux compatibles : le gestionnaire generique de
 * {@code Exception} ne masque donc jamais les autres.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

    /** Espace de nommage des URI identifiant les categories d'erreur. */
    private static final String ERROR_BASE_URI = "https://api.mohamedelaaraj.com/errors/";

    /**
     * Traite les exceptions metier explicites.
     *
     * @param ex exception levee par un service
     * @return la reponse normalisee correspondante
     */
    @ExceptionHandler(ApiException.class)
    public ProblemDetail handleApiException(ApiException ex) {
        log.warn("Erreur metier [{}] : {}", ex.getErrorCode(), ex.getMessage());
        return build(ex.getStatus(), ex.getErrorCode(), ex.getMessage());
    }

    /**
     * Traite les violations de contraintes sur un corps de requete JSON.
     *
     * @param ex exception portant le resultat de la liaison
     * @return une reponse 400 detaillant chaque champ en faute
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleBodyValidation(MethodArgumentNotValidException ex) {

        // Une requete peut violer plusieurs contraintes : on les agrege toutes
        // plutot que de n'en signaler qu'une, afin d'eviter au client de
        // corriger ses erreurs une par une.
        String detail = ex.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + " : " + error.getDefaultMessage())
                .collect(Collectors.joining(" ; "));

        return build(HttpStatus.BAD_REQUEST, "validation", detail);
    }

    /**
     * Traite les violations de contraintes sur les parametres de requete.
     *
     * @param ex exception contenant les violations
     * @return une reponse 400
     */
    @ExceptionHandler(ConstraintViolationException.class)
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {

        String detail = ex.getConstraintViolations().stream()
                .map(v -> {
                    // Le chemin complet ressemble a "methode.parametre" :
                    // on ne conserve que le nom du parametre.
                    String path = v.getPropertyPath().toString();
                    String field = path.contains(".")
                            ? path.substring(path.lastIndexOf('.') + 1)
                            : path;
                    return field + " : " + v.getMessage();
                })
                .collect(Collectors.joining(" ; "));

        return build(HttpStatus.BAD_REQUEST, "validation", detail);
    }

    /**
     * Traite les valeurs d'enumeration invalides et autres erreurs de conversion.
     *
     * <p>Cas typique : {@code ?status=TERMINE} alors que les valeurs attendues
     * sont TODO, IN_PROGRESS ou DONE. Sans ce gestionnaire, Spring renverrait
     * une erreur 500 peu explicite.</p>
     *
     * @param ex exception de conversion de type
     * @return une reponse 400 indiquant les valeurs acceptees
     */
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {

        String expected = "valeur valide";
        Class<?> required = ex.getRequiredType();

        // Pour une enumeration, on peut lister precisement les valeurs admises.
        if (required != null && required.isEnum()) {
            expected = String.join(", ",
                    java.util.Arrays.stream(required.getEnumConstants())
                            .map(Object::toString)
                            .toArray(String[]::new));
        }

        String detail = "Valeur invalide pour '" + ex.getName()
                + "'. Valeurs attendues : " + expected;

        return build(HttpStatus.BAD_REQUEST, "type-mismatch", detail);
    }

    /**
     * Traite un corps de requete illisible ou mal forme.
     *
     * @param ex exception de deserialisation
     * @return une reponse 400
     */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ProblemDetail handleUnreadableBody(HttpMessageNotReadableException ex) {
        return build(HttpStatus.BAD_REQUEST, "malformed-body",
                "Le corps de la requete est absent ou mal forme");
    }

    /**
     * Filet de securite pour toute exception non anticipee.
     *
     * <p>Garantit qu'aucune trace de pile ne parvient au client : ce serait une
     * fuite d'information exploitable (versions de bibliotheques, chemins
     * internes, structure du code).</p>
     *
     * @param ex exception non prevue
     * @return une reponse 500 au message generique
     */
    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Erreur inattendue", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "internal",
                "Une erreur inattendue est survenue. Merci de reessayer ulterieurement.");
    }

    /**
     * Construit une reponse d'erreur homogene.
     *
     * @param status    code HTTP
     * @param errorCode identifiant de categorie
     * @param detail    description precise
     * @return l'objet de reponse normalise
     */
    private ProblemDetail build(HttpStatus status, String errorCode, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setType(URI.create(ERROR_BASE_URI + errorCode));
        problem.setTitle(status.getReasonPhrase());
        // L'horodatage facilite la correlation entre un incident signale par un
        // utilisateur et les journaux serveur.
        problem.setProperty("timestamp", Instant.now().toString());
        return problem;
    }
}
