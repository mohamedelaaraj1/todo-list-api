package com.mohamedelaaraj.todo.user;

import com.mohamedelaaraj.todo.common.ApiException;
import com.mohamedelaaraj.todo.security.JwtService;
import com.mohamedelaaraj.todo.user.domain.User;
import com.mohamedelaaraj.todo.user.domain.UserRepository;
import com.mohamedelaaraj.todo.user.dto.AuthDtos.AuthResponse;
import com.mohamedelaaraj.todo.user.dto.AuthDtos.LoginRequest;
import com.mohamedelaaraj.todo.user.dto.AuthDtos.RegisterRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <h2>Service d'inscription et de connexion</h2>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final long expirationSeconds;

    /**
     * @param userRepository    acces aux utilisateurs
     * @param passwordEncoder   encodeur BCrypt
     * @param jwtService        service d'emission de jetons
     * @param expirationSeconds duree de validite des jetons
     */
    public AuthService(UserRepository userRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       @Value("${app.jwt.expiration-seconds}") long expirationSeconds) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.expirationSeconds = expirationSeconds;
    }

    /**
     * Cree un compte et retourne un jeton d'acces.
     *
     * <h3>Double verification de l'unicite</h3>
     * <p>L'email est verifie deux fois : une fois en amont pour produire un
     * message clair, et une seconde fois implicitement via la contrainte SQL.
     * Cette redondance est volontaire. Entre le test applicatif et l'insertion,
     * une requete concurrente peut inserer le meme email : seule la contrainte
     * de base l'empeche reellement. Le test prealable ne sert qu'au confort du
     * message d'erreur.</p>
     *
     * @param request donnees d'inscription validees
     * @return le jeton et les informations du compte cree
     * @throws ApiException en 409 si l'email est deja utilise
     */
    @Transactional
    public AuthResponse register(RegisterRequest request) {

        // Normalisation : les emails sont insensibles a la casse en pratique.
        // Sans cette etape, "Mohamed@x.com" et "mohamed@x.com" creeraient deux
        // comptes distincts, ce qui deroute les utilisateurs.
        String email = request.email().trim().toLowerCase();

        if (userRepository.existsByEmail(email)) {
            throw ApiException.conflict("Un compte existe deja avec cet email");
        }

        // Le mot de passe est encode immediatement. La variable contenant le
        // mot de passe en clair n'est jamais journalisee ni conservee.
        String hash = passwordEncoder.encode(request.password());

        User user = new User(email, hash, request.displayName().trim());

        try {
            user = userRepository.save(user);
        } catch (DataIntegrityViolationException e) {
            // Filet de securite contre la condition de concurrence decrite
            // ci-dessus : deux inscriptions simultanees avec le meme email.
            throw ApiException.conflict("Un compte existe deja avec cet email");
        }

        log.info("Nouveau compte cree : {}", email);

        return buildResponse(user);
    }

    /**
     * Authentifie un utilisateur et retourne un jeton d'acces.
     *
     * <h3>Protection contre l'enumeration de comptes</h3>
     * <p>Les deux cas d'echec — email inconnu et mot de passe errone —
     * produisent exactement la meme reponse. Distinguer les deux permettrait de
     * determiner quelles adresses possedent un compte, information exploitable
     * pour cibler des attaques.</p>
     *
     * <p>La verification BCrypt est executee meme lorsque l'utilisateur n'existe
     * pas, contre une empreinte factice. Sans cette precaution, le temps de
     * reponse serait nettement plus court pour un email inconnu, ce qui
     * permettrait la meme enumeration par mesure de latence.</p>
     *
     * @param request identifiants de connexion
     * @return le jeton et les informations du compte
     * @throws ApiException en 401 si les identifiants sont invalides
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {

        String email = request.email().trim().toLowerCase();

        User user = userRepository.findByEmail(email).orElse(null);

        if (user == null) {
            // Empreinte factice au format BCrypt valide. La verification echoue
            // toujours, mais consomme un temps de calcul comparable au cas
            // nominal, ce qui neutralise les attaques temporelles.
            passwordEncoder.matches(request.password(),
                    "$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17lhWy");
            throw ApiException.invalidCredentials();
        }

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Echec de connexion pour {}", email);
            throw ApiException.invalidCredentials();
        }

        return buildResponse(user);
    }

    /**
     * Assemble la reponse d'authentification.
     *
     * @param user utilisateur authentifie
     * @return la reponse contenant le jeton emis
     */
    private AuthResponse buildResponse(User user) {
        String token = jwtService.generateToken(user.getId(), user.getEmail());

        return AuthResponse.of(token, expirationSeconds, user.getId(),
                user.getEmail(), user.getDisplayName());
    }
}
