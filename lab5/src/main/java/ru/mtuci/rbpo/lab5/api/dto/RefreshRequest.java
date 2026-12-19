package ru.mtuci.rbpo.lab5.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

@Schema(description = "Запрос обновления пары токенов")
public record RefreshRequest(
    @Schema(description = "Действующий refresh-токен")
    @NotBlank(message = "значение не должно быть пустым")
    String refreshToken
) {}
