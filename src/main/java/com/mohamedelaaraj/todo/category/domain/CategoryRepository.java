package com.mohamedelaaraj.todo.category.domain;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * <h2>Acces aux donnees des categories</h2>
 *
 * <p>Toutes les methodes filtrent sur le proprietaire. C'est le mecanisme
 * d'isolation entre utilisateurs : il n'existe volontairement aucune methode
 * permettant de charger une categorie par son seul identifiant, ce qui rendrait
 * possible l'acces aux donnees d'autrui en devinant un identifiant.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
public interface CategoryRepository extends JpaRepository<Category, Long> {

    /**
     * Liste les categories d'un utilisateur, triees par nom.
     *
     * @param ownerId identifiant du proprietaire
     * @return les categories, eventuellement vide
     */
    List<Category> findByOwnerIdOrderByNameAsc(Long ownerId);

    /**
     * Charge une categorie en verifiant qu'elle appartient bien a l'utilisateur.
     *
     * <p>Le filtre sur le proprietaire fait partie de la requete SQL, il n'est
     * pas applique apres coup en Java. Un identifiant appartenant a un autre
     * utilisateur produit donc un {@link Optional} vide, indistinguable d'un
     * identifiant inexistant. C'est volontaire : cela empeche de deduire
     * l'existence d'une ressource par difference de reponse.</p>
     *
     * @param id      identifiant de la categorie
     * @param ownerId identifiant du proprietaire attendu
     * @return la categorie si elle existe et appartient a l'utilisateur
     */
    Optional<Category> findByIdAndOwnerId(Long id, Long ownerId);

    /**
     * Verifie si un nom est deja utilise par cet utilisateur.
     *
     * @param name    nom recherche
     * @param ownerId identifiant du proprietaire
     * @return {@code true} si une categorie porte deja ce nom
     */
    boolean existsByNameAndOwnerId(String name, Long ownerId);
}
