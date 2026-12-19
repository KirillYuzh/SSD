package ru.mtuci.rbpo.lab5.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@Schema(description = "Учётные данные для входа")
public record LoginRequest(
    @Schema(description = "Логин", example = "petrov")
    @NotBlank(message = "значение не должно быть пустым")
    String username,

    @Schema(description = "Пароль", example = "Petrov12345")
    @NotBlank(message = "значение не должно быть пустым")
    String password,

    @Schema(description = "Метка клиента", example = "laptop-01")
    @Size(max = 128, message = "длина метки клиента не более 128 символов")
    String deviceId
) {}
