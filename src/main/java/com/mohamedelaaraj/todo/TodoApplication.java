package com.mohamedelaaraj.todo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * <h2>Point d'entree de l'API de gestion de taches</h2>
 *
 * <p>{@code @SpringBootApplication} combine trois annotations :</p>
 * <ul>
 *   <li>{@code @Configuration} : la classe peut declarer des beans.</li>
 *   <li>{@code @EnableAutoConfiguration} : Spring Boot configure automatiquement
 *       Tomcat, Hibernate, Jackson et Spring Security selon les dependances
 *       presentes dans le classpath.</li>
 *   <li>{@code @ComponentScan} : scanne {@code com.mohamedelaaraj.todo} et ses
 *       sous-packages pour detecter les composants annotes.</li>
 * </ul>
 *
 * <p>{@code @EnableJpaAuditing} active le remplissage automatique des champs
 * annotes {@code @CreatedDate} et {@code @LastModifiedDate} sur les entites.
 * Sans cette annotation, ces champs resteraient a null.</p>
 *
 * @author Mohamed EL AARAJ
 * @version 1.0.0
 */
@SpringBootApplication
@EnableJpaAuditing
public class TodoApplication {

    /**
     * Demarre le contexte applicatif et le serveur web embarque.
     *
     * @param args arguments de ligne de commande, transmis a Spring.
     *             Exemple : {@code --server.port=9090}
     */
    public static void main(String[] args) {
        SpringApplication.run(TodoApplication.class, args);
    }
}
