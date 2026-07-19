package com.mohamedelaaraj.todo.category.web;

import com.mohamedelaaraj.todo.category.CategoryService;
import com.mohamedelaaraj.todo.category.dto.CategoryDtos.CategoryRequest;
import com.mohamedelaaraj.todo.category.dto.CategoryDtos.CategoryResponse;
import com.mohamedelaaraj.todo.security.CurrentUser;
import com.mohamedelaaraj.todo.user.domain.User;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * <h2>Controleur des categories</h2>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/categories")
@Tag(name = "Categories", description = "Gestion des categories de taches")
public class CategoryController {

    private final CategoryService categoryService;

    /**
     * @param categoryService service metier des categories
     */
    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    /**
     * Liste les categories de l'utilisateur.
     *
     * <p>Pas de pagination ici : le nombre de categories par utilisateur reste
     * naturellement faible, et l'interface a besoin de la liste complete pour
     * alimenter ses menus deroulants.</p>
     *
     * @param user utilisateur deduit du jeton
     * @return les categories triees par nom
     */
    @Operation(summary = "Lister les categories")
    @GetMapping
    public List<CategoryResponse> list(@CurrentUser User user) {
        return categoryService.findAll(user);
    }

    /**
     * Cree une categorie.
     *
     * @param request donnees de la categorie
     * @param user    utilisateur deduit du jeton
     * @return la categorie creee
     */
    @Operation(summary = "Creer une categorie")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Categorie creee"),
            @ApiResponse(responseCode = "409", description = "Nom deja utilise")
    })
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryResponse create(@Valid @RequestBody CategoryRequest request,
                                   @CurrentUser User user) {
        return categoryService.create(request, user);
    }

    /**
     * Modifie une categorie.
     *
     * @param id      identifiant de la categorie
     * @param request nouvelles donnees
     * @param user    utilisateur deduit du jeton
     * @return la categorie mise a jour
     */
    @Operation(summary = "Modifier une categorie")
    @PutMapping("/{id}")
    public CategoryResponse update(@PathVariable Long id,
                                   @Valid @RequestBody CategoryRequest request,
                                   @CurrentUser User user) {
        return categoryService.update(id, request, user);
    }

    /**
     * Supprime une categorie.
     *
     * <p>Les taches rattachees sont conservees : leur categorie passe
     * simplement a null.</p>
     *
     * @param id   identifiant de la categorie
     * @param user utilisateur deduit du jeton
     */
    @Operation(summary = "Supprimer une categorie",
            description = "Les taches rattachees sont conservees et detachees")
    @ApiResponse(responseCode = "204", description = "Categorie supprimee")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @CurrentUser User user) {
        categoryService.delete(id, user);
    }
}
