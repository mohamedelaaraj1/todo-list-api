package com.mohamedelaaraj.todo.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

/**
 * <h2>Service de generation et de validation des jetons JWT</h2>
 *
 * <h3>Anatomie d'un JWT</h3>
 * <p>Un jeton se compose de trois segments encodes en Base64URL et separes par
 * des points :</p>
 * <pre>
 *   eyJhbGciOiJIUzI1NiJ9 . eyJzdWIiOiIxIiwiZXhwIjoxNzUwfQ . 4f2a8b...
 *   ^^^^^^^^^^^^^^^^^^^^   ^^^^^^^^^^^^^^^^^^^^^^^^^^^^^^   ^^^^^^^
 *   header (algorithme)    payload (claims)                 signature
 * </pre>
 *
 * <p><b>Point de securite fondamental :</b> le payload est encode, <b>pas
 * chiffre</b>. N'importe qui peut le decoder et lire son contenu. On n'y place
 * donc jamais d'information sensible. La signature ne garantit pas la
 * confidentialite mais l'integrite : elle permet de detecter toute
 * modification.</p>
 *
 * <h3>Pourquoi stocker l'identifiant plutot que l'email dans le sujet ?</h3>
 * <p>L'identifiant technique est immuable. Si un utilisateur change d'email,
 * les jetons deja emis restent valides et continuent de designer le bon
 * compte.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Service
public class JwtService {

    private static final Logger log = LoggerFactory.getLogger(JwtService.class);

    /** Nom du claim personnalise portant l'email, utile cote client. */
    private static final String CLAIM_EMAIL = "email";

    /** Cle de signature derivee du secret configure. */
    private final SecretKey signingKey;

    /** Duree de validite d'un jeton, en secondes. */
    private final long expirationSeconds;

    /**
     * Construit le service a partir de la configuration.
     *
     * <p>La cle est derivee une seule fois au demarrage plutot qu'a chaque
     * appel : {@code hmacShaKeyFor} effectue des verifications de longueur qu'il
     * serait inutile de repeter des milliers de fois par minute.</p>
     *
     * @param secret            secret partage, au minimum 32 caracteres
     * @param expirationSeconds duree de validite des jetons emis
     * @throws IllegalArgumentException si le secret est trop court pour HS256
     */
    public JwtService(
            @Value("${app.jwt.secret}") String secret,
            @Value("${app.jwt.expiration-seconds}") long expirationSeconds) {

        // HS256 exige une cle d'au moins 256 bits, soit 32 octets. JJWT leve
        // une exception explicite si le secret est plus court : on ne cherche
        // pas a contourner cette regle, elle protege contre les attaques par
        // force brute sur la signature.
        this.signingKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
        this.expirationSeconds = expirationSeconds;
    }

    /**
     * Emet un jeton signe pour un utilisateur.
     *
     * @param userId identifiant technique, place dans le claim {@code sub}
     * @param email  email, place dans un claim personnalise
     * @return le jeton compact, prêt a etre transmis au client
     */
    public String generateToken(Long userId, String email) {
        Instant now = Instant.now();
        Instant expiry = now.plusSeconds(expirationSeconds);

        return Jwts.builder()
                // "sub" (subject) est un claim standard identifiant le porteur.
                .subject(String.valueOf(userId))
                .claim(CLAIM_EMAIL, email)
                // "iat" (issued at) horodate l'emission.
                .issuedAt(Date.from(now))
                // "exp" (expiration) est verifie automatiquement au parsing.
                .expiration(Date.from(expiry))
                .signWith(signingKey)
                .compact();
    }

    /**
     * Verifie la signature et l'expiration d'un jeton, puis en extrait
     * l'identifiant utilisateur.
     *
     * <p>{@code parseSignedClaims} rejette systematiquement un jeton dont la
     * signature ne correspond pas ou dont la date d'expiration est depassee.
     * Il rejette egalement les jetons non signes, ce qui protege de l'attaque
     * bien connue consistant a forcer l'algorithme a {@code none}.</p>
     *
     * @param token jeton a valider
     * @return l'identifiant utilisateur, ou {@code null} si le jeton est invalide
     */
    public Long extractUserId(String token) {
        try {
            Claims claims = Jwts.parser()
                    .verifyWith(signingKey)
                    .build()
                    .parseSignedClaims(token)
                    .getPayload();

            return Long.valueOf(claims.getSubject());

        } catch (JwtException | IllegalArgumentException e) {
            // Un jeton invalide est un evenement courant (expiration naturelle,
            // tentative d'intrusion). On journalise en DEBUG pour ne pas saturer
            // les logs de production, et on retourne null : le filtre traitera
            // la requete comme non authentifiee.
            log.debug("Jeton rejete : {}", e.getMessage());
            return null;
        }
    }
}
