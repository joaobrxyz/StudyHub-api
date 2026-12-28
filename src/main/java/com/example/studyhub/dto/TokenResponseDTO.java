package com.example.studyhub.dto;

/** contaNova: o login com Google acabou de criar a conta. */
public record TokenResponseDTO(
        String token,
        String tipo,
        boolean contaNova
) {
    public TokenResponseDTO(String token, String tipo) {
        this(token, tipo, false);
    }
}
