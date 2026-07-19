package com.mohamedelaaraj.todo.task.domain;

/**
 * Etats possibles d'une tache.
 *
 * <p>Stocke en base sous forme de chaine ({@code EnumType.STRING}) et non
 * d'entier ordinal. Avec {@code ORDINAL}, inserer une nouvelle valeur au milieu
 * de l'enumeration decalerait silencieusement toutes les donnees existantes.
 * Le stockage textuel rend aussi la base lisible directement en SQL.</p>
 *
 * @author Mohamed EL AARAJ
 */
public enum TaskStatus {

    /** Tache creee, pas encore commencee. */
    TODO,

    /** Tache en cours de realisation. */
    IN_PROGRESS,

    /** Tache terminee. */
    DONE
}
