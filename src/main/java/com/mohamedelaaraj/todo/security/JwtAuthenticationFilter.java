package com.mohamedelaaraj.todo.security;

import com.mohamedelaaraj.todo.user.domain.User;
import com.mohamedelaaraj.todo.user.domain.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Optional;

/**
 * <h2>Filtre d'authentification par jeton JWT</h2>
 *
 * <p>Ce filtre s'execute avant le controleur sur chaque requete entrante. Son
 * role : lire l'en-tete {@code Authorization}, valider le jeton et renseigner
 * le contexte de securite de Spring.</p>
 *
 * <h3>Pourquoi etendre OncePerRequestFilter ?</h3>
 * <p>Un filtre servlet classique peut etre invoque plusieurs fois pour une meme
 * requete, notamment lors d'un {@code forward} interne (page d'erreur, vue
 * technique). {@link OncePerRequestFilter} garantit une execution unique, ce qui
 * evite un travail redondant et des comportements difficiles a diagnostiquer.</p>
 *
 * <h3>Comportement en cas de jeton absent ou invalide</h3>
 * <p>Le filtre ne rejette jamais la requete lui-meme : il se contente de ne pas
 * authentifier. C'est ensuite la chaine de securite qui decide, selon les regles
 * declarees dans {@code SecurityConfig}, si la route exige une authentification.
 * Cette separation permet aux routes publiques de fonctionner meme avec un
 * jeton expire dans l'en-tete.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    /** Prefixe standard du schema d'authentification Bearer (RFC 6750). */
    private static final String BEARER_PREFIX = "Bearer ";

    /** Nom de l'en-tete HTTP portant le jeton. */
    private static final String AUTH_HEADER = "Authorization";

    private final JwtService jwtService;
    private final UserRepository userRepository;

    /**
     * @param jwtService     service de validation des jetons
     * @param userRepository acces aux utilisateurs pour recharger l'entite
     */
    public JwtAuthenticationFilter(JwtService jwtService, UserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    /**
     * Traite une requete entrante.
     *
     * @param request     requete HTTP
     * @param response    reponse HTTP
     * @param filterChain suite de la chaine de filtres
     */
    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        // Etape 1 : extraire le jeton de l'en-tete Authorization.
        String token = extractToken(request);

        // Etape 2 : n'authentifier que si un jeton est present ET qu'aucune
        // authentification n'a deja ete etablie. Cette seconde condition evite
        // d'ecraser une authentification posee par un autre filtre en amont.
        if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {

            Long userId = jwtService.extractUserId(token);

            if (userId != null) {
                // Le jeton est valide : on recharge l'utilisateur depuis la base.
                //
                // Pourquoi relire en base plutot que se fier au seul jeton ?
                // Parce qu'un compte peut avoir ete supprime depuis l'emission.
                // Sans cette verification, un jeton encore valide donnerait
                // acces a un compte inexistant, et les requetes suivantes
                // echoueraient de maniere obscure.
                Optional<User> user = userRepository.findById(userId);

                user.ifPresent(u -> authenticate(u, request));
            }
        }

        // Etape 3 : poursuivre la chaine dans tous les cas. Ne pas appeler
        // doFilter() bloquerait la requete sans reponse, provoquant un timeout
        // cote client.
        filterChain.doFilter(request, response);
    }

    /**
     * Renseigne le contexte de securite pour la requete courante.
     *
     * <p>Le contexte est stocke dans une variable de type {@code ThreadLocal} :
     * il est donc propre au thread traitant la requete et automatiquement
     * isole des requetes concurrentes.</p>
     *
     * @param user    utilisateur authentifie
     * @param request requete, utilisee pour tracer l'adresse IP et la session
     */
    private void authenticate(User user, HttpServletRequest request) {
        SecurityUser principal = new SecurityUser(user);

        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        principal,
                        // Aucun mot de passe : l'authentification par jeton est
                        // deja etablie, les identifiants ne sont plus requis.
                        null,
                        principal.getAuthorities());

        authentication.setDetails(
                new WebAuthenticationDetailsSource().buildDetails(request));

        SecurityContextHolder.getContext().setAuthentication(authentication);
    }

    /**
     * Extrait le jeton de l'en-tete {@code Authorization}.
     *
     * <p>Format attendu : {@code Authorization: Bearer <jeton>}</p>
     *
     * @param request requete entrante
     * @return le jeton sans son prefixe, ou {@code null} si l'en-tete est absent
     *         ou mal forme
     */
    private String extractToken(HttpServletRequest request) {
        String header = request.getHeader(AUTH_HEADER);

        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            return null;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();

        // Un en-tete reduit a "Bearer " sans jeton produirait une chaine vide :
        // on la traite comme une absence de jeton.
        return token.isEmpty() ? null : token;
    }
}
