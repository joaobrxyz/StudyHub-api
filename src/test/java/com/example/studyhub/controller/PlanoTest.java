package com.example.studyhub.controller;

import com.example.studyhub.model.HistoricoQuestoes;
import com.example.studyhub.model.PlanoTrilha;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Usuario;
import com.example.studyhub.repository.HistoricoRepository;
import com.example.studyhub.repository.PlanoTrilhaRepository;
import com.example.studyhub.repository.QuestaoRepository;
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
                .andExpect(jsonPath("$[0].reforco").isEmpty());

        // Plano de 5 dias atrás, com Civil errada há 4: três dias passaram em branco e o tema volta
        PlanoTrilha plano = planos.findAll().get(0);
        plano.setAtualizadoEm(hoje.minusDays(5));
        planos.save(plano);
        String civil = questoes.findAll().stream().filter(q -> q.getDisciplina().equals("Direito Civil"))
                .findFirst().orElseThrow().getId();
        responder(civil, false, 4);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].faltas").value(3))
                .andExpect(jsonPath("$[0].reforco.tituloDisciplina").value("Direito Civil"))
                .andExpect(jsonPath("$[0].reforco.acertos").value(0));

        responder(civil, true, 0);
        comConta("/trilhas/plano-do-dia").andExpect(jsonPath("$[0].faltas").value(0))
                .andExpect(jsonPath("$[0].reforco").isEmpty());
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
