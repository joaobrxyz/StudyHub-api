package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;

import java.util.List;
import java.util.stream.Stream;

/**
 * Curso de Direito. Usa as matérias, as questões e os cartões da OAB: a resposta dada aqui também conta lá.
 * Muda o agrupamento, que segue as áreas da faculdade, e o peso na prova, que aqui não existe.
 * As matérias do começo do curso não caem na OAB, então têm questões e cartões próprios.
 */
final class TrilhaDireito {

    private static final String BASE = "Começo do curso";

    private TrilhaDireito() {}

    static final Trilha TRILHA = new Trilha("direito", "Direito", instituicoes(), false, Stream.of(
            inicio(),
            grupo("Direito público", "direito-constitucional", "direito-administrativo", "direito-tributario",
                    "direito-financeiro", "direitos-humanos", "direito-internacional", "direito-eleitoral", "direito-ambiental"),
            grupo("Direito privado", "direito-civil", "processo-civil", "direito-empresarial", "direito-do-consumidor",
                    "estatuto-da-crianca-e-do-adolescente"),
            grupo("Direito penal", "direito-penal", "processo-penal"),
            grupo("Trabalho e previdência", "direito-do-trabalho", "processo-do-trabalho", "direito-previdenciario"),
            grupo("Formação geral", "filosofia-do-direito", "etica-profissional")).flatMap(List::stream).toList());

    private static List<String> instituicoes() {
        return Stream.concat(TrilhaOab.TRILHA.instituicoes().stream(), Stream.of("Autoral StudyHub")).toList();
    }

    private static List<Disciplina> inicio() {
        return List.of(
                Disciplina.de("Introdução ao Direito", BASE, "", List.of("introducao ao direito"),
                        Tema.de("Direito, moral e sociedade", "", "direito, moral e sociedade"),
                        Tema.de("Fontes do Direito", "", "fontes do direito"),
                        Tema.de("Norma jurídica", "", "norma juridica"),
                        Tema.de("Ordenamento e conflito de normas", "", "ordenamento e conflito de normas"),
                        Tema.de("Vigência e aplicação da lei", "", "vigencia e aplicacao da lei"),
                        Tema.de("Relação jurídica e direito subjetivo", "", "relacao juridica e direito subjetivo")),
                Disciplina.de("Ciência Política", BASE, "", List.of("ciencia politica"),
                        Tema.de("Elementos do Estado", "", "elementos do estado"),
                        Tema.de("Contratualistas e pensadores do Estado", "", "contratualistas e pensadores do estado"),
                        Tema.de("Formas de Estado e de governo", "", "formas de estado e de governo"),
                        Tema.de("Sistemas de governo", "", "sistemas de governo"),
                        Tema.de("Separação dos poderes e Estado de Direito", "", "separacao dos poderes e estado de direito"),
                        Tema.de("Democracia, partidos e eleições", "", "democracia, partidos e eleicoes")),
                Disciplina.de("Sociologia Jurídica", BASE, "", List.of("sociologia juridica"),
                        Tema.de("Direito como fato social", "", "direito como fato social"),
                        Tema.de("Durkheim e a solidariedade social", "", "durkheim e a solidariedade social"),
                        Tema.de("Weber: dominação e racionalidade", "", "weber: dominacao e racionalidade"),
                        Tema.de("Marx, ideologia e crítica do Direito", "", "marx, ideologia e critica do direito"),
                        Tema.de("Pluralismo jurídico e acesso à justiça", "", "pluralismo juridico e acesso a justica"),
                        Tema.de("Controle social e mudança", "", "controle social e mudanca")));
    }

    private static List<Disciplina> grupo(String titulo, String... disciplinas) {
        return Stream.of(disciplinas).map(slug -> TrilhaOab.TRILHA.disciplina(slug).orElseThrow())
                .map(d -> new Disciplina(d.slug(), d.titulo(), titulo, 0, d.lei(), d.leiUrl(), d.area(), d.nomes(), d.temas()))
                .toList();
    }
}
