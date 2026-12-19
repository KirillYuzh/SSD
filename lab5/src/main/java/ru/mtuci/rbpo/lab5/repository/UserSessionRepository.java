package ru.mtuci.rbpo.lab5.repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.mtuci.rbpo.lab5.domain.UserSession;

public interface UserSessionRepository
    extends JpaRepository<UserSession, UUID>
{
    /**
     * Блокировка строки не даёт двум параллельным обновлениям принять один
     * и тот же refresh: второе обращение увидит уже изменённый статус.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from UserSession s where s.refreshToken = :refreshToken")
    Optional<UserSession> findByRefreshTokenForUpdate(
        @Param("refreshToken") String refreshToken
    );
}
