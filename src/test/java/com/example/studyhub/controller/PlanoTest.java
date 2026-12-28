package com.example.studyhub.controller;

import com.example.studyhub.model.HistoricoQuestoes;
import com.example.studyhub.model.PlanoTrilha;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.RespostaDetalhe;
import com.example.studyhub.model.Simulado;
import com.example.studyhub.model.TentativaSimulado;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.HistoricoRepository;
import com.example.studyhub.repository.PlanoTrilhaRepository;
import com.example.studyhub.repository.QuestaoRepository;
import com.example.studyhub.repository.SimuladoRepository;
import com.example.studyhub.repository.TentativaSimuladoRepository;
import com.example.studyhub.repository.UsuarioRepository;
import com.example.studyhub.service.JwtService;
import com.example.studyhub.service.TrilhaCalendario;
import com.example.studyhub.service.TrilhaService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Sobe a API inteira. Apaga o banco, então só roda no banco de teste do GitHub. */
@SpringBootTest
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "MONGODB_URI", matches = "mongodb://localhost:27017/studyhub-teste")
class PlanoTest {

    @Autowired private MockMvc mvc;
    @Autowired private UsuarioRepository usuarios;
    @Autowired private QuestaoRepository questoes;
    @Autowired private PlanoTrilhaRepository planos;
    @Autowired private HistoricoRepository historico;
    @Autowired private SimuladoRepository simulados;
    @Autowired private TentativaSimuladoRepository tentativas;
    @Autowired private TrilhaService trilhas;
    @Autowired private JwtService jwt;

    private final LocalDate hoje = TrilhaCalendario.hoje();
    private final LocalDate prova = hoje.plusDays(60);
    private final int amanha = hoje.plusDays(1).getDayOfWeek().getValue();
    private String token;

    @BeforeEach
    void preparar() {
        usuarios.deleteAll();
        questoes.deleteAll();
        planos.deleteAll();
        historico.deleteAll();
        simulados.deleteAll();
        tentativas.deleteAll();
        for (String disciplina : List.of("Ética Profissional", "Direito Civil")) {
            Questao q = new Questao();
            q.setInstituicao("OAB - FGV");
            q.setDisciplina(disciplina);
            q.setEnunciado("Enunciado");
            questoes.save(q);
        }
        ((Map<?, ?>) ReflectionTestUtils.getField(trilhas, "cache")).clear();
        token = jwt.generateToken(usuarios.save(new Usuario("Ana", "ana@teste.com", "x")).getEmail());
    }

    @Test
    void visitanteVeASemanaSemEntrar() throws Exception {
        previa("dataProva=" + prova + "&dias=" + amanha).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalTemas").value(2))
                .andExpect(jsonPath("$.semana.length()").value(7))
                .andExpect(jsonPath("$.semana[0].livre").value(true))
                .andExpect(jsonPath("$.semana[1].data").value(hoje.plusDays(1).toString()))
                .andExpect(jsonPath("$.semana[1].temas.length()").value(1));
        previa("dataProva=" + hoje.plusDays(1)).andExpect(jsonPath("$.semana.length()").value(1))
                .andExpect(jsonPath("$.semana[0].totalTemas").value(2));
    }

    @Test
    void recusaDataPassadaEDiaQueNaoExiste() throws Exception {
        previa("dataProva=" + hoje).andExpect(status().isBadRequest());
        previa("dataProva=9999-01-01").andExpect(status().isBadRequest());
        previa("dataProva=" + prova + "&dias=8").andExpect(status().isBadRequest());
    }

    @Test
    void emDiaLivreOPlanoDizQuandoEOProximo() throws Exception {
        salvar("{\"dataProva\":\"" + prova + "\",\"dias\":[" + amanha + "]}");
        comConta("/trilhas/oab").andExpect(jsonPath("$.dias[0]").value(amanha));
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].metaTemas").value(0))
                .andExpect(jsonPath("$[0].proximoDia").value(hoje.plusDays(1).toString()));

