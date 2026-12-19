package ru.mtuci.rbpo.lab5.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mtuci.rbpo.lab5.api.dto.LoginRequest;
import ru.mtuci.rbpo.lab5.api.dto.RegistrationRequest;
import ru.mtuci.rbpo.lab5.domain.User;
import ru.mtuci.rbpo.lab5.domain.UserStatus;
import ru.mtuci.rbpo.lab5.exception.UnauthorizedException;
import ru.mtuci.rbpo.lab5.repository.UserRepository;

@Service
public class AuthService {

    private final UserService userService;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenPairService tokenPairService;

    public AuthService(
        UserService userService,
        UserRepository userRepository,
        PasswordEncoder passwordEncoder,
        TokenPairService tokenPairService
    ) {
        this.userService = userService;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenPairService = tokenPairService;
    }

    @Transactional
    public TokenPair login(LoginRequest request) {
        String username = request.username().trim();
        User user = userRepository
            .findByUsername(username)
            .filter(existing -> existing.getStatus() == UserStatus.ACTIVE)
            .filter(existing ->
                passwordEncoder.matches(
                    request.password(),
                    existing.getPassword()
                )
            )
            .orElseThrow(() ->
                new UnauthorizedException("Неверный логин или пароль")
            );
        return tokenPairService.issue(user, request.deviceId());
    }

    /**
     * Регистрация и выдача пары выполняются одной транзакцией: если сессию
     * сохранить не удалось, учётная запись тоже не создаётся.
     */
    @Transactional
    public TokenPair register(RegistrationRequest request) {
        User user = userService.register(request);
        return tokenPairService.issue(user, request.deviceId());
    }

    public TokenPair refresh(String refreshToken) {
        return tokenPairService.refresh(refreshToken);
    }
}
