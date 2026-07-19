package com.mohamedelaaraj.todo.task.domain;

/**
 * Niveaux de priorite d'une tache.
 *
 * <p>L'ordre de declaration est significatif : {@link #compareTo} suit l'ordre
 * naturel de l'enumeration, ce qui permet de trier de LOW vers URGENT sans
 * comparateur explicite.</p>
 *
 * @author Mohamed EL AARAJ
 */
public enum TaskPriority {

    /** Priorite basse. */
    LOW,

    /** Priorite normale, valeur par defaut. */
    MEDIUM,

    /** Priorite haute. */
    HIGH,

    /** Traitement immediat requis. */
    URGENT
}
