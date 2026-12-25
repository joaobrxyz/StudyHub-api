package com.example.studyhub.model;

import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UsuarioStreakTest {

    private final LocalDate hoje = LocalDate.of(2027, 1, 10);

    private Usuario usuario(int streak, LocalDate ultima) {
        Usuario usuario = new Usuario();
        usuario.setStreakAtual(streak);
        usuario.setDataUltimaAtividade(ultima);
        return usuario;
    }

    @Test
    void contaCadaDiaUmaVez() {
        Usuario usuario = usuario(0, null);
        assertTrue(usuario.registrarEstudo(hoje));
        assertFalse(usuario.registrarEstudo(hoje));
        assertTrue(usuario.registrarEstudo(hoje.plusDays(1)));
        assertEquals(2, usuario.getStreakAtual());
    }

    @Test
    void recomecaDepoisDeUmDiaSemEstudar() {
        Usuario usuario = usuario(9, hoje.minusDays(2));
        assertEquals(0, usuario.calcularStreak(hoje));
        usuario.registrarEstudo(hoje);
        assertEquals(1, usuario.calcularStreak(hoje));
    }

    @Test
    void mantemASequenciaDeQuemAindaNaoEstudouHoje() {
        assertEquals(9, usuario(9, hoje.minusDays(1)).calcularStreak(hoje));
    }

    @Test
    void datasGravadasNoDiaSeguintePeloFusoAntigoNaoZeramASequencia() {
        Usuario usuario = usuario(9, hoje.plusDays(1));
        assertFalse(usuario.registrarEstudo(hoje));
        assertEquals(9, usuario.calcularStreak(hoje));
    }
}
