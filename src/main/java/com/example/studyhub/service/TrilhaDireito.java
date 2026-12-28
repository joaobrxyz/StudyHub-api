package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;

import java.util.List;
import java.util.stream.Stream;

/**
 * Curso de Direito. Usa as matérias, as questões e os cartões da OAB: a resposta dada aqui também conta lá.
 * Muda o agrupamento, que segue as áreas da faculdade, e o peso na prova, que aqui não existe.
 */
final class TrilhaDireito {

    private TrilhaDireito() {}

    static final Trilha TRILHA = new Trilha("direito", "Direito", TrilhaOab.TRILHA.instituicoes(), false, Stream.of(
            grupo("Direito público", "direito-constitucional", "direito-administrativo", "direito-tributario",
                    "direito-financeiro", "direitos-humanos", "direito-internacional", "direito-eleitoral", "direito-ambiental"),
            grupo("Direito privado", "direito-civil", "processo-civil", "direito-empresarial", "direito-do-consumidor",
                    "estatuto-da-crianca-e-do-adolescente"),
            grupo("Direito penal", "direito-penal", "processo-penal"),
            grupo("Trabalho e previdência", "direito-do-trabalho", "processo-do-trabalho", "direito-previdenciario"),
            grupo("Formação geral", "filosofia-do-direito", "etica-profissional")).flatMap(List::stream).toList());

    private static List<Disciplina> grupo(String titulo, String... disciplinas) {
        return Stream.of(disciplinas).map(slug -> TrilhaOab.TRILHA.disciplina(slug).orElseThrow())
                .map(d -> new Disciplina(d.slug(), d.titulo(), titulo, 0, d.lei(), d.leiUrl(), d.area(), d.nomes(), d.temas()))
                .toList();
    }
}
