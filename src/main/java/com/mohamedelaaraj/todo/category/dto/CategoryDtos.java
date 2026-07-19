package com.mohamedelaaraj.todo.category.dto;

import com.mohamedelaaraj.todo.category.domain.Category;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * <h2>Objets de transfert lies aux categories</h2>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public final class CategoryDtos {

    /** Classe utilitaire : instanciation interdite. */
    private CategoryDtos() {
    }

    /**
     * Requete de creation ou de modification d'une categorie.
     *
     * @param name  libelle
     * @param color couleur hexadecimale, gris par defaut
     */
    @Schema(description = "Donnees d'une categorie")
    public record CategoryRequest(

            @Schema(example = "Travail")
            @NotBlank(message = "Le nom est obligatoire")
            @Size(max = 60, message = "Le nom ne peut pas depasser 60 caracteres")
            String name,

            /*
             * L'expression ^#[0-9a-fA-F]{6}$ impose le diese, contrairement au
             * projet QR code ou il etait optionnel. La raison : cette valeur est
             * injectee telle quelle dans du CSS cote interface. Un format strict
             * evite d'avoir a normaliser a l'affichage.
             */
            @Schema(example = "#14919B")
            @Pattern(regexp = "^#[0-9a-fA-F]{6}$", message = "Format attendu : #RRGGBB")
            String color) {

        /** Applique la couleur par defaut si aucune n'est fournie. */
        public CategoryRequest {
            if (color == null || color.isBlank()) {
                color = "#64777E";
            }
        }
    }

    /**
     * Representation d'une categorie renvoyee par l'API.
     *
     * @param id        identifiant
     * @param name      libelle
     * @param color     couleur hexadecimale
     * @param taskCount nombre de taches rattachees
     */
    @Schema(description = "Categorie")
    public record CategoryResponse(
            Long id,
            String name,
            String color,
            long taskCount) {

        /**
         * Convertit une entite en DTO.
         *
         * @param category  entite source
         * @param taskCount nombre de taches rattachees, calcule par le service
         * @return le DTO correspondant
         */
        public static CategoryResponse from(Category category, long taskCount) {
            return new CategoryResponse(
                    category.getId(),
                    category.getName(),
                    category.getColor(),
                    taskCount);
        }
    }
}
