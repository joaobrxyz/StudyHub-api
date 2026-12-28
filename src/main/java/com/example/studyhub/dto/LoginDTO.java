package com.example.studyhub.dto;

/** manterConectado vem nulo de quem não é o site, como o Postman. */
public record LoginDTO(
        String email,
        String senha,
        Boolean manterConectado
) {}
