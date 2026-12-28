package com.example.studyhub.service;

import com.example.studyhub.dto.NovoReporteDTO;
import com.example.studyhub.model.Questao;
import com.example.studyhub.model.Reporte;
import com.example.studyhub.repository.QuestaoRepository;
import com.example.studyhub.repository.ReporteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@Service
public class ReporteService {

    static final int MAXIMO_DO_DETALHE = 500;
    // A rota é pública. Os limites impedem que alguém encha o banco
    static final int MAXIMO_POR_QUESTAO = 10;
    static final int MAXIMO_ABERTO = 5000;

    private final ReporteRepository reportes;
    private final QuestaoRepository questoes;

    public ReporteService(ReporteRepository reportes, QuestaoRepository questoes) {
        this.reportes = reportes;
        this.questoes = questoes;
    }

    public void criar(NovoReporteDTO dto) {
        if (dto.questaoId() == null || dto.motivo() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe a questão e o motivo.");
        }
        Questao questao = questoes.findById(dto.questaoId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Questão não encontrada."));

        // Com 10 avisos abertos, o erro já é conhecido: agradece e não guarda outro
        if (reportes.countByQuestaoId(questao.getId()) >= MAXIMO_POR_QUESTAO || reportes.count() >= MAXIMO_ABERTO) return;

        reportes.save(new Reporte(questao.getId(), questao.getSlug(), dto.motivo(), limpar(dto.detalhe()), Instant.now()));
    }

    public List<Reporte> abertos() {
        return reportes.findTop200ByOrderByCriadoEmDesc();
    }

    public void resolver(String id) {
        reportes.deleteById(id);
    }

    private static String limpar(String detalhe) {
        if (detalhe == null || detalhe.isBlank()) return null;
        String texto = detalhe.trim();
        return texto.length() > MAXIMO_DO_DETALHE ? texto.substring(0, MAXIMO_DO_DETALHE) : texto;
    }
}
