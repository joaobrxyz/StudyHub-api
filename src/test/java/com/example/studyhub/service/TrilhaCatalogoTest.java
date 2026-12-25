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
        return TrilhaCatalogo.identificarDisciplina(trilha, nome).map(Disciplina::slug).orElse("nenhuma");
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
        List<String> trocados = trilha.disciplinas().stream().flatMap(d -> d.temas().stream()
                .filter(t -> !tema(d.slug(), List.of(d.titulo(), t.titulo()), "").equals(t.slug()))
                .map(t -> d.titulo() + ": " + t.titulo() + " -> "
                        + tema(d.slug(), List.of(d.titulo(), t.titulo()), ""))).toList();
        assertEquals(List.of(), trocados);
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
        for (Disciplina disciplina : trilha.disciplinas()) {
            List<String> slugs = disciplina.temas().stream().map(Tema::slug).toList();
            assertEquals(slugs.size(), new HashSet<>(slugs).size());
            disciplina.temas().forEach(t -> t.termos().forEach(
                    termo -> assertEquals(TrilhaCatalogo.normalizar(termo), termo)));
        }
    }
}
