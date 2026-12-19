package ru.mtuci.rbpo.lab5.api;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.mtuci.rbpo.lab5.api.dto.LoginRequest;
import ru.mtuci.rbpo.lab5.api.dto.RefreshRequest;
import ru.mtuci.rbpo.lab5.api.dto.RegistrationRequest;
import ru.mtuci.rbpo.lab5.api.dto.TokenPairResponse;
import ru.mtuci.rbpo.lab5.api.dto.UserResponse;
import ru.mtuci.rbpo.lab5.domain.User;
import ru.mtuci.rbpo.lab5.service.AuthService;
import ru.mtuci.rbpo.lab5.service.TokenPair;
import ru.mtuci.rbpo.lab5.service.UserService;

@RestController
@RequestMapping({ "/api/auth", "/auth" })
@Tag(
    name = "Аутентификация",
    description = "Вход, регистрация, обновление пары JWT и текущая учётная запись"
)
public class AuthController {

    private final AuthService authService;
    private final UserService userService;

    public AuthController(AuthService authService, UserService userService) {
        this.authService = authService;
        this.userService = userService;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(operationId = "login", summary = "Войти и получить пару токенов")
    @ApiResponse(responseCode = "200", description = "Пара токенов выдана")
    public TokenPairResponse login(@Valid @RequestBody LoginRequest request) {
        return toResponse(authService.login(request));
    }

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(
        operationId = "register",
        summary = "Зарегистрировать заявителя и получить пару токенов"
    )
    @ApiResponse(
        responseCode = "201",
        description = "Учётная запись создана, пара токенов выдана"
    )
    public ResponseEntity<TokenPairResponse> register(
        @Valid @RequestBody RegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(
            toResponse(authService.register(request))
        );
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(
        operationId = "refresh",
        summary = "Обменять действующий refresh-токен на новую пару"
    )
    @ApiResponse(responseCode = "200", description = "Пара токенов обновлена")
    public TokenPairResponse refresh(
        @Valid @RequestBody RefreshRequest request
    ) {
        return toResponse(authService.refresh(request.refreshToken()));
    }

    @GetMapping("/me")
    @Operation(operationId = "currentUser", summary = "Текущая учётная запись")
    public UserResponse current(Authentication authentication) {
        return toResponse(userService.findByUsername(authentication.getName()));
    }

    private static TokenPairResponse toResponse(TokenPair pair) {
        return new TokenPairResponse(pair.accessToken(), pair.refreshToken());
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
            user.getId(),
            user.getUsername(),
            user.getFullName(),
            user.getEmail(),
            user.getRole(),
            user.getStatus()
        );
    }
}
