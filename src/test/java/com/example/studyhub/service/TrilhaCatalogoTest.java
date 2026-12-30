package com.example.studyhub.service;

import com.example.studyhub.service.TrilhaCatalogo.Disciplina;
import com.example.studyhub.service.TrilhaCatalogo.Tema;
import com.example.studyhub.service.TrilhaCatalogo.Trilha;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrilhaCatalogoTest {

    private final Trilha trilha = TrilhaCatalogo.buscar("oab").orElseThrow();

    private String disciplina(String nome) {
        return TrilhaCatalogo.identificarDisciplina(trilha, nome, null).map(Disciplina::slug).orElse("nenhuma");
    }

    private String tema(String disciplina, List<String> topicos, String enunciado) {
        return TrilhaCatalogo.classificar(trilha.disciplina(disciplina).orElseThrow(), topicos, enunciado).slug();
    }

    @Test
    void reuneOsNomesQueOPipelineDeuParaADisciplina() {
        assertEquals("etica-profissional", disciplina("Ética Profissional"));
        assertEquals("etica-profissional", disciplina("Ética Profissional e Estatuto da OAB"));
        assertEquals("etica-profissional", disciplina("Estatuto da OAB e Ética Profissional"));
        assertEquals("estatuto-da-crianca-e-do-adolescente", disciplina("ECA"));
        assertEquals("nenhuma", disciplina("Matemática"));
        assertEquals("nenhuma", disciplina(null));
    }

    @Test
    void naoConfundeDireitoMaterialComProcessual() {
        assertEquals("direito-civil", disciplina("Direito Civil"));
        assertEquals("processo-civil", disciplina("Processo Civil"));
        assertEquals("processo-civil", disciplina("Direito Processual Civil"));
        assertEquals("processo-penal", disciplina("Direito Processual Penal"));
        assertEquals("processo-do-trabalho", disciplina("Direito Processual do Trabalho"));
        assertEquals("direito-do-trabalho", disciplina("Direito do Trabalho"));
    }

    @Test
    void materiaDeUmCursoNaoEntraEmOutro() {
        List<TrilhaCatalogo.Trilha> cursos = TrilhaCatalogo.todas().stream().filter(TrilhaCatalogo.Trilha::curso).toList();
        for (TrilhaCatalogo.Trilha dona : cursos) {
            for (TrilhaCatalogo.Disciplina materia : dona.disciplinas()) {
                for (TrilhaCatalogo.Trilha curso : cursos) {
                    if (curso.disciplinas().stream().anyMatch(d -> d.titulo().equals(materia.titulo()))) continue;
                    assertEquals("nenhuma", TrilhaCatalogo.identificarDisciplina(curso, materia.titulo(), List.of())
                            .map(d -> materia.titulo() + " em " + curso.titulo()).orElse("nenhuma"));
                }
            }
        }
    }

    @Test
    void cadaDisciplinaEReconhecidaPeloProprioTitulo() {
        trilha.disciplinas().forEach(d -> assertEquals(d.slug(), disciplina(d.titulo())));
    }

    @Test
    void taxonomiaTemPrioridadeSobreOEnunciado() {
        assertEquals("honorarios-advocaticios", tema("etica-profissional",
                List.of("Ética Profissional", "Honorários Advocatícios"), "Questão sobre sigilo e publicidade"));
        assertEquals("inscricao-na-oab-e-estagio", tema("etica-profissional",
                List.of("Ética", "Inscrição na OAB", "Incompatibilidade superveniente"), ""));
        assertEquals("controle-de-constitucionalidade", tema("direito-constitucional",
                List.of("Direito Constitucional", "Controle de Constitucionalidade", "ADPF"), ""));
    }

    @Test
    void usaOEnunciadoQuandoATaxonomiaNaoAjuda() {
        assertEquals("sociedade-de-advogados", tema("etica-profissional", null,
                "A sociedade de advogados “A e B Advogados” verificou que seria necessário constituir uma filial."));
        assertEquals("outros-temas", tema("etica-profissional", null, null));
    }

    @Test
    void cadaTemaEReconhecidoPeloProprioTitulo() {
        List<String> trocados = TrilhaCatalogo.todas().stream().flatMap(t -> t.disciplinas().stream())
                .flatMap(d -> d.temas().stream()
                        .filter(t -> !classificar(d, t.titulo()).equals(t.slug()))
                        .map(t -> d.titulo() + ": " + t.titulo() + " -> " + classificar(d, t.titulo()))).toList();
        assertEquals(List.of(), trocados);
    }

    private String classificar(Disciplina disciplina, String topico) {
        return TrilhaCatalogo.classificar(disciplina, List.of(disciplina.titulo(), topico), "").slug();
    }

    @Test
    void noEnemADisciplinaVemDaTaxonomia() {
        Trilha enem = TrilhaCatalogo.buscar("enem").orElseThrow();
        String natureza = "Ciências da Natureza e suas Tecnologias";
        assertEquals("fisica", TrilhaCatalogo.identificarDisciplina(enem, natureza,
                List.of(natureza, "Física (Ondulatória)")).orElseThrow().slug());
        assertEquals("quimica", TrilhaCatalogo.identificarDisciplina(enem, natureza,
                List.of(natureza, "Estequiometria")).orElseThrow().slug());
        // "História da Arte" em Linguagens não pode virar História
        assertEquals("artes-e-educacao-fisica", TrilhaCatalogo.identificarDisciplina(enem,
                "Linguagens, Códigos e suas Tecnologias",
                List.of("Linguagens", "História da Arte")).orElseThrow().slug());
        assertEquals("matematica", TrilhaCatalogo.identificarDisciplina(enem,
                "Matemática e suas Tecnologias", null).orElseThrow().slug());
    }

    @Test
    void comparaPalavrasENaoPedacosDePalavras() {
        assertFalse(TrilhaCatalogo.contem("dano moral", "mora"));
        assertFalse(TrilhaCatalogo.contem("ato juridico", "juri"));
        assertTrue(TrilhaCatalogo.contem("as provas ilicitas", "prova"));
        assertTrue(TrilhaCatalogo.contem("dispensa de licitacao", "licitac"));
        assertEquals("recursos-e-precedentes", tema("processo-civil",
                List.of("Processo Civil", "Ação Rescisória"), ""));
        assertEquals("tribunal-do-juri", tema("processo-penal", List.of("Processo Penal", "Tribunal do Júri"), ""));
    }

    @Test
    void catalogoSomaAsOitentaQuestoesDaProva() {
        assertEquals(20, trilha.disciplinas().size());
        assertEquals(80, trilha.disciplinas().stream().mapToInt(Disciplina::questoesNaProva).sum());
    }

    @Test
    void slugsNaoSeRepetemETermosEstaoNormalizados() {
        for (Trilha t : TrilhaCatalogo.todas()) {
            assertEquals((long) t.disciplinas().size(), t.disciplinas().stream().map(Disciplina::slug).distinct().count());
        }
        for (Disciplina disciplina : TrilhaCatalogo.todas().stream().flatMap(t -> t.disciplinas().stream()).toList()) {
            List<String> slugs = disciplina.temas().stream().map(Tema::slug).toList();
            assertEquals(slugs.size(), new HashSet<>(slugs).size());
            disciplina.temas().forEach(t -> t.termos().forEach(
                    termo -> assertEquals(TrilhaCatalogo.normalizar(termo), termo)));
        }
    }

    @Test
    void cursosAceitamAsProvasDeConcurso() {
        assertTrue(TrilhaSoftware.TRILHA.instituicoes().containsAll(List.of("Autoral StudyHub", "DATAPREV", "TCE-RR", "AMAZUL")));
        assertTrue(TrilhaAdministracao.TRILHA.instituicoes().containsAll(List.of("Autoral StudyHub", "ENADE", "CNU", "AMAZUL", "ALE-AM")));
    }
}
