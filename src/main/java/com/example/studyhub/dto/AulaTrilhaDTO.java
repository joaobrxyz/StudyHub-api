package com.example.studyhub.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AulaTrilhaDTO(
        @NotBlank(message = "O id do vídeo é obrigatório.")
        @Pattern(regexp = "[A-Za-z0-9_-]{11}", message = "Informe só o id do vídeo no YouTube (11 caracteres).")
        String videoId,

        @NotBlank(message = "O título da aula é obrigatório.")
        String titulo,

        String canal
) {}
