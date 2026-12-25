package com.example.studyhub.dto;

import java.time.LocalDate;
import java.util.List;

/**
 * O que estudar hoje em uma trilha. "temas" traz os concluídos hoje e depois os que faltam para a meta;
 * a lista pode ser menor que "metaTemas" quando a prova está muito perto.
 */
public record PlanoDoDiaDTO(String trilha, LocalDate dataProva, Integer diasParaProva,
                            int metaTemas, int temasFeitos, int revisoes, int cartoes, List<TemaDoDia> temas) {

    public record TemaDoDia(String disciplina, String tituloDisciplina, String tema, String titulo,
                            int totalQuestoes, int respondidas, boolean feito) {}
}
