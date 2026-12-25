package com.example.studyhub.dto;

import com.example.studyhub.model.AulaTrilha;
import com.example.studyhub.model.Questao;

import java.util.List;
import java.util.Map;

/** "resultados" traz, por id de questão já respondida, se a última resposta foi certa. */
public record TemaDetalheDTO(
        String slug,
        String titulo,
        String tituloDisciplina,
        String baseLegal,
        String lei,
        String leiUrl,
        AulaTrilha aula,
        List<Questao> questoes,
        Map<String, Boolean> resultados,
        String proximoTema,
        int cartoes
) {}
