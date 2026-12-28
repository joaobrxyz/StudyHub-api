package com.example.studyhub.service;

import com.example.studyhub.service.FlashcardCatalogo.Flashcard;
import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import org.junit.jupiter.api.Test;

import java.util.Collection;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlashcardCatalogoTest {

    private final Collection<Flashcard> cartoes = new FlashcardCatalogo().todos().values();

    @Test
    void cartoesTemTextoEPertencemAUmTemaDaTrilha() {
        for (Flashcard c : cartoes) {
            assertFalse(c.frente().isBlank() || c.verso().isBlank(), c.toString());
            assertTrue(TrilhaCatalogo.buscar(c.trilha()).flatMap(t -> t.disciplina(c.disciplina()))
                    .flatMap(d -> d.tema(c.tema())).isPresent(), c.toString());
        }
    }

    @Test
    void todoTemaTemCartao() {
        for (Trilha trilha : TrilhaCatalogo.todas()) {
            for (Disciplina disciplina : trilha.disciplinas()) {
                for (Tema tema : disciplina.temas()) {
                    assertTrue(cartoes.stream().anyMatch(c -> trilha.trilhasDosCartoes().contains(c.trilha())
                                    && c.disciplina().equals(disciplina.slug()) && c.tema().equals(tema.slug())),
                            trilha.slug() + "/" + disciplina.slug() + "/" + tema.slug());
                }
            }
        }
    }
}
