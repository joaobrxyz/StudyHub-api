package com.example.studyhub.dto;

/**
 * Se o e-mail já tem conta com senha, a API responde 409. Aí o site manda de novo a credencial com a
 * senha, para ligar as contas, ou com apagarSenha, se a pessoa não lembra dela.
 */
public record LoginGoogleDTO(String credencial, boolean manterConectado, String senha, boolean apagarSenha) {}
