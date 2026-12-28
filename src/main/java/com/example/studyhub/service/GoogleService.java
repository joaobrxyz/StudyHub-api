package com.example.studyhub.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;

/** Confere a credencial que o botão do Google entrega: assinatura, prazo, emissor e para qual site ela foi feita. */
@Service
public class GoogleService {

    private static final String CHAVES = "https://www.googleapis.com/oauth2/v3/certs";
    private static final Set<String> EMISSORES = Set.of("https://accounts.google.com", "accounts.google.com");

    public record ContaGoogle(String id, String email, String nome) {}

    private final String clienteId;
    private final NimbusJwtDecoder leitor;

    public GoogleService(@Value("${google.client.id}") String clienteId) {
        this.clienteId = clienteId;
        this.leitor = NimbusJwtDecoder.withJwkSetUri(CHAVES).build();
        this.leitor.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtTimestampValidator(),
                new JwtClaimValidator<Object>("iss", iss -> iss != null && EMISSORES.contains(iss.toString())),
                new JwtClaimValidator<List<String>>("aud", aud -> aud != null && aud.contains(clienteId))));
    }

    public ContaGoogle conferir(String credencial) {
        if (clienteId.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "O login com Google ainda não está ativo.");
        }
        try {
            Jwt jwt = leitor.decode(credencial);
            String email = jwt.getClaimAsString("email");
            if (email == null || !Boolean.TRUE.equals(jwt.getClaimAsBoolean("email_verified"))) throw recusada();
            String nome = jwt.getClaimAsString("name");
            return new ContaGoogle(jwt.getSubject(), email, nome == null || nome.isBlank() ? email.split("@")[0] : nome);
        } catch (JwtException | IllegalArgumentException e) {
            throw recusada();
        }
    }

    private static ResponseStatusException recusada() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "O Google não confirmou esta conta. Tente de novo.");
    }
}
