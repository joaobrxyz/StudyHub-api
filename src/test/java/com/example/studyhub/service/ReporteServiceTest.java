package com.example.studyhub.service;

import com.example.studyhub.dto.NovoReporteDTO;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Reporte;
import com.example.studyhub.model.Reporte.Motivo;
import com.example.studyhub.repository.QuestaoRepository;
import com.example.studyhub.repository.ReporteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ReporteServiceTest {

    private final List<Reporte> salvos = new ArrayList<>();
    private final ReporteService service = new ReporteService(reportes(), questoes());

    @Test
    void guardaOEnderecoDaQuestaoELimitaODetalhe() {
        service.criar(new NovoReporteDTO("q1", Motivo.GABARITO, "  " + "x".repeat(600)));
        assertEquals("oab/47-exame/questao-1-prova-branca", salvos.get(0).getSlug());
        assertEquals(500, salvos.get(0).getDetalhe().length());

        service.criar(new NovoReporteDTO("q1", Motivo.IMAGEM, "  "));
        assertNull(salvos.get(1).getDetalhe());
    }

    @Test
    void naoGuardaMaisQueOLimitePorQuestao() {
        for (int i = 0; i < 15; i++) service.criar(new NovoReporteDTO("q1", Motivo.TEXTO, null));
        assertEquals(ReporteService.MAXIMO_POR_QUESTAO, salvos.size());
    }

    @Test
    void recusaPedidoIncompletoOuQuestaoInexistente() {
        assertThrows(ResponseStatusException.class, () -> service.criar(new NovoReporteDTO(null, Motivo.TEXTO, null)));
        assertThrows(ResponseStatusException.class, () -> service.criar(new NovoReporteDTO("q1", null, null)));
        assertThrows(ResponseStatusException.class, () -> service.criar(new NovoReporteDTO("outra", Motivo.TEXTO, null)));
        assertEquals(0, salvos.size());
    }

    private ReporteRepository reportes() {
        return falso(ReporteRepository.class, (metodo, args) -> switch (metodo) {
            case "save" -> { salvos.add((Reporte) args[0]); yield args[0]; }
            case "count", "countByQuestaoId" -> (long) salvos.size();
            default -> throw new UnsupportedOperationException(metodo);
        });
    }

    private QuestaoRepository questoes() {
        Questao questao = new Questao();
        questao.setId("q1");
        questao.setSlug("oab/47-exame/questao-1-prova-branca");
        return falso(QuestaoRepository.class, (metodo, args) -> "q1".equals(args[0]) ? Optional.of(questao) : Optional.empty());
    }

    private interface Resposta {
        Object para(String metodo, Object[] args);
    }

    private static <T> T falso(Class<T> tipo, Resposta resposta) {
        return tipo.cast(Proxy.newProxyInstance(tipo.getClassLoader(), new Class<?>[]{tipo},
                (proxy, metodo, args) -> resposta.para(metodo.getName(), args)));
    }
}
