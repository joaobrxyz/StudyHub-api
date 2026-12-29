package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Formato dos simulados de cada trilha: quantas questões de cada disciplina, tempo e mínimo para passar. */
final class TrilhaProva {

    /** Questões tiradas em conjunto de uma ou mais disciplinas. */
    record Bloco(int quantidade, List<String> disciplinas) {
        static Bloco de(int quantidade, String... disciplinas) {
            return new Bloco(quantidade, List.of(disciplinas));
        }
    }

    /** "acertosParaPassar" é null quando a prova não tem um mínimo fixo. */
    record Prova(String slug, String titulo, int minutos, Integer acertosParaPassar, List<Bloco> blocos) {

        int totalQuestoes() {
            return blocos.stream().mapToInt(Bloco::quantidade).sum();
        }

        // Tempo e mínimo proporcionais porque o aluno pode editar o simulado e tirar questões.
        int minutosPara(int questoes) {
            return (int) Math.ceil((double) questoes * minutos / totalQuestoes());
        }

        Integer acertosPara(int questoes) {
            return acertosParaPassar == null ? null
                    : (int) Math.ceil((double) questoes * acertosParaPassar / totalQuestoes());
        }
    }

    static final String DO_CURSO = "curso";

    private static final List<Bloco> OAB = TrilhaCatalogo.buscar("oab").orElseThrow().disciplinas().stream()
            .map(d -> Bloco.de(d.questoesNaProva(), d.slug())).toList();

    // OAB e ENEM seguem a prova real. Os demais não têm formato único, então dividem as matérias da trilha.
    private static final Map<String, List<Prova>> PROVAS = Map.of(
            "oab", List.of(new Prova("prova", "Simulado OAB", 300, 40, OAB)),
            "enem", List.of(
                    enemPrimeiroDia("dia-1-ingles", "Simulado ENEM, 1º dia (inglês)", "ingles"),
                    enemPrimeiroDia("dia-1-espanhol", "Simulado ENEM, 1º dia (espanhol)", "espanhol"),
                    new Prova("dia-2", "Simulado ENEM, 2º dia", 300, null, List.of(
                            Bloco.de(15, "biologia"), Bloco.de(15, "fisica"), Bloco.de(15, "quimica"),
                            Bloco.de(45, "matematica"))),
                    // Só para as provas reais até 2017. O sorteio usa os formatos de cima.
                    new Prova("sem-redacao-4h30", "Prova sem redação", 270, null, List.of(
                            Bloco.de(90, "matematica")))),
            "concursos", List.of(new Prova("geral", "Simulado Concursos", 180, null, List.of(
                    Bloco.de(12, "raciocinio-logico"), Bloco.de(10, "lingua-portuguesa"),
                    Bloco.de(8, "direito-administrativo"), Bloco.de(6, "direito-constitucional"),
                    Bloco.de(14, "tecnologia-da-informacao")))),
            "direito", List.of(doCurso("direito", "Simulado de Direito", 75)),
            "engenharia-de-software", List.of(
                    porDisciplina("engenharia-de-software", "Simulado TI", 5, 135),
                    doCurso("engenharia-de-software", "Simulado de TI", 60)),
            "administracao", List.of(doCurso("administracao", "Simulado de Administração", 60)));

    private TrilhaProva() {}

    /** Sem slug, devolve a primeira prova da trilha. */
    static Optional<Prova> buscar(String trilha, String slug) {
        return PROVAS.getOrDefault(trilha, List.of()).stream()
                .filter(p -> slug == null || p.slug().equals(slug)).findFirst();
    }

    /**
     * Sorteia as questões de um bloco. As menos usadas pelo aluno vêm antes, para um simulado
     * só repetir questão quando as novas acabam. O resultado fica agrupado por disciplina.
     */
    static List<String> sortear(Bloco bloco, Map<String, List<String>> acervo, Map<String, Integer> usos, Random random) {
        Map<String, Integer> posicao = new HashMap<>();
        for (int i = 0; i < bloco.disciplinas().size(); i++) {
            for (String id : acervo.getOrDefault(bloco.disciplinas().get(i), List.of())) posicao.put(id, i);
        }
        List<String> sorteio = new ArrayList<>(posicao.keySet());
        Collections.shuffle(sorteio, random);
        sorteio.sort(Comparator.comparingInt(id -> usos.getOrDefault(id, 0)));
        return sorteio.stream().limit(bloco.quantidade()).sorted(Comparator.comparingInt(posicao::get)).toList();
    }

    // O tempo é o da prova real, que no 1º dia inclui a redação.
    private static Prova enemPrimeiroDia(String slug, String titulo, String lingua) {
        return new Prova(slug, titulo, 330, null, List.of(
                Bloco.de(5, lingua),
                Bloco.de(40, "lingua-portuguesa", "literatura", "artes-e-educacao-fisica"),
                Bloco.de(45, "historia", "geografia", "filosofia", "sociologia")));
    }

    /** Curso superior: o aluno escolhe as matérias e o tamanho. Aqui fica só o tempo, para cada 20 questões. */
    private static Prova doCurso(String trilha, String titulo, int minutos) {
        return new Prova(DO_CURSO, titulo, minutos, null, List.of(new Bloco(20, TrilhaCatalogo.buscar(trilha).orElseThrow()
                .disciplinas().stream().map(Disciplina::slug).toList())));
    }

    /** Divide as questões entre as matérias; as primeiras ficam com o que sobra. */
    static List<Bloco> dividir(List<String> materias, int questoes) {
        List<Bloco> blocos = new ArrayList<>();
        for (int i = 0; i < materias.size(); i++) {
            int parte = questoes / materias.size() + (i < questoes % materias.size() ? 1 : 0);
            if (parte > 0) blocos.add(Bloco.de(parte, materias.get(i)));
        }
        return blocos;
    }

    private static Prova porDisciplina(String trilha, String titulo, int questoes, int minutos) {
        return new Prova("geral", titulo, minutos, null, TrilhaCatalogo.buscar(trilha).orElseThrow().disciplinas()
                .stream().map(Disciplina::slug).map(d -> Bloco.de(questoes, d)).toList());
    }
}