        // Sem os dias, como o site antigo envia, vale todo dia
        salvar("{\"dataProva\":\"" + prova + "\"}");
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].metaTemas").value(1))
                .andExpect(jsonPath("$[0].proximoDia").isEmpty());
    }

    @Test
    void personalizaPorTempoENivel() throws Exception {
        String plano = "{\"dataProva\":\"" + prova + "\",\"minutos\":[90,90,90,90,90,90,90],\"niveis\":{%s}}";
        // Ética tem 8 questões na prova e Civil, 6: quem vai mal em Civil começa por ela
        previaCompleta(plano.formatted("")).andExpect(jsonPath("$.semana[0].temas.length()").value(2))
                .andExpect(jsonPath("$.semana[0].temas[0].tituloDisciplina").value("Ética Profissional"))
                .andExpect(jsonPath("$.faltaTempo").value(false));
        previaCompleta(plano.formatted("\"direito-civil\":\"FRACO\""))
                .andExpect(jsonPath("$.semana[0].temas[0].tituloDisciplina").value("Direito Civil"));
        previaCompleta(plano.formatted("\"direito-civil\":\"PULAR\"")).andExpect(jsonPath("$.totalTemas").value(1));
        previaCompleta(plano.formatted("\"direito-civil\":\"PULAR\",\"etica-profissional\":\"PULAR\""))
                .andExpect(status().isBadRequest());
        previaCompleta("{\"dataProva\":\"" + prova + "\",\"minutos\":[0,0,0,0,0,0,0]}").andExpect(status().isBadRequest());
        mvc.perform(get("/trilhas/oab/materias")).andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void temaPuladoSaiDoPlanoEVolta() throws Exception {
        String tema = trilhas.detalharDisciplina("oab", "direito-civil", usuarios.findAll().get(0)).temas().get(0).slug();
        salvar("{\"dataProva\":\"" + prova + "\",\"niveis\":{\"etica-profissional\":\"BOM\"}}");
        pular(tema, true);
        comConta("/trilhas/oab/disciplinas/direito-civil").andExpect(jsonPath("$.temas[0].pulado").value(true))
                .andExpect(jsonPath("$.temas[0].dataSugerida").isEmpty());
        // Pulado não é concluído, e continua pulado quando o plano muda ou é apagado
        comConta("/trilhas/oab").andExpect(jsonPath("$.temasConcluidos").value(0))
                .andExpect(jsonPath("$.proximos.length()").value(1))
                .andExpect(jsonPath("$.niveis.etica-profissional").value("BOM"));
        salvar("{\"dataProva\":null}");
        comConta("/trilhas/oab").andExpect(jsonPath("$.dataProva").isEmpty())
                .andExpect(jsonPath("$.proximos.length()").value(1));
        pular(tema, false);
        comConta("/trilhas/oab").andExpect(jsonPath("$.proximos.length()").value(2));
    }

    @Test
    void temaComPoucosAcertosVoltaEOsDiasPerdidosAparecem() throws Exception {
        salvar("{\"dataProva\":\"" + prova + "\"}");
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].faltas").value(0))
                .andExpect(jsonPath("$[0].reforcos.length()").value(0));

        // Plano de 5 dias atrás, com Civil errada há 4: três dias passaram em branco e o tema volta
        PlanoTrilha plano = planos.findAll().get(0);
        plano.setAtualizadoEm(hoje.minusDays(5));
        planos.save(plano);
        String civil = questoes.findAll().stream().filter(q -> q.getDisciplina().equals("Direito Civil"))
                .findFirst().orElseThrow().getId();
        responder(civil, false, 4);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].faltas").value(3))
                .andExpect(jsonPath("$[0].reforcos[0].tituloDisciplina").value("Direito Civil"))
                .andExpect(jsonPath("$[0].reforcos[0].acertos").value(0));

        responder(civil, true, 0);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].faltas").value(0))
                .andExpect(jsonPath("$[0].reforcos.length()").value(0));
    }

    @Test
    void mudaODiaDoTemaEMarcaFolga() throws Exception {
        salvar("{\"dataProva\":\"" + prova + "\"}");
        // Ética hoje e Civil amanhã. A lista começa 35 dias antes de hoje
        agenda().andExpect(jsonPath("$.dias[35].data").value(hoje.toString()))
                .andExpect(jsonPath("$.dias.length()").value(95))
                .andExpect(jsonPath("$.dias[35].temas[0].disciplina").value("etica-profissional"))
                .andExpect(jsonPath("$.dias[36].temas[0].disciplina").value("direito-civil"))
                .andExpect(jsonPath("$.dias[37].tipo").value("REVISAO"));

        // Ética sai de hoje e Civil entra no lugar
        String etica = trilhas.detalharDisciplina("oab", "etica-profissional", usuarios.findAll().get(0)).temas().get(0).slug();
        String rota = "/disciplinas/etica-profissional/temas/" + etica + "/dia";
        mudar(rota, "{\"data\":\"" + hoje.plusDays(5) + "\"}", 204);
        agenda().andExpect(jsonPath("$.dias[35].temas[0].disciplina").value("direito-civil"))
                .andExpect(jsonPath("$.dias[40].temas[0].movido").value(true));
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].temas[0].disciplina").value("direito-civil"));

        // Com folga hoje e amanhã, Civil passa para depois e o plano diz quando volta
        mudar("/agenda/folgas", "{\"de\":\"" + hoje + "\",\"ate\":\"" + hoje.plusDays(1) + "\",\"folga\":true}", 204);
        agenda().andExpect(jsonPath("$.dias[35].tipo").value("FOLGA"))
                .andExpect(jsonPath("$.dias[37].temas[0].disciplina").value("direito-civil"));
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].proximoDia").value(hoje.plusDays(2).toString()));

        // Mudar o plano não perde as escolhas; sem data, o tema volta para o automático
        salvar("{\"dataProva\":\"" + prova + "\"}");
        mudar("/agenda/folgas", "{\"de\":\"" + hoje + "\",\"ate\":\"" + hoje.plusDays(1) + "\",\"folga\":false}", 204);
        mudar(rota, "{\"data\":null}", 204);
        agenda().andExpect(jsonPath("$.dias[35].temas[0].disciplina").value("etica-profissional"));

        mudar(rota, "{\"data\":\"" + prova + "\"}", 400);
        mudar("/agenda/folgas", "{\"de\":\"" + hoje.plusDays(1) + "\",\"ate\":\"" + hoje + "\",\"folga\":true}", 400);
    }

    @Test
    void aMetaNaoMudaQuandoOTemaEConcluido() throws Exception {
        salvar("{\"dataProva\":\"" + prova + "\"}");
        String etica = questoes.findAll().stream().filter(q -> q.getDisciplina().startsWith("Ética"))
                .findFirst().orElseThrow().getId();
        responder(etica, true, 0);
        HistoricoQuestoes primeira = historico.findAll().get(0);
        primeira.setTentativas(1);
        historico.save(primeira);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].metaTemas").value(1))
                .andExpect(jsonPath("$[0].temasFeitos").value(1));
        agenda().andExpect(jsonPath("$.dias[35].temas.length()").value(1))
                .andExpect(jsonPath("$.dias[35].temas[0].feito").value(true))
                .andExpect(jsonPath("$.dias[36].temas[0].disciplina").value("direito-civil"));
    }

    @Test
    void oDiaDeSimuladoNaoTemTemaNovo() throws Exception {
        salvar("{\"dataProva\":\"" + prova + "\"}");
        // O primeiro simulado tem o alvo 52 dias antes da prova: 7 dias da reta final mais três vezes 15
        String rota = "/agenda/simulados/" + prova.minusDays(52) + "/dia";
        mudar(rota, "{\"data\":\"" + hoje + "\"}", 204);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].tipo").value("SIMULADO"))
                .andExpect(jsonPath("$[0].metaTemas").value(0)).andExpect(jsonPath("$[0].proximoDia").isEmpty())
                .andExpect(jsonPath("$[0].simulado.feito").value(false));
        agenda().andExpect(jsonPath("$.dias[35].tipo").value("SIMULADO"))
                .andExpect(jsonPath("$.dias[35].simulado.movido").value(true))
                .andExpect(jsonPath("$.dias[36].temas[0].disciplina").value("etica-profissional"));
        mudar("/agenda/simulados/" + prova + "/dia", "{\"data\":\"" + hoje + "\"}", 404);

        // Simulado de outra trilha não conta; o desta marca como feito
        entregarSimulado("enem");
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].simulado.feito").value(false));
        entregarSimulado("oab");
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].simulado.feito").value(true))
                .andExpect(jsonPath("$[0].metaTemas").value(0));
        mudar(rota, "{\"data\":null}", 404);
    }

    @Test
    void naRetaFinalNaoEntraTemaNovo() throws Exception {
        comecouHa30Dias(hoje.plusDays(5));
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].metaTemas").value(0))
                .andExpect(jsonPath("$[0].temasDeFora").value(2)).andExpect(jsonPath("$[0].proximoDia").isEmpty());
        comConta("/trilhas/oab").andExpect(jsonPath("$.proximos.length()").value(2));
        agenda().andExpect(jsonPath("$.dias[39].tipo").value("VESPERA"));
        comecouHa30Dias(hoje.plusDays(1));
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].tipo").value("VESPERA"));

        // Quem pede o plano na véspera ainda recebe os temas
        previa("dataProva=" + hoje.plusDays(1)).andExpect(jsonPath("$.semana[0].tipo").value("ESTUDO"));
    }

    @Test
    void cursoSuperiorTemProvaPorMateria() throws Exception {
        String rota = "/trilhas/direito/semestre";
        salvarSemestre(rota, "{\"materias\":[]}", 400);
        salvarSemestre(rota, "{\"materias\":[\"nada\"]}", 400);
        salvarSemestre("/trilhas/oab/semestre", "{\"materias\":[\"direito-civil\"]}", 400);
        comConta("/trilhas/direito").andExpect(jsonPath("$.semestre").isEmpty());

        // Civil tem prova em 3 dias e Ética não tem data
        salvarSemestre(rota, "{\"materias\":[\"direito-civil\",\"etica-profissional\"],\"provas\":{\"direito-civil\":\""
                + hoje.plusDays(3) + "\"}}", 204);
        comConta("/trilhas/direito").andExpect(jsonPath("$.semestre.materias.length()").value(2))
                .andExpect(jsonPath("$.semestre.provas.direito-civil").value(hoje.plusDays(3).toString()));
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].semestre").value(true))
                .andExpect(jsonPath("$[0].proximaProva.materia").value("Direito Civil"))
                .andExpect(jsonPath("$[0].temas[0].disciplina").value("direito-civil"));
        comConta("/trilhas/direito/agenda").andExpect(jsonPath("$.provas.length()").value(1))
                .andExpect(jsonPath("$.dias[36].temas[0].disciplina").value("etica-profissional"));

        // Só as matérias escolhidas entram, e a que já teve prova sai do plano
        salvarSemestre(rota, "{\"materias\":[\"direito-civil\",\"etica-profissional\"],\"provas\":{\"direito-civil\":\""
                + hoje.minusDays(1) + "\"}}", 204);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].metaTemas").value(1))
                .andExpect(jsonPath("$[0].proximaProva").isEmpty())
                .andExpect(jsonPath("$[0].temas[0].disciplina").value("etica-profissional"));
        salvarSemestre(rota, "{\"materias\":[\"direito-civil\"],\"provas\":{\"direito-civil\":\"" + hoje + "\"}}", 400);

        // A resposta dada na OAB vale no curso
        responder(questoes.findAll().stream().filter(q -> q.getDisciplina().startsWith("Ética")).findFirst().orElseThrow().getId(), true, 2);
        comConta("/trilhas/direito").andExpect(jsonPath("$.temasConcluidos").value(1));
        comConta("/trilhas/oab").andExpect(jsonPath("$.temasConcluidos").value(1));
    }

    @Test
    void simuladoDoCursoUsaAsMateriasELimiteDoMes() throws Exception {
        gerar("oab", "materias=direito-civil&questoes=10", 400);
        gerar("direito", "materias=nada&questoes=10", 400);
        gerar("direito", "materias=direito-civil&questoes=100", 400);
        gerar("direito", "materias=direito-civil,etica-profissional&questoes=10", 201);
        Simulado simulado = simulados.findAll().get(0);
        comConta("/trilhas/direito/simulado/" + simulado.getId()).andExpect(jsonPath("$.questoes.length()").value(2))
                .andExpect(jsonPath("$.duracaoMinutos").value(8)).andExpect(jsonPath("$.acertosParaPassar").isEmpty());
        gerar("direito", "materias=direito-civil&questoes=5", 201);
        gerar("direito", "materias=direito-civil&questoes=5", 429);
    }

    @Test
    void revisaoFicaNasMateriasDoSemestre() throws Exception {
        String civil = questoes.findAll().stream().filter(q -> q.getDisciplina().equals("Direito Civil")).findFirst().orElseThrow().getId();
        responder(civil, false, 2);
        HistoricoQuestoes erro = historico.findAll().get(0);
        erro.setErros(1);
        historico.save(erro);
        comConta("/trilhas/direito").andExpect(jsonPath("$.revisoesPendentes").value(1));
        salvarSemestre("/trilhas/direito/semestre", "{\"materias\":[\"etica-profissional\"]}", 204);
        comConta("/trilhas/direito").andExpect(jsonPath("$.revisoesPendentes").value(0));
        // A revisão continua só do Premium
        mvc.perform(get("/trilhas/direito/revisao").header("Authorization", "Bearer " + token)).andExpect(status().isForbidden());
    }

    private void gerar(String trilha, String busca, int esperado) throws Exception {
        mvc.perform(post("/trilhas/" + trilha + "/simulado-do-curso?" + busca).header("Authorization", "Bearer " + token))
                .andExpect(status().is(esperado));
    }

    private void salvarSemestre(String rota, String corpo, int esperado) throws Exception {
        mvc.perform(put(rota).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().is(esperado));
    }

    private void comecouHa30Dias(LocalDate prova) throws Exception {
        salvar("{\"dataProva\":\"" + prova + "\"}");
        PlanoTrilha plano = planos.findAll().get(0);
        plano.setInicio(hoje.minusDays(30));
        planos.save(plano);
    }

    private void entregarSimulado(String trilha) {
        String usuario = usuarios.findAll().get(0).getId();
        Simulado simulado = new Simulado();
        simulado.setIdUser(usuario);
        simulado.setTrilha(trilha);
        TentativaSimulado tentativa = new TentativaSimulado();
        tentativa.setUsuarioId(usuario);
        tentativa.setSimuladoId(simulados.save(simulado).getId());
        tentativa.setDataFim(LocalDateTime.now());
        tentativa.setDetalhesRespostas(List.of(new RespostaDetalhe("q", "A", true, 1L)));
        tentativas.save(tentativa);
    }

    private ResultActions agenda() throws Exception {
        return comConta("/trilhas/oab/agenda");
    }

    private void mudar(String rota, String corpo, int esperado) throws Exception {
        mvc.perform(put("/trilhas/oab" + rota).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().is(esperado));
    }

    private void responder(String questao, boolean acertou, int diasAtras) {
        historico.deleteAll();
        HistoricoQuestoes h = new HistoricoQuestoes();
        h.setUsuarioId(usuarios.findAll().get(0).getId());
        h.setQuestaoId(questao);
        h.setStatusAtual(acertou ? "ACERTOU" : "ERROU");
        h.setTentativas(2);
        h.setUltimaResolucao(LocalDateTime.now().minusDays(diasAtras));
        historico.save(h);
    }

    private void pular(String tema, boolean pulado) throws Exception {
        mvc.perform(put("/trilhas/oab/disciplinas/direito-civil/temas/" + tema + "/pulado")
                .header("Authorization", "Bearer " + token).contentType(MediaType.APPLICATION_JSON)
                .content("{\"pulado\":" + pulado + "}")).andExpect(status().isNoContent());
    }

    private ResultActions previaCompleta(String corpo) throws Exception {
        return mvc.perform(post("/trilhas/oab/previa-do-plano").contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions previa(String busca) throws Exception {
        return mvc.perform(get("/trilhas/oab/previa-do-plano?" + busca));
    }

    private void salvar(String corpo) throws Exception {
        mvc.perform(put("/trilhas/oab/plano").header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(corpo)).andExpect(status().isNoContent());
    }

    private ResultActions comConta(String rota) throws Exception {
        return mvc.perform(get(rota).header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }
}
