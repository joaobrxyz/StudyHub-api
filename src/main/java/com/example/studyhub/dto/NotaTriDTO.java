package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * Resultado de um dia do ENEM. Sem Premium, "erros" traz só o que mais custou e "temas" vem vazio;
 * "totalErros" e "totalTemas" contam todos.
 */
public record NotaTriDTO(int ano, int dia, String cor, String idioma, LocalDate data, String respostas, boolean completo,
                         List<Area> areas, int totalErros, List<Erro> erros, int totalTemas, List<Tema> temas) {

    /** "menor" e "maior" são as notas de quem erra e de quem acerta todas as questões da prova. */
    public record Area(String codigo, String titulo, double nota, double menor, double maior, int acertos, int questoes) {}

    /** "pontos" é quanto a nota da área subiria com esta questão certa. */
    public record Erro(int numero, String area, String marcada, String gabarito, double pontos, String slug, String tema) {}

    /** "pontos" é quanto a nota da área subiria com todas as questões erradas do tema certas. */
    public record Tema(String area, String disciplina, String tituloDisciplina, String tema, String titulo,
                       int erros, double pontos) {}
}
