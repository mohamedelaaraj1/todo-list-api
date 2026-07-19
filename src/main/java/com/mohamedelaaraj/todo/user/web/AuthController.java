package com.mohamedelaaraj.todo.user.web;

import com.mohamedelaaraj.todo.security.CurrentUser;
import com.mohamedelaaraj.todo.user.AuthService;
import com.mohamedelaaraj.todo.user.domain.User;
import com.mohamedelaaraj.todo.user.dto.AuthDtos.AuthResponse;
import com.mohamedelaaraj.todo.user.dto.AuthDtos.LoginRequest;
import com.mohamedelaaraj.todo.user.dto.AuthDtos.RegisterRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * <h2>Controleur d'authentification</h2>
 *
 * <p>Les routes {@code /api/auth/register} et {@code /api/auth/login} sont
 * publiques, conformement a la configuration de securite. La route
 * {@code /api/auth/me} exige en revanche un jeton valide.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Inscription, connexion et profil")
public class AuthController {

    private final AuthService authService;

    /**
     * @param authService service d'authentification
     */
    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /**
     * Cree un compte utilisateur.
     *
     * <p>Le code 201 (Created) est plus precis que 200 pour une creation de
     * ressource.</p>
     *
     * @param request donnees d'inscription
     * @return le jeton d'acces et les informations du compte
     */
    @Operation(summary = "Creer un compte",
            description = "Inscrit un nouvel utilisateur et retourne un jeton d'acces")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Compte cree"),
            @ApiResponse(responseCode = "400", description = "Donnees invalides"),
            @ApiResponse(responseCode = "409", description = "Email deja utilise")
    })
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    /**
     * Authentifie un utilisateur existant.
     *
     * @param request identifiants de connexion
     * @return le jeton d'acces et les informations du compte
     */
    @Operation(summary = "Se connecter",
            description = "Verifie les identifiants et retourne un jeton d'acces")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Connexion reussie"),
            @ApiResponse(responseCode = "401", description = "Identifiants invalides")
    })
    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    /**
     * Retourne le profil de l'utilisateur authentifie.
     *
     * <p>Utile au client pour verifier la validite d'un jeton conserve
     * localement au demarrage de l'application.</p>
     *
     * @param user utilisateur deduit du jeton
     * @return les informations du compte
     */
    @Operation(summary = "Profil courant",
            description = "Retourne les informations de l'utilisateur authentifie")
    @ApiResponse(responseCode = "200", description = "Profil retourne")
    @GetMapping("/me")
    public Map<String, Object> me(@CurrentUser User user) {
        return Map.of(
                "userId", user.getId(),
                "email", user.getEmail(),
                "displayName", user.getDisplayName(),
                "createdAt", user.getCreatedAt());
    }
}
