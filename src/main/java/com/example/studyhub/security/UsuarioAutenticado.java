package com.example.studyhub.security;

import com.example.studyhub.model.Usuario;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.userdetails.User;

/** Usuário do token, lido do banco uma vez por requisição e reaproveitado pelos serviços. */
public class UsuarioAutenticado extends User {

    private final transient Usuario usuario;

    public UsuarioAutenticado(Usuario usuario) {
        super(usuario.getEmail(), usuario.getSenha() == null ? "" : usuario.getSenha(), AuthorityUtils.createAuthorityList("USER"));
        this.usuario = usuario;
    }

    public Usuario getUsuario() {
        return usuario;
    }
}
