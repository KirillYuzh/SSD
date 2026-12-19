package ru.mtuci.rbpo.lab5.service;

import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mtuci.rbpo.lab5.domain.SessionStatus;
import ru.mtuci.rbpo.lab5.domain.User;
import ru.mtuci.rbpo.lab5.domain.UserSession;
import ru.mtuci.rbpo.lab5.domain.UserStatus;
import ru.mtuci.rbpo.lab5.exception.UnauthorizedException;
import ru.mtuci.rbpo.lab5.repository.UserRepository;
import ru.mtuci.rbpo.lab5.repository.UserSessionRepository;
import ru.mtuci.rbpo.lab5.security.JwtService;

@Service
@Transactional(readOnly = true)
public class TokenPairService {

    private final JwtService jwtService;
    private final UserSessionRepository sessionRepository;
    private final UserRepository userRepository;

    public TokenPairService(
        JwtService jwtService,
        UserSessionRepository sessionRepository,
        UserRepository userRepository
    ) {
        this.jwtService = jwtService;
        this.sessionRepository = sessionRepository;
        this.userRepository = userRepository;
    }

    /**
     * Выдаёт новую пару токенов и сохраняет сессию ACTIVE. Пара возвращается
     * только после успешной записи в базу.
     */
    @Transactional
    public TokenPair issue(User user, String deviceId) {
        return createPair(user.getUsername(), normalizeDeviceId(deviceId));
    }

    /**
     * Одним обновлением пользуется только одна транзакция: строка сессии
     * блокируется. Повторное предъявление USED-сессии отзывает её, и это
     * изменение фиксируется, хотя клиент получает отказ.
     */
    @Transactional(noRollbackFor = UnauthorizedException.class)
    public TokenPair refresh(String refreshToken) {
        JwtService.TokenClaims claims = jwtService.validateRefreshToken(
            refreshToken
        );
        UserSession session = sessionRepository
            .findByRefreshTokenForUpdate(refreshToken)
            .orElseThrow(() ->
                new UnauthorizedException("Refresh-сессия не найдена")
            );
        if (!claims.username().equals(session.getUsername())) {
            throw new UnauthorizedException(
                "Refresh-токен не принадлежит сессии"
            );
        }
        Instant now = Instant.now();
        if (session.getStatus() == SessionStatus.USED) {
            if (session.getRefreshTokenExpiry().isAfter(now)) {
                session.setStatus(SessionStatus.REVOKED);
                sessionRepository.saveAndFlush(session);
            }
            throw new UnauthorizedException("Refresh-токен уже использован");
        }
        if (session.getStatus() != SessionStatus.ACTIVE) {
            throw new UnauthorizedException("Refresh-сессия отозвана");
        }
        if (!session.getRefreshTokenExpiry().isAfter(now)) {
            throw new UnauthorizedException(
                "Срок действия refresh-токена истёк"
            );
        }
        User user = userRepository
            .findByUsername(session.getUsername())
            .filter(existing -> existing.getStatus() == UserStatus.ACTIVE)
            .orElseThrow(() ->
                new UnauthorizedException("Учётная запись недоступна")
            );
        session.setStatus(SessionStatus.USED);
        return createPair(user.getUsername(), session.getDeviceId());
    }

    private TokenPair createPair(String username, String deviceId) {
        JwtService.IssuedToken access = jwtService.createAccessToken(
            username
        );
        JwtService.IssuedToken refresh = jwtService.createRefreshToken(
            username
        );
        sessionRepository.saveAndFlush(
            new UserSession(
                username,
                deviceId,
                access.value(),
                refresh.value(),
                access.expiresAt(),
                refresh.expiresAt(),
                SessionStatus.ACTIVE
            )
        );
        return new TokenPair(access.value(), refresh.value());
    }

    private static String normalizeDeviceId(String deviceId) {
        if (deviceId == null) {
            return null;
        }
        String trimmed = deviceId.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
