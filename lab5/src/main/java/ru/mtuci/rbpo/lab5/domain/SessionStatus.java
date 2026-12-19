package ru.mtuci.rbpo.lab5.domain;

/**
 * Состояние refresh-сессии
 */
public enum SessionStatus {
    /** Refresh ещё не использован и не отозван */
    ACTIVE,

    /** Refresh успешно применён для обновления пары */
    USED,

    /** Refresh отозван */
    REVOKED,
}
