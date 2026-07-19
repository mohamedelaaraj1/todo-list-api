package com.mohamedelaaraj.todo.security;

import io.swagger.v3.oas.annotations.Parameter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * <h2>Annotation injectant l'utilisateur authentifie</h2>
 *
 * <p>Elle encapsule deux annotations qui seraient sinon repetees sur chaque
 * methode de controleur :</p>
 * <ul>
 *   <li>{@code @AuthenticationPrincipal(expression = "user")} extrait le champ
 *       {@code user} du {@link SecurityUser} place dans le contexte de securite,
 *       livrant directement l'entite metier.</li>
 *   <li>{@code @Parameter(hidden = true)} masque ce parametre dans Swagger : il
 *       n'est pas fourni par le client mais deduit du jeton.</li>
 * </ul>
 *
 * <p>Utilisation :</p>
 * <pre>
 * public List&lt;TaskResponse&gt; list(&#64;CurrentUser User user) { ... }
 * </pre>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
@Documented
@AuthenticationPrincipal(expression = "user")
@Parameter(hidden = true)
public @interface CurrentUser {
}
