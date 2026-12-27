package com.example.studyhub.model;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class QuestaoAnaliseTest {

    private static String analise(String slug, String resolucao) {
        Questao q = new Questao();
        q.setSlug(slug);
        q.setResolucaoTexto(resolucao);
        q.abrirAnalise();
        return q.getAnalise();
    }

    @Test
    void abreSoAAnaliseDaQuestao() {
        assertEquals("O texto fala de X.\n\nPede Y.", analise("enem/2026/questao-30-prova-azul",
                "### Análise da Questão\n\nO texto fala de X.\n\nPede Y.\n\n### Passo a Passo\n\n1. Segredo\n\n### Conclusão\n\nLetra A."));
    }

    @Test
    void aceitaQuebraDeLinhaDoWindows() {
        assertEquals("Texto.", analise("s", "### Análise da Questão\r\n\r\nTexto.\r\n\r\n### Passo a Passo\r\n\r\n1. Segredo"));
    }

    @Test
    void naoAbreAResolucaoInteiraQuandoNaoHaOutraSecao() {
        assertNull(analise("s", "### Análise da Questão\n\nTudo junto, com a conta e a resposta."));
        assertNull(analise("s", "Resolução sem títulos."));
        assertNull(analise("s", "### Passo a Passo\n\n1. Segredo\n\n### Conclusão\n\nFim."));
    }

    @Test
    void naoAbreQuestaoSemEndereco() {
        assertNull(analise(null, "### Análise da Questão\n\nTexto.\n\n### Passo a Passo\n\n1. Segredo"));
        assertNull(analise("s", null));
    }
}
