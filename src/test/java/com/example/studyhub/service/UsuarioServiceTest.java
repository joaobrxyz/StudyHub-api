package com.example.studyhub.service;

import com.example.studyhub.model.Usuario;
import com.example.studyhub.security.UsuarioAutenticado;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioServiceTest {

    // Sem repositório: qualquer ida ao banco quebraria o teste
    private final UsuarioService service = new UsuarioService();

    @AfterEach
    void limpar() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void usaOUsuarioLidoPeloFiltro() {
        Usuario usuario = entrar();
        assertSame(usuario, service.verificarAutenticacao());
        assertThrows(ResponseStatusException.class, service::verificarPermissaoAdmin);
        assertThrows(ResponseStatusException.class, service::verificarAcessoPremium);
        assertFalse(service.podeVerResolucao());

        usuario.setPremium(true);
        assertSame(usuario, service.verificarAcessoPremium());
        assertTrue(service.podeVerResolucao());

        usuario.setPremium(false);
        usuario.setRole("ADMIN");
        assertSame(usuario, service.verificarPermissaoAdmin());
        assertTrue(service.podeVerResolucao());
    }

    @Test
    void recusaQuemNaoEntrou() {
        assertThrows(ResponseStatusException.class, service::verificarAutenticacao);
        assertFalse(service.podeVerResolucao());

        SecurityContextHolder.getContext().setAuthentication(new AnonymousAuthenticationToken(
                "chave", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS")));
        assertThrows(ResponseStatusException.class, service::verificarAutenticacao);
        assertFalse(service.podeVerResolucao());
    }

    private Usuario entrar() {
        UsuarioAutenticado principal = new UsuarioAutenticado(new Usuario("Ana", "ana@exemplo.com", "hash"));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, principal.getAuthorities()));
        return principal.getUsuario();
    }
}
