package ru.mtuci.rbpo.lab5.api.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Пара JWT-токенов")
public record TokenPairResponse(
    @Schema(description = "Access-токен") String accessToken,

    @Schema(description = "Refresh-токен") String refreshToken
) {}
