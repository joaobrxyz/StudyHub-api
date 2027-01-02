package com.example.studyhub.dto;

import com.example.studyhub.model.CalculoTri;

import java.time.LocalDate;
import java.util.Map;

/** Um cálculo guardado, para a evolução da nota e para abrir o resultado de novo. */
public record HistoricoTriDTO(int ano, int dia, String cor, String idioma, LocalDate data, String respostas,
                              Map<String, Double> notas) {
    public HistoricoTriDTO(CalculoTri c) {
        this(c.getAno(), c.getDia(), c.getCor(), c.getIdioma(), c.getData(), c.getRespostas(), c.getNotas());
    }
}
