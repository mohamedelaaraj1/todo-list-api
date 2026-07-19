package com.mohamedelaaraj.todo.config;

import com.mohamedelaaraj.todo.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

/**
 * <h2>Configuration de Spring Security</h2>
 *
 * <p>Definit la chaine de filtres, les routes publiques et la strategie de
 * session.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtFilter;

    /**
     * @param jwtFilter filtre d'authentification par jeton
     */
    public SecurityConfig(JwtAuthenticationFilter jwtFilter) {
        this.jwtFilter = jwtFilter;
    }

    /**
     * Declare l'encodeur de mots de passe.
     *
     * <p>BCrypt integre son propre sel aleatoire : deux utilisateurs ayant le
     * meme mot de passe produiront des empreintes differentes. Il est aussi
     * volontairement lent, ce qui rend les attaques par force brute couteuses.
     * Le facteur de cout 10 (valeur par defaut) represente environ 100 ms par
     * verification, un bon equilibre entre securite et experience utilisateur.</p>
     *
     * @return l'encodeur utilise a l'inscription et a la connexion
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    /**
     * Construit la chaine de filtres de securite.
     *
     * @param http constructeur de configuration fourni par Spring
     * @return la chaine configuree
     * @throws Exception si la configuration est invalide
     */
    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                // La protection CSRF vise les attaques exploitant les cookies
                // envoyes automatiquement par le navigateur. Une API sans etat
                // authentifiee par en-tete Authorization n'y est pas exposee :
                // un site tiers ne peut pas forger cet en-tete. On la desactive
                // donc en connaissance de cause.
                .csrf(csrf -> csrf.disable())

                // STATELESS interdit la creation de HttpSession. Chaque requete
                // doit porter son jeton. C'est ce qui rend l'API horizontalement
                // scalable : n'importe quelle instance peut traiter n'importe
                // quelle requete, sans session partagee.
                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

                .authorizeHttpRequests(auth -> auth
                        // Routes publiques : inscription et connexion.
                        .requestMatchers("/api/auth/**").permitAll()

                        // Console H2, documentation et supervision.
                        .requestMatchers("/h2-console/**").permitAll()
                        .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**").permitAll()
                        .requestMatchers("/actuator/health", "/actuator/info").permitAll()

                        // Interface web statique.
                        .requestMatchers(HttpMethod.GET, "/", "/index.html", "/*.css", "/*.js").permitAll()

                        // Tout le reste exige une authentification. Cette regle
                        // doit imperativement rester en derniere position :
                        // les regles sont evaluees dans l'ordre de declaration.
                        .anyRequest().authenticated())

                // Sans point d'entree explicite, Spring redirige vers une page
                // de connexion HTML. Pour une API, on veut un 401 exploitable
                // par le client.
                .exceptionHandling(ex ->
                        ex.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))

                // La console H2 s'affiche dans une frame. La politique par
                // defaut (X-Frame-Options: DENY) la bloquerait. Cette exception
                // ne concerne que le developpement local.
                .headers(headers -> headers.frameOptions(frame -> frame.sameOrigin()))

                // Notre filtre s'execute AVANT le filtre d'authentification par
                // formulaire, afin que le contexte de securite soit deja
                // renseigne quand la chaine evalue les autorisations.
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
