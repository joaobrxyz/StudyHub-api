package com.example.studyhub.service;

import com.example.studyhub.model.Questao;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProvaRealTest {

    private static Questao questao(String id, String slug, Map<String, Integer> numeros) {
        Questao q = new Questao();
        q.setId(id);
        q.setSlug("enem/2026/" + slug);
        q.setNumeros(numeros);
        return q;
    }

    private static final List<Questao> QUESTOES = List.of(
            questao("a", "questao-6-prova-azul", Map.of("azul", 6, "amarela", 19)),
            questao("b", "questao-7-prova-azul", Map.of("azul", 7, "amarela", 8)),
            questao("en", "questao-1-ingles-prova-azul", Map.of("azul", 1, "amarela", 4)),
            questao("es", "questao-1-espanhol-prova-azul", Map.of("azul", 1, "amarela", 2)),
            questao("c", "questao-91-prova-azul", Map.of("azul", 91, "cinza", 95)));

    private static List<String> ids(String cor, int dia, String idioma) {
        return new ProvaReal("ENEM", 2026, cor, dia, idioma).questoes(QUESTOES);
    }

    @Test
    void segueAOrdemDaCorEALinguaEscolhida() {
        assertEquals(List.of("en", "a", "b"), ids("azul", 1, "ingles"));
        assertEquals(List.of("es", "b", "a"), ids("amarela", 1, "espanhol"));
        assertEquals(List.of("en", "b", "a"), ids("amarela", 1, null));
    }

    @Test
    void separaOsDias() {
        assertEquals(List.of("c"), ids("cinza", 2, null));
        assertEquals(List.of(), ids("cinza", 1, null));
        assertEquals(List.of(), ids("roxa", 1, null));
    }

    @Test
    void deixaDeForaAsAnuladas() {
        Questao anulada = questao("x", "questao-8-prova-azul", Map.of("azul", 8));
        anulada.setAnulada(true);
        assertEquals(List.of(), new ProvaReal("ENEM", 2026, "azul", 1, null).questoes(List.of(anulada)));
    }

    @Test
    void usaOTempoDeCadaAno() {
        assertEquals("dia-1-espanhol", new ProvaReal("ENEM", 2026, "azul", 1, "espanhol").formato());
        assertEquals("dia-2", new ProvaReal("ENEM", 2018, "azul", 2, null).formato());
        assertEquals("sem-redacao-4h30", new ProvaReal("ENEM", 2017, "azul", 2, null).formato());
        assertEquals("sem-redacao-4h30", new ProvaReal("ENEM", 2016, "azul", 1, null).formato());
        assertEquals("dia-1-ingles", new ProvaReal("ENEM", 2016, "azul", 2, null).formato());
        assertEquals(270, TrilhaProva.buscar("enem", "sem-redacao-4h30").orElseThrow().minutosPara(90));
    }

    @Test
    void daNomeAProva() {
        assertEquals("ENEM 2026, prova amarela, 1º dia (espanhol)",
                new ProvaReal("ENEM", 2026, "amarela", 1, "espanhol").nome());
        assertEquals("ENEM 2009, prova azul, 2º dia", new ProvaReal("ENEM", 2009, "azul", 2, "ingles").nome());
    }

    @Test
    void montaAProvaDaOab() {
        Questao q = questao("o", "x", Map.of("branca", 30, "verde", 33));
        Questao sem = questao("u", "x", Map.of("unica", 80));
        ProvaReal verde = new ProvaReal("oab", 46, "verde", 1, "espanhol");
        assertEquals("oab/46-exame/", verde.endereco());
        assertEquals("prova", verde.formato());
        assertEquals("46º Exame da OAB, prova verde", verde.nome());
        assertEquals(List.of("o"), verde.questoes(List.of(sem, q)));
        assertEquals("10º Exame da OAB", new ProvaReal("oab", 10, "unica", 1, null).nome());
        assertEquals("enem/2026/", new ProvaReal("ENEM", 2026, "azul", 1, null).endereco());
        assertEquals(300, TrilhaProva.buscar("oab", "prova").orElseThrow().minutos());
    }

    @Test
    void reconheceAsMateriasDasProvasDaOab() {
        var trilha = TrilhaCatalogo.buscar("oab").orElseThrow();
        List<String> fora = java.util.stream.Stream.of("Ética Profissional", "Filosofia do Direito", "Direito Constitucional",
                "Direitos Humanos", "Direito Eleitoral", "Direito Internacional", "Direito Tributário", "Direito Financeiro",
                "Direito Administrativo", "Direito Ambiental", "Direito Civil", "Estatuto da Criança e do Adolescente",
                "Direito do Consumidor", "Direito Empresarial", "Direito Processual Civil", "Direito Penal",
                "Direito Processual Penal", "Direito Previdenciário", "Direito do Trabalho", "Direito Processual do Trabalho",
                "Estatuto da OAB e Ética Profissional", "Direito da Criança e do Adolescente", "Direito Digital",
                "Processo Civil", "Processo Penal", "Processo do Trabalho", "Direito Urbanístico",
                "Ética Profissional e Estatuto da OAB", "ECA", "Direito Internacional Privado")
                .filter(d -> TrilhaCatalogo.identificarDisciplina(trilha, d, List.of()).isEmpty()).toList();
        assertEquals(List.of(), fora);
    }
}
